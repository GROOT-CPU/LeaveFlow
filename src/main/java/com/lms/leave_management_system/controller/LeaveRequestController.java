
package com.lms.leave_management_system.controller;

import com.lms.leave_management_system.dto.LeaveRequestDto;
import com.lms.leave_management_system.dto.LeaveResponseDto;
import com.lms.leave_management_system.service.LeaveRequestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;

    public LeaveRequestController(
            LeaveRequestService leaveRequestService
    ) {
        this.leaveRequestService = leaveRequestService;
    }

    @PostMapping
    public ResponseEntity<LeaveResponseDto> applyLeave(
            @Valid @RequestBody LeaveRequestDto dto
    ) {
        LeaveResponseDto response =
                leaveRequestService.applyLeave(dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my-requests")
    public ResponseEntity<List<LeaveResponseDto>> getMyLeaveRequests() {

        List<LeaveResponseDto> requests =
                leaveRequestService.getEmployeeLeaveRequests();

        return ResponseEntity.ok(requests);
    }
}
