
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveReviewDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.LeaveRequest;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.LeaveRequestRepository;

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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ManagerLeaveServiceImplTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveBalanceRepository leaveBalanceRepository;

    @InjectMocks
    private ManagerLeaveServiceImpl managerLeaveService;

    private Employee manager;
    private Employee employee;
    private LeaveRequest request;
    private LeaveBalance balance;

    @BeforeEach
    void setUp() {

        User managerUser = new User();
        managerUser.setEmail("manager@test.com");
        managerUser.setRole(Role.MANAGER);
        managerUser.setEnabled(true);

        manager = new Employee();
        manager.setId(1L);
        manager.setEmployeeName("Test Manager");
        manager.setUser(managerUser);

        User employeeUser = new User();
        employeeUser.setEmail("employee@test.com");
        employeeUser.setRole(Role.EMPLOYEE);
        employeeUser.setEnabled(true);

        employee = new Employee();
        employee.setId(2L);
        employee.setEmployeeName("Test Employee");
        employee.setEmployeeCode("EMP001");
        employee.setUser(employeeUser);

        request = new LeaveRequest();
        request.setId(100L);
        request.setEmployee(employee);
        request.setManager(manager);
        request.setStartDate(LocalDate.of(2026, 12, 7));
        request.setEndDate(LocalDate.of(2026, 12, 11));
        request.setTotalDays(5);
        request.setReason("Personal work");
        request.setStatus(LeaveStatus.PENDING);

        balance = new LeaveBalance();
        balance.setId(10L);
        balance.setEmployee(employee);
        balance.setLeaveYear(2026);
        balance.setAllocatedEL(18);
        balance.setUsedEL(0);
        balance.setUsedLOP(0);

        SecurityContextHolder.clearContext();

        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        "manager@test.com",
                        null,
                        java.util.Collections.emptyList()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        lenient().when(employeeRepository.findByUser_Email("manager@test.com"))
                .thenReturn(Optional.of(manager));

        lenient().when(leaveRequestRepository.findByIdForUpdate(100L))
                .thenReturn(Optional.of(request));

        lenient().when(leaveRequestRepository.save(any(LeaveRequest.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldDeductFiveELWhenEmployeeHasEnoughBalance() {

        balance.setUsedEL(0);

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        when(leaveBalanceRepository.findByEmployeeAndYearForUpdate(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        LeaveReviewDto dto = new LeaveReviewDto();
        dto.setStatus(LeaveStatus.APPROVED);

        managerLeaveService.reviewLeaveRequest(100L, dto);

        assertEquals(5, request.getElDays());
        assertEquals(0, request.getLopDays());
        assertEquals(5, balance.getUsedEL());
        assertEquals(13, balance.getRemainingEL());
        assertEquals(LeaveStatus.APPROVED, request.getStatus());

        verify(leaveBalanceRepository).save(balance);
    }

    @Test
    void shouldCalculateLOPWhenELBalanceIsInsufficient() {

        balance.setUsedEL(16);

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        when(leaveBalanceRepository.findByEmployeeAndYearForUpdate(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        LeaveReviewDto dto = new LeaveReviewDto();
        dto.setStatus(LeaveStatus.APPROVED);

        managerLeaveService.reviewLeaveRequest(100L, dto);

        assertEquals(2, request.getElDays());
        assertEquals(3, request.getLopDays());
        assertEquals(18, balance.getUsedEL());
        assertEquals(0, balance.getRemainingEL());
        assertEquals(LeaveStatus.APPROVED, request.getStatus());
    }

    @Test
    void shouldCalculateAllDaysAsLOPWhenNoELIsAvailable() {

        balance.setUsedEL(18);

        when(leaveBalanceRepository.findByEmployeeIdAndLeaveYear(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        when(leaveBalanceRepository.findByEmployeeAndYearForUpdate(
                2L, 2026
        )).thenReturn(Optional.of(balance));

        LeaveReviewDto dto = new LeaveReviewDto();
        dto.setStatus(LeaveStatus.APPROVED);

        managerLeaveService.reviewLeaveRequest(100L, dto);

        assertEquals(0, request.getElDays());
        assertEquals(5, request.getLopDays());
        assertEquals(18, balance.getUsedEL());
        assertEquals(LeaveStatus.APPROVED, request.getStatus());
    }

    @Test
    void shouldNotDeductELWhenLeaveIsRejected() {

        LeaveReviewDto dto = new LeaveReviewDto();
        dto.setStatus(LeaveStatus.REJECTED);
        dto.setManagerComment("Work requirements");

        managerLeaveService.reviewLeaveRequest(100L, dto);

        assertEquals(0, request.getElDays());
        assertEquals(0, request.getLopDays());
        assertEquals(0, balance.getUsedEL());
        assertEquals(LeaveStatus.REJECTED, request.getStatus());

        verify(leaveBalanceRepository, never())
                .save(any(LeaveBalance.class));
    }

    @Test
    void shouldRejectReviewByAnotherManager() {

        User anotherManagerUser = new User();
        anotherManagerUser.setEmail("anothermanager@test.com");
        anotherManagerUser.setRole(Role.MANAGER);
        anotherManagerUser.setEnabled(true);

        Employee anotherManager = new Employee();
        anotherManager.setId(99L);
        anotherManager.setEmployeeName("Another Manager");
        anotherManager.setUser(anotherManagerUser);

        when(employeeRepository.findByUser_Email("manager@test.com"))
                .thenReturn(Optional.of(anotherManager));

        LeaveReviewDto dto = new LeaveReviewDto();
        dto.setStatus(LeaveStatus.APPROVED);

        assertThrows(
                BadRequestException.class,
                () -> managerLeaveService.reviewLeaveRequest(100L, dto)
        );

        verify(leaveBalanceRepository, never())
                .save(any(LeaveBalance.class));
    }
}
