
package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.ManagerReassignment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ManagerReassignmentRepository
        extends JpaRepository<ManagerReassignment, Long> {

    // Get reassignment history for an employee
    List<ManagerReassignment> findByEmployeeId(Long employeeId);

    // Get reassignment history from a previous manager
    List<ManagerReassignment> findByPreviousManagerId(Long managerId);

    // Get reassignment history assigned to a new manager
    List<ManagerReassignment> findByNewManagerId(Long managerId);
}
