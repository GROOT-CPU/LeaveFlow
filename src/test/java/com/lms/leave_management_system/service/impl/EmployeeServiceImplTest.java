
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.EmployeeRegistrationDto;
import com.lms.leave_management_system.dto.EmployeeResponseDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private EmployeeRegistrationDto registrationDto;

    @BeforeEach
    void setUp() {

        registrationDto = new EmployeeRegistrationDto();
        registrationDto.setEmployeeCode("EMP100");
        registrationDto.setEmployeeName("Test Employee");
        registrationDto.setEmail("employee@test.com");
        registrationDto.setPassword("password123");
        registrationDto.setDepartment("IT");
        registrationDto.setRole(Role.EMPLOYEE);
        registrationDto.setManagerId(1L);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticateAsAdmin() {

        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "admin@test.com",
                        null,
                        java.util.Collections.emptyList()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);
    }

    @Test
    void shouldRegisterEmployeeWithEncodedPasswordAnd18EL() {

        User managerUser = new User();
        managerUser.setEmail("manager@test.com");
        managerUser.setRole(Role.MANAGER);
        managerUser.setEnabled(true);

        Employee manager = new Employee();
        manager.setId(1L);
        manager.setEmployeeName("Test Manager");
        manager.setUser(managerUser);

        // Employee code and email are available.
        when(employeeRepository.existsByEmployeeCode("EMP100"))
                .thenReturn(false);

        when(userRepository.existsByEmail("employee@test.com"))
                .thenReturn(false);

        // Return the manager selected in the registration DTO.
        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(manager));

        // Mock BCrypt password encoding.
        when(passwordEncoder.encode("password123"))
                .thenReturn("encoded-password");

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    user.setId(10L);
                    return user;
                });

        when(employeeRepository.save(any(Employee.class)))
                .thenAnswer(invocation -> {
                    Employee employee = invocation.getArgument(0);
                    employee.setId(100L);
                    return employee;
                });

        EmployeeResponseDto result =
                employeeService.createEmployee(registrationDto);

        assertNotNull(result);

        verify(passwordEncoder).encode("password123");

        verify(userRepository).save(argThat(user ->
                "encoded-password".equals(user.getPassword())
                        && user.getRole() == Role.EMPLOYEE
                        && user.isEnabled()
        ));

        verify(leaveBalanceRepository).save(argThat(balance ->
                balance.getAllocatedEL() == 18
                        && balance.getUsedEL() == 0
                        && balance.getLeaveYear() == LocalDate.now().getYear()
        ));

        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void shouldRejectDuplicateEmployeeCode() {

        when(employeeRepository.existsByEmployeeCode("EMP100"))
                .thenReturn(true);

        assertThrows(
                BadRequestException.class,
                () -> employeeService.createEmployee(registrationDto)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectDuplicateEmail() {

        when(employeeRepository.existsByEmployeeCode("EMP100"))
                .thenReturn(false);

        when(userRepository.existsByEmail("employee@test.com"))
                .thenReturn(true);

        assertThrows(
                BadRequestException.class,
                () -> employeeService.createEmployee(registrationDto)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectEmployeeRegistrationWithoutManager() {

        when(employeeRepository.existsByEmployeeCode("EMP100"))
                .thenReturn(false);

        when(userRepository.existsByEmail("employee@test.com"))
                .thenReturn(false);

        registrationDto.setManagerId(null);

        assertThrows(
                BadRequestException.class,
                () -> employeeService.createEmployee(registrationDto)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldRejectInactiveManagerAssignment() {

        when(employeeRepository.existsByEmployeeCode("EMP100"))
                .thenReturn(false);

        when(userRepository.existsByEmail("employee@test.com"))
                .thenReturn(false);

        User managerUser = new User();
        managerUser.setEmail("manager@test.com");
        managerUser.setRole(Role.MANAGER);
        managerUser.setEnabled(false);

        Employee manager = new Employee();
        manager.setId(1L);
        manager.setUser(managerUser);

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(manager));

        assertThrows(
                BadRequestException.class,
                () -> employeeService.createEmployee(registrationDto)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void shouldDeactivateEmployeeAccount() {

        authenticateAsAdmin();

        User user = new User();
        user.setEmail("employee@test.com");
        user.setRole(Role.EMPLOYEE);
        user.setEnabled(true);

        Employee employee = new Employee();
        employee.setId(100L);
        employee.setUser(user);

        when(employeeRepository.findById(100L))
                .thenReturn(Optional.of(employee));

        employeeService.deactivateEmployee(100L);

        assertFalse(user.isEnabled());

        verify(userRepository).save(user);
    }

    @Test
    void shouldActivateInactiveEmployeeAccount() {

        User user = new User();
        user.setEmail("employee@test.com");
        user.setRole(Role.EMPLOYEE);
        user.setEnabled(false);

        Employee employee = new Employee();
        employee.setId(100L);
        employee.setUser(user);

        when(employeeRepository.findById(100L))
                .thenReturn(Optional.of(employee));

        employeeService.activateEmployee(100L);

        assertTrue(user.isEnabled());

        verify(userRepository).save(user);
    }

    @Test
    void shouldRejectDeactivationOfOwnAccount() {

        authenticateAsAdmin();

        User user = new User();
        user.setEmail("admin@test.com");
        user.setRole(Role.ADMIN);
        user.setEnabled(true);

        Employee employee = new Employee();
        employee.setId(1L);
        employee.setUser(user);

        when(employeeRepository.findById(1L))
                .thenReturn(Optional.of(employee));

        assertThrows(
                BadRequestException.class,
                () -> employeeService.deactivateEmployee(1L)
        );

        verify(userRepository, never()).save(any(User.class));
    }
}
