
package com.lms.leave_management_system.service.impl;

import com.lms.leave_management_system.dto.LeaveBalanceDto;
import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.exception.ResourceNotFoundException;
import com.lms.leave_management_system.exception.BadRequestException;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.service.LeaveBalanceService;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Service
@Transactional
public class LeaveBalanceServiceImpl implements LeaveBalanceService {
        private static final Logger log= LoggerFactory.getLogger(LeaveBalanceServiceImpl.class);


    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;

    public LeaveBalanceServiceImpl(
            EmployeeRepository employeeRepository,
            LeaveBalanceRepository leaveBalanceRepository
    ) {
        this.employeeRepository = employeeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
    }

    // my leave deatiles
    @Override
    public LeaveBalanceDto getMyLeaveBalance() {
        log.info("leave balance retrival requested");


        // user identify 
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

                

                // getting the correect user
        if (authentication == null|| !authentication.isAuthenticated()|| "anonymousUser".equals(authentication.getPrincipal())) {
                log.warn("unauctenicatd user attempted to access lleave balance");
            throw new BadRequestException("Please log in to view your leave balance");
        }

        String email = authentication.getName();

        log.debug("retriveing leace balace for autenticated user");

        //findig the user in the databasee
        Employee employee = employeeRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee account not found"
                ));

        if (employee.getUser().getRole() != Role.EMPLOYEE) {
            throw new BadRequestException(
                    "Only employees can view this leave balance"
            );
            
        }log.debug("employee account rtrieved successfully");
            

        int currentYear = LocalDate.now().getYear();

        // sending the leave balacne
       LeaveBalance balance = leaveBalanceRepository
        .findByEmployeeIdAndLeaveYear(employee.getId(), currentYear)
        .orElseGet(() -> {

                log.info("no leave balance found for current year.Creating initail balance of 18 el");

            LeaveBalance newBalance = new LeaveBalance();

            newBalance.setEmployee(employee);
            newBalance.setLeaveYear(currentYear);
            newBalance.setAllocatedEL(18);
            newBalance.setUsedEL(0);

            return leaveBalanceRepository.save(newBalance);
        });


        log.info("leave balance retrieved successfully for year:{}",balance.getLeaveYear());
        
        log.debug("Leave balance deatils -Allcoated:{},used:{},remaining:{}",balance.getAllocatedEL(),balance.getUsedEL(),balance.getRemainingEL());
        
                //convert the entity into a dto
        return new LeaveBalanceDto(
                balance.getLeaveYear(),
                balance.getAllocatedEL(),
                balance.getUsedEL(),
                balance.getRemainingEL()
        );
    }
}
