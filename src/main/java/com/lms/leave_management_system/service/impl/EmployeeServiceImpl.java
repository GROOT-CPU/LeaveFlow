package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.EmployeeRegistrationDto;
import com.lms.leave_management_system.dto.EmployeeResponseDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.LeaveRequestRepository;
import com.lms.leave_management_system.repository.UserRepository;
import com.lms.leave_management_system.service.EmployeeService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private static final Logger log =
            LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PasswordEncoder passwordEncoder;
    private final LeaveRequestRepository leaveRequestRepository;

    public EmployeeServiceImpl(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            PasswordEncoder passwordEncoder,
            LeaveRequestRepository leaveRequestRepository) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.passwordEncoder = passwordEncoder;
        this.leaveRequestRepository = leaveRequestRepository;
    }

    // Employee registration
    @Override
    public EmployeeResponseDto createEmployee(
            EmployeeRegistrationDto registrationDto) {

        log.info(
                "Employee registration started for code: {}",
                registrationDto.getEmployeeCode()
        );

        if (employeeRepository.existsByEmployeeCode(
                registrationDto.getEmployeeCode())) {

            throw new BadRequestException(
                    "Employee code already exists"
            );
        }

        if (userRepository.existsByEmail(registrationDto.getEmail())) {

            throw new BadRequestException(
                    "Email already exists"
            );
        }

        Employee manager = null;

        if (registrationDto.getRole() == Role.EMPLOYEE) {

            if (registrationDto.getManagerId() == null) {

                throw new BadRequestException(
                        "Manager is required for an employee"
                );
            }

            manager = employeeRepository.findById(
                    registrationDto.getManagerId()
            ).orElseThrow(() -> new ResourceNotFoundException(
                    "Manager not found"
            ));

            if (manager.getUser().getRole() != Role.MANAGER) {

                throw new BadRequestException(
                        "Assigned user is not a manager"
                );
            }

            if (!manager.getUser().isEnabled()) {

                throw new BadRequestException(
                        "Cannot assign an inactive manager"
                );
            }
        }

        // Create login account
        User user = new User();

        user.setEmail(registrationDto.getEmail());

        user.setPassword(
                passwordEncoder.encode(
                        registrationDto.getPassword()
                )
        );

        user.setRole(registrationDto.getRole());
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        // Create employee profile
        Employee employee = new Employee();

        employee.setEmployeeCode(
                registrationDto.getEmployeeCode()
        );

        employee.setEmployeeName(
                registrationDto.getEmployeeName()
        );

        employee.setDepartment(
                registrationDto.getDepartment()
        );

        employee.setUser(savedUser);
        employee.setManager(manager);

        Employee savedEmployee =
                employeeRepository.save(employee);

        // Create initial yearly leave balance
        LeaveBalance balance = new LeaveBalance();

        balance.setEmployee(savedEmployee);
        balance.setLeaveYear(LocalDate.now().getYear());

        balance.setAllocatedEL(18);
        balance.setUsedEL(0);

        // Initialize LOP balance
        balance.setUsedLOP(0);

        leaveBalanceRepository.save(balance);

        log.info(
                "Employee registered successfully. Employee ID: {}, Code: {}",
                savedEmployee.getId(),
                savedEmployee.getEmployeeCode()
        );

        log.debug(
                "Initial leave balance created: 18 EL for employee ID: {}",
                savedEmployee.getId()
        );

        return convertToDto(savedEmployee);
    }

    // Get all employees
    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponseDto> getAllEmployees() {

        log.debug("Retrieving all employees");

        return employeeRepository.findAll()
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    // Get employee by ID
    @Override
    @Transactional(readOnly = true)
    public EmployeeResponseDto getEmployeeById(Long employeeId) {

        log.debug(
                "Retrieving employee with ID: {}",
                employeeId
        );

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId
                ));

        log.debug(
                "Employee found with ID: {}",
                employeeId
        );

        return convertToDto(employee);
    }

    // Change manager of an existing employee
    @Override
    public void changeEmployeeManager(Long employeeId, Long managerId) {

        log.info(
                "Manager reassignment requested for employee ID: {}",
                employeeId
        );

        // Find existing employee
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId
                ));

        // Only employees can be assigned to another manager
        if (employee.getUser().getRole() != Role.EMPLOYEE) {

            throw new BadRequestException(
                    "Only employee accounts can be reassigned"
            );
        }

        // Find new manager
        Employee newManager = employeeRepository.findById(managerId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Selected manager not found"
                ));

        // Validate manager role
        if (newManager.getUser().getRole() != Role.MANAGER) {

            throw new BadRequestException(
                    "Selected account is not a manager"
            );
        }

        // Validate manager account status
        if (!newManager.getUser().isEnabled()) {

            throw new BadRequestException(
                    "Cannot assign an inactive manager"
            );
        }

        // Prevent assigning the same manager
        if (employee.getManager() != null &&
                employee.getManager().getId().equals(newManager.getId())) {

            throw new BadRequestException(
                    "Employee is already assigned to this manager"
            );
        }

        // Update only the manager relationship
        employee.setManager(newManager);

        employeeRepository.save(employee);

        // Move this employee's pending requests to the new manager
        List<LeaveRequest> pendingRequests =
                leaveRequestRepository.findByEmployeeId(employeeId)
                        .stream()
                        .filter(request ->
                                request.getStatus() == LeaveStatus.PENDING)
                        .toList();

        pendingRequests.forEach(request -> request.setManager(newManager));

        leaveRequestRepository.saveAll(pendingRequests);

        log.info(
                "Employee ID: {} reassigned to manager ID: {}",
                employeeId,
                managerId
        );
    }

    // Deactivate employee account
    @Override
    public void deactivateEmployee(Long employeeId) {

        log.info(
                "Employee deactivation requested for ID: {}",
                employeeId
        );

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId
                ));

        User user = employee.getUser();

        if (!user.isEnabled()) {

            throw new BadRequestException(
                    "This account is already inactive"
            );
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String currentAdminEmail = authentication.getName();

        if (user.getEmail().equalsIgnoreCase(currentAdminEmail)) {

            throw new BadRequestException(
                    "You cannot deactivate your own account"
            );
        }

        if (user.getRole() == Role.ADMIN) {

            long activeAdminCount =
                    userRepository.countByRoleAndEnabled(
                            Role.ADMIN,
                            true
                    );

            if (activeAdminCount <= 1) {

                throw new BadRequestException(
                        "The last active admin account cannot be deactivated"
                );
            }
        }

        // Prevent manager deactivation while employees are assigned
        if (user.getRole() == Role.MANAGER) {

            List<Employee> assignedEmployees =
                    employeeRepository.findByManagerId(employeeId);

            if (!assignedEmployees.isEmpty()) {

                throw new BadRequestException(
                        "Cannot deactivate manager. Reassign all "
                                + assignedEmployees.size()
                                + " assigned employees first."
                );
            }
        }

        user.setEnabled(false);

        userRepository.save(user);

        log.info(
                "Employee account deactivated successfully. ID: {}",
                employeeId
        );
    }

    // Activate employee account
    @Override
    public void activateEmployee(Long employeeId) {

        log.info(
                "Employee activation requested for ID: {}",
                employeeId
        );

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId
                ));

        User user = employee.getUser();

        if (user.isEnabled()) {

            throw new BadRequestException(
                    "This account is already active"
            );
        }

        user.setEnabled(true);

        userRepository.save(user);

        log.info(
                "Employee account activated successfully. ID: {}",
                employeeId
        );
    }

    // Convert employee entity into response DTO
    private EmployeeResponseDto convertToDto(Employee employee) {

        String managerName = null;

        if (employee.getManager() != null) {

            managerName =
                    employee.getManager().getEmployeeName();
        }

        return new EmployeeResponseDto(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getEmployeeName(),
                employee.getUser().getEmail(),
                employee.getDepartment(),
                employee.getUser().getRole(),
                managerName,
                employee.getUser().isEnabled()
        );
    }
}