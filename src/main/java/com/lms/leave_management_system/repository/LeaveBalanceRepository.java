
package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    Optional<LeaveBalance> findByEmployeeIdAndLeaveYear(
            Long employeeId,
            Integer leaveYear
    );
    @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
       SELECT lb FROM LeaveBalance lb
       WHERE lb.employee.id = :employeeId
       AND lb.leaveYear = :leaveYear
       """)
Optional<LeaveBalance> findByEmployeeAndYearForUpdate(
        @Param("employeeId") Long employeeId,
        @Param("leaveYear") Integer leaveYear
);
}
