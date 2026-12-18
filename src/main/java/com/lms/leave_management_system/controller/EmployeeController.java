
package com.lms.leave_management_system.controller;

import com.lms.leave_management_system.dto.ChangeEmployeeManagerDto;
import com.lms.leave_management_system.dto.EmployeeRegistrationDto;
import com.lms.leave_management_system.dto.EmployeeResponseDto;
import com.lms.leave_management_system.service.EmployeeService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeService employeeService;

    public EmployeeController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    // Register a new employee, manager, or admin
    @PostMapping
    public ResponseEntity<EmployeeResponseDto> createEmployee(
            @Valid @RequestBody EmployeeRegistrationDto dto) {

        EmployeeResponseDto response =
                employeeService.createEmployee(dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all employees, managers, and admins
    @GetMapping
    public ResponseEntity<List<EmployeeResponseDto>> getAllEmployees() {

        return ResponseEntity.ok(employeeService.getAllEmployees());
    }

    // Get employee details using employee ID
    @GetMapping("/{employeeId}")
    public ResponseEntity<EmployeeResponseDto> getEmployeeById(
            @PathVariable Long employeeId) {

        return ResponseEntity.ok(
                employeeService.getEmployeeById(employeeId));
    }

    // Change manager of an existing employee
    @PutMapping("/{employeeId}/manager")
    public ResponseEntity<Void> changeEmployeeManager(
            @PathVariable Long employeeId,
            @Valid @RequestBody ChangeEmployeeManagerDto dto) {

        employeeService.changeEmployeeManager(
                employeeId,
                dto.getManagerId()
        );

        return ResponseEntity.noContent().build();
    }

    // Deactivate an account
    @PutMapping("/{employeeId}/deactivate")
    public ResponseEntity<Void> deactivateEmployee(
            @PathVariable Long employeeId) {

        employeeService.deactivateEmployee(employeeId);

        return ResponseEntity.noContent().build();
    }

    // Activate an account
    @PutMapping("/{employeeId}/activate")
    public ResponseEntity<Void> activateEmployee(
            @PathVariable Long employeeId) {

        employeeService.activateEmployee(employeeId);

        return ResponseEntity.noContent().build();
    }
}
