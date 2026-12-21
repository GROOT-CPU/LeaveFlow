package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveResponseDto;
import com.lms.leave_management_system.dto.LeaveReviewDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.LeaveRequestRepository;
import com.lms.leave_management_system.service.ManagerLeaveService;
import com.lms.leave_management_system.util.LeaveCalculationUtil;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ManagerLeaveServiceImpl implements ManagerLeaveService {

    private static final Logger log =
            LoggerFactory.getLogger(ManagerLeaveServiceImpl.class);

    private static final int ANNUAL_EL_ALLOCATION = 18;
    private static final int MIN_LEAVE_YEAR = 2000;
    private static final int MAX_LEAVE_YEAR = 2100;

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;

    public ManagerLeaveServiceImpl(
            LeaveRequestRepository leaveRequestRepository,
            EmployeeRepository employeeRepository,
            LeaveBalanceRepository leaveBalanceRepository
    ) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
    }

    // Get team leave requests
    @Override
    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getTeamLeaveRequests(
            LeaveStatus status
    ) {

        Employee manager = getCurrentManager();

        log.info(
                "Retrieving leave requests for manager ID: {}",
                manager.getId()
        );

        List<LeaveRequest> requests =
                leaveRequestRepository.findByManagerId(manager.getId());

        return requests.stream()
                .filter(request ->
                        status == null || request.getStatus() == status
                )
                .map(this::convertToDto)
                .toList();
    }

    // Review the leave request
    @Override
    public LeaveResponseDto reviewLeaveRequest(
            Long requestId,
            LeaveReviewDto dto
    ) {

        log.info(
                "Leave review process started. Request ID: {}",
                requestId
        );

        Employee manager = getCurrentManager();

        LeaveRequest request = leaveRequestRepository.findByIdForUpdate(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Leave request not found"
                ));

        // Verify manager ownership
        if (request.getManager() == null
                || !request.getManager().getId().equals(manager.getId())) {

            log.warn(
                    "Unauthorized manager attempted to review request ID: {}",
                    requestId
            );

            throw new BadRequestException(
                    "You are not authorized to review this leave request"
            );
        }

        // Only pending requests can be reviewed
        if (request.getStatus() != LeaveStatus.PENDING) {

            throw new BadRequestException(
                    "This leave request has already been reviewed"
            );
        }

        // Validate manager decision
        if (dto == null
                || dto.getStatus() == null
                || (dto.getStatus() != LeaveStatus.APPROVED
                && dto.getStatus() != LeaveStatus.REJECTED)) {

            throw new BadRequestException(
                    "Please select APPROVED or REJECTED"
            );
        }

        // A deactivated employee's leave cannot be approved (it can be rejected)
        if (dto.getStatus() == LeaveStatus.APPROVED
                && !request.getEmployee().getUser().isEnabled()) {

            throw new BadRequestException(
                    "Cannot approve leave for a deactivated employee"
            );
        }

        // Save manager comment and review time
        request.setManagerComment(dto.getManagerComment());
        request.setReviewedAt(LocalDateTime.now());

        // Reject the leave request
        if (dto.getStatus() == LeaveStatus.REJECTED) {

            request.setStatus(LeaveStatus.REJECTED);

            LeaveRequest savedRequest =
                    leaveRequestRepository.save(request);

            log.info(
                    "Leave request rejected. Request ID: {}",
                    requestId
            );

            return convertToDto(savedRequest);
        }

        // Approve the leave request
        Employee employee = request.getEmployee();

        int totalElDays = 0;
        int totalLopDays = 0;

        int startYear = request.getStartDate().getYear();
        int endYear = request.getEndDate().getYear();

        // Defence in depth: never create balance rows for absurd years
        if (startYear < MIN_LEAVE_YEAR || endYear > MAX_LEAVE_YEAR) {
            throw new BadRequestException(
                    "Leave dates must be between " + MIN_LEAVE_YEAR
                            + " and " + MAX_LEAVE_YEAR
            );
        }

        // Process the leave request year by year
        for (int year = startYear; year <= endYear; year++) {

            LocalDate yearStart = LocalDate.of(year, 1, 1);
            LocalDate yearEnd = LocalDate.of(year, 12, 31);

            LocalDate segmentStart =
                    request.getStartDate().isAfter(yearStart)
                            ? request.getStartDate()
                            : yearStart;

            LocalDate segmentEnd =
                    request.getEndDate().isBefore(yearEnd)
                            ? request.getEndDate()
                            : yearEnd;

            // Calculate working days for the current year
            int yearWorkingDays =
                    LeaveCalculationUtil.calculateWorkingDays(
                            segmentStart,
                            segmentEnd
                    );

            if (yearWorkingDays == 0) {
                continue;
            }

            // Find the employee's balance for this year
            Optional<LeaveBalance> existingBalance =
                    leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                            employee.getId(),
                            year
                    );

            // Create a new yearly balance when one does not exist
            if (existingBalance.isEmpty()) {

                LeaveBalance newBalance = new LeaveBalance();

                newBalance.setEmployee(employee);
                newBalance.setLeaveYear(year);
                newBalance.setAllocatedEL(ANNUAL_EL_ALLOCATION);
                newBalance.setUsedEL(0);
                newBalance.setUsedLOP(0);

                leaveBalanceRepository.saveAndFlush(newBalance);

                log.info(
                        "Created leave balance for employee ID: {}, Year: {}",
                        employee.getId(),
                        year
                );
            }

            // Lock the yearly balance before updating it
            Optional<LeaveBalance> lockedBalance =
                    leaveBalanceRepository.findByEmployeeAndYearForUpdate(
                            employee.getId(),
                            year
                    );

            if (lockedBalance.isEmpty()) {

                throw new ResourceNotFoundException(
                        "Leave balance not found for year " + year
                );
            }

            LeaveBalance balance = lockedBalance.get();

            // Calculate available EL and LOP for this year
            int remainingEL = balance.getRemainingEL();

            int elDays = Math.min(remainingEL, yearWorkingDays);

            int lopDays = yearWorkingDays - elDays;

            // Update used EL balance
            balance.setUsedEL(balance.getUsedEL() + elDays);

            // NEW: Update used LOP balance for this calendar year
            int currentUsedLOP =
                    balance.getUsedLOP() == null
                            ? 0
                            : balance.getUsedLOP();

            balance.setUsedLOP(currentUsedLOP + lopDays);

            leaveBalanceRepository.save(balance);

            // Accumulate yearly EL and LOP totals
            totalElDays += elDays;
            totalLopDays += lopDays;

            log.info(
                    "Yearly leave allocation. Employee ID: {}, Year: {}, Working Days: {}, EL: {}, LOP: {}",
                    employee.getId(),
                    year,
                    yearWorkingDays,
                    elDays,
                    lopDays
            );
        }

        // Save total EL and LOP in the leave request
        request.setElDays(totalElDays);
        request.setLopDays(totalLopDays);

        request.setStatus(LeaveStatus.APPROVED);

        LeaveRequest savedRequest =
                leaveRequestRepository.save(request);

        log.info(
                "Leave request approved. Request ID: {}, Total EL: {}, Total LOP: {}",
                requestId,
                totalElDays,
                totalLopDays
        );

        return convertToDto(savedRequest);
    }

    // Get the current manager
    private Employee getCurrentManager() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {

            log.warn(
                    "Unauthenticated user attempted a manager operation"
            );

            throw new BadRequestException(
                    "Please log in to access this operation"
            );
        }

        String email = authentication.getName();

        Employee manager = employeeRepository.findByUser_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Manager account not found"
                ));

        if (manager.getUser().getRole() != Role.MANAGER) {

            log.warn(
                    "Non-manager role attempted a manager-only operation"
            );

            throw new BadRequestException(
                    "Only managers can perform this operation"
            );
        }

        return manager;
    }

    // Convert the request into DTO response
    private LeaveResponseDto convertToDto(LeaveRequest request) {

        LeaveResponseDto dto = new LeaveResponseDto();

        dto.setId(request.getId());

        dto.setEmployeeName(
                request.getEmployee().getEmployeeName()
        );

        dto.setEmployeeCode(
                request.getEmployee().getEmployeeCode()
        );

        dto.setManagerName(
                request.getManager().getEmployeeName()
        );

        dto.setStartDate(request.getStartDate());
        dto.setEndDate(request.getEndDate());

        dto.setTotalDays(request.getTotalDays());

        dto.setElDays(request.getElDays());
        dto.setLopDays(request.getLopDays());

        dto.setReason(request.getReason());
        dto.setStatus(request.getStatus());

        dto.setManagerComment(request.getManagerComment());

        dto.setAppliedAt(request.getAppliedAt());
        dto.setReviewedAt(request.getReviewedAt());

        return dto;
    }
}