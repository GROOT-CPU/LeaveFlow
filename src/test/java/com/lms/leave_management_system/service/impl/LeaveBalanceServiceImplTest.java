
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveBalanceDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveBalanceServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @InjectMocks
    private LeaveBalanceServiceImpl leaveBalanceService;

    private Employee employee;
    private int currentYear;

    @BeforeEach
    void setUp() {

        currentYear = LocalDate.now().getYear();

        User user = new User();
        user.setEmail("employee@test.com");
        user.setRole(Role.EMPLOYEE);
        user.setEnabled(true);

        employee = new Employee();
        employee.setId(2L);
        employee.setEmployeeName("Test Employee");
        employee.setEmail("employee@test.com");
        employee.setUser(user);

        SecurityContextHolder.clearContext();

        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "employee@test.com",
                        null,
                        Collections.emptyList()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        when(employeeRepository.findByEmail("employee@test.com"))
                .thenReturn(Optional.of(employee));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // Test 1: Retrieve current-year balance.
    @Test
    void shouldReturnExistingCurrentYearBalance() {

        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(employee);
        balance.setLeaveYear(currentYear);
        balance.setAllocatedEL(18);
        balance.setUsedEL(2);

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, currentYear
        )).thenReturn(Optional.of(balance));

        LeaveBalanceDto result =
                leaveBalanceService.getMyLeaveBalance(null);

        assertNotNull(result);
        assertEquals(currentYear, result.getLeaveYear());
        assertEquals(18, result.getAllocatedEL());
        assertEquals(2, result.getUsedEL());
        assertEquals(16, result.getRemainingEL());

        verify(leaveBalanceRepository, never())
                .save(any(LeaveBalance.class));
    }

    // Test 2: Retrieve a specifically selected year.
    @Test
    void shouldReturnBalanceForSelectedYear() {

        int selectedYear = 2027;

        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(employee);
        balance.setLeaveYear(selectedYear);
        balance.setAllocatedEL(18);
        balance.setUsedEL(1);

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, selectedYear
        )).thenReturn(Optional.of(balance));

        LeaveBalanceDto result =
                leaveBalanceService.getMyLeaveBalance(selectedYear);

        assertNotNull(result);
        assertEquals(2027, result.getLeaveYear());
        assertEquals(18, result.getAllocatedEL());
        assertEquals(1, result.getUsedEL());
        assertEquals(17, result.getRemainingEL());

        verify(leaveBalanceRepository, never())
                .save(any(LeaveBalance.class));
    }

    // Test 3: Create a new balance when one does not exist.
    @Test
    void shouldCreateNewBalanceWith18ELWhenCurrentYearBalanceDoesNotExist() {

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, currentYear
        )).thenReturn(Optional.empty());

        when(leaveBalanceRepository.save(any(LeaveBalance.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        LeaveBalanceDto result =
                leaveBalanceService.getMyLeaveBalance(null);

        assertNotNull(result);
        assertEquals(currentYear, result.getLeaveYear());
        assertEquals(18, result.getAllocatedEL());
        assertEquals(0, result.getUsedEL());
        assertEquals(18, result.getRemainingEL());

        verify(leaveBalanceRepository)
                .save(any(LeaveBalance.class));
    }

    // Test 4: Managers cannot access employee leave balances.
    @Test
    void shouldRejectManagerFromViewingEmployeeLeaveBalance() {

        User managerUser = new User();
        managerUser.setEmail("employee@test.com");
        managerUser.setRole(Role.MANAGER);
        managerUser.setEnabled(true);

        employee.setUser(managerUser);

        assertThrows(
                BadRequestException.class,
                () -> leaveBalanceService.getMyLeaveBalance(null)
        );

        verify(leaveBalanceRepository, never())
                .findByEmployeeIdAndLeaveYear(anyLong(), anyInt());
    }
}
