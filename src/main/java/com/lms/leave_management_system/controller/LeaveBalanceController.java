
package com.lms.leave_management_system.controller;

import com.lms.leave_management_system.dto.LeaveBalanceDto;
import com.lms.leave_management_system.service.LeaveBalanceService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/leaves/balance")
public class LeaveBalanceController {

    private final LeaveBalanceService leaveBalanceService;

    public LeaveBalanceController(
            LeaveBalanceService leaveBalanceService
    ) {
        this.leaveBalanceService = leaveBalanceService;
    }

    @GetMapping("/my-balance")
    public ResponseEntity<LeaveBalanceDto> getMyLeaveBalance(
            @RequestParam(required = false) Integer year
    ) {

        LeaveBalanceDto balance =
                leaveBalanceService.getMyLeaveBalance(year);

        return ResponseEntity.ok(balance);
    }
}
