
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.ManagerReassignmentHistoryDto;
import com.lms.leave_management_system.dto.ManagerReassignmentRequestDto;
import com.lms.leave_management_system.dto.ManagerTransitionDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.entity.ManagerReassignment;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveRequestRepository;
import com.lms.leave_management_system.repository.ManagerReassignmentRepository;
import com.lms.leave_management_system.service.ManagerReassignmentService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ManagerReassignmentServiceImpl
        implements ManagerReassignmentService {

    private static final Logger log =
            LoggerFactory.getLogger(ManagerReassignmentServiceImpl.class);

    private final EmployeeRepository employeeRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final ManagerReassignmentRepository managerReassignmentRepository;

    public ManagerReassignmentServiceImpl(
            EmployeeRepository employeeRepository,
            LeaveRequestRepository leaveRequestRepository,
            ManagerReassignmentRepository managerReassignmentRepository) {

        this.employeeRepository = employeeRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.managerReassignmentRepository = managerReassignmentRepository;
    }

    // Get active or inactive managers who still have assigned employees
    @Override
    @Transactional(readOnly = true)
    public List<ManagerTransitionDto> getInactiveManagerTransitions() {

        log.debug("Retrieving managers requiring reassignment");

        List<ManagerTransitionDto> transitions = new ArrayList<>();

        List<Employee> allEmployees = employeeRepository.findAll();

        for (Employee manager : allEmployees) {

            if (manager.getUser().getRole() != Role.MANAGER) {
                continue;
            }

            List<Employee> affectedEmployees =
                    employeeRepository.findByManagerId(manager.getId());

            if (affectedEmployees.isEmpty()) {
                continue;
            }

            List<LeaveRequest> pendingRequests =
                    leaveRequestRepository.findByManagerIdAndStatus(
                            manager.getId(),
                            LeaveStatus.PENDING
                    );

            ManagerTransitionDto dto = new ManagerTransitionDto(
                    manager.getId(),
                    manager.getEmployeeName(),
                    manager.getUser().getEmail(),
                    affectedEmployees.size(),
                    pendingRequests.size()
            );

            transitions.add(dto);
        }

        log.debug(
                "Found {} managers requiring reassignment",
                transitions.size()
        );

        return transitions;
    }

    // Reassign employees and their pending leave requests
    @Override
    public void reassignEmployees(
            ManagerReassignmentRequestDto requestDto) {

        log.info("Manager reassignment started");

        if (requestDto.getPreviousManagerId() == null
                || requestDto.getNewManagerId() == null) {

            throw new BadRequestException(
                    "Previous manager and new manager are required"
            );
        }

        if (requestDto.getPreviousManagerId()
                .equals(requestDto.getNewManagerId())) {

            throw new BadRequestException(
                    "Previous manager and new manager cannot be the same"
            );
        }

        // Find previous manager
        Employee previousManager = employeeRepository.findById(
                requestDto.getPreviousManagerId()
        ).orElseThrow(() -> new ResourceNotFoundException(
                "Previous manager not found"
        ));

        // Find replacement manager
        Employee newManager = employeeRepository.findById(
                requestDto.getNewManagerId()
        ).orElseThrow(() -> new ResourceNotFoundException(
                "New manager not found"
        ));

        // Validate previous manager
        if (previousManager.getUser().getRole() != Role.MANAGER) {

            throw new BadRequestException(
                    "Selected previous employee is not a manager"
            );
        }

        // Previous manager can be active or inactive.
        // This allows reassignment before deactivation.

        // Validate replacement manager
        if (newManager.getUser().getRole() != Role.MANAGER) {

            throw new BadRequestException(
                    "Selected employee is not a manager"
            );
        }

        if (!newManager.getUser().isEnabled()) {

            throw new BadRequestException(
                    "Cannot assign employees to an inactive manager"
            );
        }

        // Get all employees assigned to previous manager
        List<Employee> affectedEmployees =
                employeeRepository.findByManagerId(previousManager.getId());

        if (affectedEmployees.isEmpty()) {

            throw new BadRequestException(
                    "No employees are assigned to the previous manager"
            );
        }

        // Identify the logged-in admin
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String adminEmail = authentication.getName();

        Employee admin = employeeRepository.findByUser_Email(adminEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Admin employee profile not found"
                ));

        if (admin.getUser().getRole() != Role.ADMIN) {

            throw new BadRequestException(
                    "Only an admin can reassign employees"
            );
        }

        // Prepare audit records
        List<ManagerReassignment> historyRecords = new ArrayList<>();

        for (Employee employee : affectedEmployees) {

            ManagerReassignment history = new ManagerReassignment();

            history.setEmployee(employee);
            history.setPreviousManager(previousManager);
            history.setNewManager(newManager);
            history.setReassignedBy(admin);

            historyRecords.add(history);

            // Update employee's manager
            employee.setManager(newManager);
        }

        // Save updated employee assignments
        employeeRepository.saveAll(affectedEmployees);

        // Transfer only pending leave requests
        List<LeaveRequest> pendingRequests =
                leaveRequestRepository.findByManagerIdAndStatus(
                        previousManager.getId(),
                        LeaveStatus.PENDING
                );

        for (LeaveRequest request : pendingRequests) {

            request.setManager(newManager);
        }

        leaveRequestRepository.saveAll(pendingRequests);

        // Save reassignment audit history
        managerReassignmentRepository.saveAll(historyRecords);

        log.info(
                "Manager reassignment completed. Previous manager ID: {}, New manager ID: {}, Employees transferred: {}, Pending requests transferred: {}",
                previousManager.getId(),
                newManager.getId(),
                affectedEmployees.size(),
                pendingRequests.size()
        );
    }

    // Retrieve reassignment history
    @Override
    @Transactional(readOnly = true)
    public List<ManagerReassignmentHistoryDto> getReassignmentHistory() {

        log.debug("Retrieving manager reassignment history");

        return managerReassignmentRepository.findAll()
                .stream()
                .map(history -> new ManagerReassignmentHistoryDto(
                        history.getId(),
                        history.getEmployee().getId(),
                        history.getEmployee().getEmployeeCode(),
                        history.getEmployee().getEmployeeName(),
                        history.getPreviousManager().getEmployeeName(),
                        history.getNewManager().getEmployeeName(),
                        history.getReassignedBy().getEmployeeName(),
                        history.getReassignedAt()
                ))
                .toList();
    }
}
