
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveBalanceDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.service.LeaveBalanceService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@Transactional
public class LeaveBalanceServiceImpl implements LeaveBalanceService {

    private static final Logger log =
            LoggerFactory.getLogger(LeaveBalanceServiceImpl.class);

    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;

    public LeaveBalanceServiceImpl(
            EmployeeRepository employeeRepository,
            LeaveBalanceRepository leaveBalanceRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
    }

    @Override
    public LeaveBalanceDto getMyLeaveBalance(Integer requestedYear) {

        int selectedYear = requestedYear == null
                ? LocalDate.now().getYear()
                : requestedYear;

        if (selectedYear < 2000 || selectedYear > 2100) {
            throw new BadRequestException(
                    "Please select a valid leave year"
            );
        }

        log.info(
                "Leave balance retrieval requested for year: {}",
                selectedYear
        );

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            log.warn("Unauthenticated user attempted to access leave balance");

            throw new BadRequestException(
                    "Please log in to view your leave balance"
            );
        }

        String email = authentication.getName();

        Employee employee = employeeRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee account not found"
                ));

        if (employee.getUser().getRole() != Role.EMPLOYEE) {
            throw new BadRequestException(
                    "Only employees can view this leave balance"
            );
        }

        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveYear(
                        employee.getId(),
                        selectedYear
                )
                .orElseGet(() -> {

                    log.info(
                            "Creating initial leave balance for employee {} and year {}",
                            employee.getId(),
                            selectedYear
                    );

                    LeaveBalance newBalance = new LeaveBalance();

                    newBalance.setEmployee(employee);
                    newBalance.setLeaveYear(selectedYear);
                    newBalance.setAllocatedEL(18);
                    newBalance.setUsedEL(0);
                    newBalance.setUsedLOP(0);

                    return leaveBalanceRepository.save(newBalance);
                });

        // Handle existing records with null LOP values
        int usedLOP = balance.getUsedLOP() == null
                ? 0
                : balance.getUsedLOP();

        log.info(
                "Leave balance retrieved successfully for year: {}",
                balance.getLeaveYear()
        );

        log.debug(
                "Balance details - Allocated: {}, Used EL: {}, Remaining EL: {}, Used LOP: {}",
                balance.getAllocatedEL(),
                balance.getUsedEL(),
                balance.getRemainingEL(),
                usedLOP
        );

        // Return all four balance details
        return new LeaveBalanceDto(
                balance.getLeaveYear(),
                balance.getAllocatedEL(),
                balance.getUsedEL(),
                balance.getRemainingEL(),
                usedLOP
        );
    }
}
