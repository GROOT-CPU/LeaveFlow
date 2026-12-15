package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.enums.LeaveStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    List<LeaveRequest> findByManagerIdAndStatus(
            Long managerId,
            LeaveStatus status
    );

    List<LeaveRequest> findByManagerId(Long managerId);
   
    List<LeaveRequest> findByEmployeeIdAndStatusInAndStartDateLessThanEqualAndEndDateGreaterThanEqual(
            Long employeeId,
            Collection<LeaveStatus> statuses,
            LocalDate requestedEndDate,
            LocalDate requestedStartDate
    );
}
