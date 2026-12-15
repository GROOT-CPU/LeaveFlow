
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.EmployeeRegistrationDto;
import com.lms.leave_management_system.dto.EmployeeResponseDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.UserRepository;
import com.lms.leave_management_system.service.EmployeeService;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Service
@Transactional
public class EmployeeServiceImpl implements EmployeeService {
    private static final Logger log = LoggerFactory.getLogger(EmployeeServiceImpl.class);

    private final EmployeeRepository employeeRepository;
    private final UserRepository userRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PasswordEncoder passwordEncoder;

    public EmployeeServiceImpl(
            EmployeeRepository employeeRepository,
            UserRepository userRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            PasswordEncoder passwordEncoder) {

        this.employeeRepository = employeeRepository;
        this.userRepository = userRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    //registorion phase
    @Override
    public EmployeeResponseDto createEmployee(
            EmployeeRegistrationDto registrationDto) {
                log.info("Employee registration started for code:{}",registrationDto.getEmployeeCode());

        if (employeeRepository.existsByEmployeeCode(
                registrationDto.getEmployeeCode())) {
            throw new BadRequestException("Employee code already exists");
        }

        if (userRepository.existsByEmail(registrationDto.getEmail())) {
            throw new BadRequestException("Email already exists");
        }

        Employee manager = null;

        if (registrationDto.getRole() == Role.EMPLOYEE) {

            if (registrationDto.getManagerId() == null) {
                throw new BadRequestException(
                        "Manager is required for an employee");
            }

            manager = employeeRepository.findById(
                    registrationDto.getManagerId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Manager not found"));

            if (manager.getUser().getRole() != Role.MANAGER) {
                throw new BadRequestException(
                        "Assigned user is not a manager");
            }

            if (!manager.getUser().isEnabled()) {
                throw new BadRequestException(
                        "Cannot assign an inactive manager");
            }
        }

        // login form registration
        User user = new User();
        user.setEmail(registrationDto.getEmail());
        user.setPassword(
                passwordEncoder.encode(registrationDto.getPassword()));
        user.setRole(registrationDto.getRole());
        user.setEnabled(true);

        User savedUser = userRepository.save(user);

        // creating a new employe form in the adim panle
        Employee employee = new Employee();
        employee.setEmployeeCode(registrationDto.getEmployeeCode());
        employee.setEmployeeName(registrationDto.getEmployeeName());
        employee.setEmail(registrationDto.getEmail());
        employee.setDepartment(registrationDto.getDepartment());
        employee.setUser(savedUser);
        employee.setManager(manager);

        Employee savedEmployee = employeeRepository.save(employee);


        // creating the leavebalacne of the newly resgistor employeee
        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(savedEmployee);
        balance.setLeaveYear(LocalDate.now().getYear());
        balance.setAllocatedEL(18);
        balance.setUsedEL(0);

        leaveBalanceRepository.save(balance);
        log.info("employee registered successfully.Employee ID:{},code:{}",savedEmployee.getId(),savedEmployee.getEmployeeCode());
        log.debug("initial leave balance created:18 el for employee iD:{}",savedEmployee.getId());

        return convertToDto(savedEmployee);
    }

    // getting the employee from the db

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponseDto> getAllEmployees() {
        log.debug("Retreiving all employee");


        return employeeRepository.findAll()
                .stream()
                .map(this::convertToDto)
                .toList();
    }

    // employee by the id
    @Override
    @Transactional(readOnly = true)
    public EmployeeResponseDto getEmployeeById(Long employeeId) {

        log.debug("retriving employee wiht id:{}",employeeId);
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId));

                        log.debug("employee found with id:{}",employeeId);
        return convertToDto(employee);
    }


    // deactivating a employeee id
    @Override
    public void deactivateEmployee(Long employeeId) {
        log.info("Employee deactivation requested for id:{}",employeeId);


        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId));

        User user = employee.getUser();

        if (!user.isEnabled()) {
            throw new BadRequestException(
                    "This account is already inactive");
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String currentAdminEmail = authentication.getName();

        if (user.getEmail().equalsIgnoreCase(currentAdminEmail)) {
            throw new BadRequestException(
                    "You cannot deactivate your own account");
        }

        if (user.getRole() == Role.ADMIN) {

            long activeAdminCount =
                    userRepository.countByRoleAndEnabled(Role.ADMIN, true);

            if (activeAdminCount <= 1) {
                throw new BadRequestException(
                        "The last active admin account cannot be deactivated");
            }
        }

        user.setEnabled(false);
        userRepository.save(user);
        log.info("employee account deactivated successfully.id:{}",employeeId);
    }


    // activatieng the deatiative account
    @Override
    public void activateEmployee(Long employeeId) {
        log.info("Employee activation requested for id:{}",employeeId);


        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee not found with ID: " + employeeId));

        User user = employee.getUser();

        if (user.isEnabled()) {
            throw new BadRequestException(
                    "This account is already active");
        }

        user.setEnabled(true);
        userRepository.save(user);
        log.info("Employee account activated successfully.ID:{}",employeeId);
    }

    private EmployeeResponseDto convertToDto(Employee employee) {

        String managerName = null;

        if (employee.getManager() != null) {
            managerName = employee.getManager().getEmployeeName();
        }

        return new EmployeeResponseDto(
                employee.getId(),
                employee.getEmployeeCode(),
                employee.getEmployeeName(),
                employee.getEmail(),
                employee.getDepartment(),
                employee.getUser().getRole(),
                managerName,
                employee.getUser().isEnabled()
        );
    }
}
