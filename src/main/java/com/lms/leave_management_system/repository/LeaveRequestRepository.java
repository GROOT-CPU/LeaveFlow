package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.enums.LeaveStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    /**
     * Loads a request with a row lock (SELECT ... FOR UPDATE). Used when a manager
     * reviews a request so that two simultaneous approvals cannot both see PENDING
     * and deduct leave twice. The second caller waits, then sees the new status.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM LeaveRequest r WHERE r.id = :id")
    Optional<LeaveRequest> findByIdForUpdate(@Param("id") Long id);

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
