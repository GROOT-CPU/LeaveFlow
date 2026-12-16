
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

@Service
@Transactional
public class ManagerLeaveServiceImpl implements ManagerLeaveService {

    private static final Logger log =
            LoggerFactory.getLogger(ManagerLeaveServiceImpl.class);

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

    // Retrieve leave requests assigned to the current manager
    @Override
    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getTeamLeaveRequests(LeaveStatus status) {

        log.info("Team leave request retrieval started");

        Employee manager = getCurrentManager();

        log.debug(
                "Retrieving leave requests for manager ID: {}",
                manager.getId()
        );

        List<LeaveRequest> requests;

        if (status == null) {

            requests = leaveRequestRepository.findByManagerId(
                    manager.getId()
            );

        } else {

            requests = leaveRequestRepository.findByManagerIdAndStatus(
                    manager.getId(),
                    status
            );
        }

        log.info(
                "Team leave requests retrieved successfully. Manager ID: {}, Total requests: {}",
                manager.getId(),
                requests.size()
        );

        return requests.stream()
                .map(this::convertToDto)
                .toList();
    }

    // Approve or reject a leave request
    @Override
    public LeaveResponseDto reviewLeaveRequest(
            Long requestId,
            LeaveReviewDto dto
    ) {

        log.info(
                "Leave request review started. Request ID: {}",
                requestId
        );

        Employee manager = getCurrentManager();

        log.debug(
                "Leave review initiated by manager ID: {}",
                manager.getId()
        );

        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Leave request not found"
                ));

        log.debug(
                "Leave request retrieved successfully. Request ID: {}",
                requestId
        );

        // Check manager authorization
        if (!request.getManager().getId().equals(manager.getId())) {

            log.warn(
                    "Unauthorized leave review attempt. Manager ID: {}, Request ID: {}",
                    manager.getId(),
                    requestId
            );

            throw new BadRequestException(
                    "You are not authorized to review this request"
            );
        }

        // Only pending requests can be reviewed
        if (request.getStatus() != LeaveStatus.PENDING) {

            log.warn(
                    "Attempt to review an already processed leave request. Request ID: {}",
                    requestId
            );

            throw new BadRequestException(
                    "This leave request has already been reviewed"
            );
        }

        // Validate manager decision
        if (dto.getStatus() != LeaveStatus.APPROVED
                && dto.getStatus() != LeaveStatus.REJECTED) {

            log.warn(
                    "Invalid leave review decision submitted. Request ID: {}",
                    requestId
            );

            throw new BadRequestException(
                    "Decision must be APPROVED or REJECTED"
            );
        }

        if (dto.getStatus() == LeaveStatus.APPROVED) {

            log.info(
                    "Approving leave request. Request ID: {}",
                    requestId
            );

            Long employeeId = request.getEmployee().getId();

            int startYear = request.getStartDate().getYear();
            int endYear = request.getEndDate().getYear();

            int totalElDays = 0;
            int totalLopDays = 0;

            /*
             * Process the leave request year by year.
             * Each calendar year has its own EL balance.
             */
            for (int leaveYear = startYear;
                 leaveYear <= endYear;
                 leaveYear++) {

                final int year = leaveYear;

                // Define the boundaries of this calendar year
                LocalDate yearStart = LocalDate.of(year, 1, 1);
                LocalDate yearEnd = LocalDate.of(year, 12, 31);

                // Find the portion of the request belonging to this year
                LocalDate segmentStart =
                        request.getStartDate().isAfter(yearStart)
                                ? request.getStartDate()
                                : yearStart;

                LocalDate segmentEnd =
                        request.getEndDate().isBefore(yearEnd)
                                ? request.getEndDate()
                                : yearEnd;

                // Count working days for this year's portion
                int workingDaysForYear =
                        LeaveCalculationUtil.calculateWorkingDays(
                                segmentStart,
                                segmentEnd
                        );

                // Skip the year if it contains no working days
                if (workingDaysForYear == 0) {
                    continue;
                }

                log.debug(
                        "Processing leave. Employee ID: {}, Year: {}, Working days: {}",
                        employeeId,
                        year,
                        workingDaysForYear
                );

                /*
                 * Find the employee's balance for this year.
                 * If it does not exist, create a new balance
                 * with the fixed annual allocation of 18 EL.
                 */
                LeaveBalance balance = leaveBalanceRepository
                        .findByEmployeeIdAndLeaveYear(employeeId, year)
                        .orElseGet(() -> {

                            log.info(
                                    "Creating initial leave balance. Employee ID: {}, Year: {}",
                                    employeeId,
                                    year
                            );

                            LeaveBalance newBalance = new LeaveBalance();

                            newBalance.setEmployee(request.getEmployee());
                            newBalance.setLeaveYear(year);
                            newBalance.setAllocatedEL(18);
                            newBalance.setUsedEL(0);

                            return leaveBalanceRepository.saveAndFlush(
                                    newBalance
                            );
                        });

                // Lock this year's balance before updating it
                balance = leaveBalanceRepository
                        .findByEmployeeAndYearForUpdate(
                                employeeId,
                                year
                        )
                        .orElseThrow(() -> new ResourceNotFoundException(
                                "Leave balance not found for year " + year
                        ));

                // Calculate EL and LOP for this year
                int remainingEL = balance.getRemainingEL();

                int elDays = Math.min(
                        remainingEL,
                        workingDaysForYear
                );

                int lopDays = workingDaysForYear - elDays;

                log.debug(
                        "Yearly allocation calculated. Request ID: {}, Year: {}, EL: {}, LOP: {}",
                        requestId,
                        year,
                        elDays,
                        lopDays
                );

                // Deduct EL from this year's balance
                balance.setUsedEL(
                        balance.getUsedEL() + elDays
                );

                leaveBalanceRepository.save(balance);

                // Accumulate the totals for the complete request
                totalElDays += elDays;
                totalLopDays += lopDays;

                log.info(
                        "Yearly leave allocation completed. Request ID: {}, Year: {}, EL: {}, LOP: {}",
                        requestId,
                        year,
                        elDays,
                        lopDays
                );
            }

            // Save the combined EL and LOP totals in the request
            request.setElDays(totalElDays);
            request.setLopDays(totalLopDays);
            request.setStatus(LeaveStatus.APPROVED);

            log.info(
                    "Leave allocation completed. Request ID: {}, Total EL: {}, Total LOP: {}",
                    requestId,
                    totalElDays,
                    totalLopDays
            );

        } else {

            // Rejecting a request does not change any leave balance
            log.info(
                    "Rejecting leave request. Request ID: {}",
                    requestId
            );

            request.setElDays(0);
            request.setLopDays(0);
            request.setStatus(LeaveStatus.REJECTED);
        }

        // Save manager comment and review timestamp
        request.setManagerComment(dto.getManagerComment());
        request.setReviewedAt(LocalDateTime.now());

        LeaveRequest savedRequest = leaveRequestRepository.save(request);

        log.info(
                "Leave request reviewed successfully. Request ID: {}, Final status: {}",
                savedRequest.getId(),
                savedRequest.getStatus()
        );

        return convertToDto(savedRequest);
    }

    // Retrieve the currently authenticated manager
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

        log.debug("Verifying authenticated manager account");

        Employee manager = employeeRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Manager account not found"
                ));

        log.debug("Manager account retrieved successfully");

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

    // Convert the leave request entity into a response DTO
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
