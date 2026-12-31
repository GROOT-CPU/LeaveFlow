
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveRequestDto;
import com.lms.leave_management_system.dto.LeaveResponseDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveRequestRepository;
import com.lms.leave_management_system.service.LeaveRequestService;
import com.lms.leave_management_system.util.LeaveCalculationUtil;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
@Transactional
public class LeaveRequestServiceImpl implements LeaveRequestService {

    
    static final int MAX_LEAVE_SPAN_DAYS = 90;

    
    static final int MAX_ADVANCE_MONTHS = 12;
private static final Logger log= LoggerFactory.getLogger(LeaveRequestServiceImpl.class);

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveRequestServiceImpl(
            LeaveRequestRepository leaveRequestRepository,
            EmployeeRepository employeeRepository
    ) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.employeeRepository = employeeRepository;
    }

    // current applying leave formmvn 
    @Override
    public LeaveResponseDto applyLeave(LeaveRequestDto dto) {
        log.info("leave application process starte");


        Employee employee = getCurrentEmployee();
        log.debug("Leave appliaction initiated by employee ID:{}",employee.getId());


        if (dto.getStartDate() == null || dto.getEndDate() == null) {
            throw new BadRequestException(
                    "start date and end date are required"
            );
        }

        if (dto.getStartDate().isAfter(dto.getEndDate())) {
            throw new BadRequestException(
                    "start date cannot be after end date"
            );
        }

        LocalDate today = LocalDate.now();

        if (dto.getStartDate().isBefore(today)) {
            throw new BadRequestException(
                    "Start date cannot be in the past"
            );
        }

        if (dto.getEndDate().isAfter(today.plusMonths(MAX_ADVANCE_MONTHS))) {
            throw new BadRequestException(
                    "Leave can be requested at most "
                            + MAX_ADVANCE_MONTHS + " months in advance"
            );
        }

        long spanDays = ChronoUnit.DAYS.between(
                dto.getStartDate(), dto.getEndDate()) + 1;

        if (spanDays > MAX_LEAVE_SPAN_DAYS) {
            throw new BadRequestException(
                    "A single leave request cannot exceed "
                            + MAX_LEAVE_SPAN_DAYS + " days"
            );
        }

        if (dto.getReason() == null || dto.getReason().isBlank()) {
            throw new BadRequestException(
                    "leave reason is required"
            );
        }

        if (employee.getManager() == null) {
            throw new BadRequestException(
                    "no manager is assigned to this employee"
            );
        }

        int totalDays = LeaveCalculationUtil.calculateWorkingDays(
                dto.getStartDate(),
                dto.getEndDate()
        );

        if (totalDays == 0) {
            throw new BadRequestException(
                    "Leave request must include at least one working day"
            );
        }

        List<LeaveStatus> blockingStatuses = List.of(
                LeaveStatus.PENDING,
                LeaveStatus.APPROVED
        );

        List<LeaveRequest> overlappingRequests =
                leaveRequestRepository
                        .findByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
                                employee.getId(),
                                blockingStatuses,
                                dto.getEndDate(),
                                dto.getStartDate()
                        );

        log.debug("checking overlapping leave request for employee ID:{}",employee.getId());
        if (!overlappingRequests.isEmpty()) {
                log.warn("overlapping leave request detected for employee ID:{}",employee.getId());

            throw new BadRequestException(
                    "You already have a pending or approved leave request for these dates"
            );
        }

        //creating a new leave request
        LeaveRequest leaveRequest = new LeaveRequest();

        leaveRequest.setEmployee(employee);
        leaveRequest.setManager(employee.getManager());
        leaveRequest.setStartDate(dto.getStartDate());
        leaveRequest.setEndDate(dto.getEndDate());
        leaveRequest.setTotalDays(totalDays);
        leaveRequest.setReason(dto.getReason().trim());
        leaveRequest.setStatus(LeaveStatus.PENDING);

        LeaveRequest savedRequest =
                leaveRequestRepository.save(leaveRequest);

                log.info("leave request submitted successfully.request ID:{},employee ID{}",savedRequest.getId(),employee.getId());
        return convertToDto(savedRequest);
    }

    //give the leave history of the employee
    @Override
    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getEmployeeLeaveRequests() {
        log.info("Employee leave historoy retrival started");


        Employee employee = getCurrentEmployee();
        log.debug("retriving leave history for emplyee ID:{}",employee.getId());


       List<LeaveResponseDto> requests =
        leaveRequestRepository.findByEmployeeId(employee.getId())
                .stream()
                .map(this::convertToDto)
                .toList();

log.info("Leave history retrieved successfully. Employee ID: {}, Total requests: {}",
        employee.getId(), requests.size());

return requests;
    }

    private Employee getCurrentEmployee() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
log.warn("unautheticated user attempted an employee operation");

            throw new BadRequestException(
                    "Please log in to access this operation"
            );
        }

        String email = authentication.getName();
        log.debug("verfiyin authenticated employee account");


        Employee employee = employeeRepository.findByUser_Email(email)
        
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee account not found"
                ));

        if (employee.getUser().getRole() != Role.EMPLOYEE) {
                log.warn("Non-employee role attempted an employee-only operation");
            throw new BadRequestException(
                    "Only employees can perform this operation"
            );
        }
        log.debug("employee account retrives successfully");


        return employee;
    }

    // cnvert the entiry inot the respons dto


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

        // EL and LOP mapping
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
