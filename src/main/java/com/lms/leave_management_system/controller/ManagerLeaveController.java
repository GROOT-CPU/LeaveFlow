
package com.lms.leave_management_system.controller;

import com.lms.leave_management_system.dto.LeaveResponseDto;
import com.lms.leave_management_system.dto.LeaveReviewDto;
import com.lms.leave_management_system.enums.LeaveStatus;
import com.lms.leave_management_system.service.ManagerLeaveService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manager/leaves")
public class ManagerLeaveController {

    private final ManagerLeaveService managerLeaveService;

    public ManagerLeaveController(
            ManagerLeaveService managerLeaveService
    ) {
        this.managerLeaveService = managerLeaveService;
    }

    @GetMapping
    public ResponseEntity<List<LeaveResponseDto>> getTeamLeaveRequests(
            @RequestParam(required = false) LeaveStatus status
    ) {
        List<LeaveResponseDto> requests =
                managerLeaveService.getTeamLeaveRequests(status);

        return ResponseEntity.ok(requests);
    }

    @PutMapping("/{requestId}/review")
    public ResponseEntity<LeaveResponseDto> reviewLeaveRequest(
            @PathVariable Long requestId,
            @Valid @RequestBody LeaveReviewDto dto
    ) {
        LeaveResponseDto response =
                managerLeaveService.reviewLeaveRequest(requestId, dto);

        return ResponseEntity.ok(response);
    }
}
