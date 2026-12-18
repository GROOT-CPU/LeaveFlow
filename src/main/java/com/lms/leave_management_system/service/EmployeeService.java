
package com.lms.leave_management_system.service;

import com.lms.leave_management_system.dto.EmployeeRegistrationDto;
import com.lms.leave_management_system.dto.EmployeeResponseDto;

import java.util.List;

public interface EmployeeService {

    EmployeeResponseDto createEmployee(EmployeeRegistrationDto registrationDto);

    List<EmployeeResponseDto> getAllEmployees();

    EmployeeResponseDto getEmployeeById(Long employeeId);

    void deactivateEmployee(Long employeeId);

    void activateEmployee(Long employeeId);

    // Change manager of an existing employee
    void changeEmployeeManager(Long employeeId, Long managerId);

}
