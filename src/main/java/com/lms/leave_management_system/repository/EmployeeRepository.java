
package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeCode(String employeeCode);

    Optional<Employee> findByUser_Email(String email);

    List<Employee> findByManagerId(Long managerId);

    boolean existsByEmployeeCode(String employeeCode);
}
