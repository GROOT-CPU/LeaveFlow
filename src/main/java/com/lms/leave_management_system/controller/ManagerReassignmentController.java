
package com.lms.leave_management_system.controller;

import com.lms.leave_management_system.dto.ManagerReassignmentHistoryDto;
import com.lms.leave_management_system.dto.ManagerReassignmentRequestDto;
import com.lms.leave_management_system.dto.ManagerTransitionDto;
import com.lms.leave_management_system.service.ManagerReassignmentService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/manager-reassignment")
public class ManagerReassignmentController {

    private static final Logger log =
            LoggerFactory.getLogger(ManagerReassignmentController.class);

    private final ManagerReassignmentService managerReassignmentService;

    public ManagerReassignmentController(
            ManagerReassignmentService managerReassignmentService) {

        this.managerReassignmentService = managerReassignmentService;
    }

    // Get inactive managers requiring employee reassignment
    @GetMapping("/transitions")
    public ResponseEntity<List<ManagerTransitionDto>> getInactiveManagerTransitions() {

        log.info("Admin requested inactive manager transitions");

        List<ManagerTransitionDto> transitions =
                managerReassignmentService.getInactiveManagerTransitions();

        return ResponseEntity.ok(transitions);
    }

    // Reassign employees to another manager
    @PostMapping("/reassign")
    public ResponseEntity<String> reassignEmployees(
            @RequestBody ManagerReassignmentRequestDto requestDto) {

        log.info("Admin requested manager reassignment");

        managerReassignmentService.reassignEmployees(requestDto);

        return ResponseEntity.ok(
                "Employees reassigned successfully"
        );
    }

    // Get manager reassignment history
    @GetMapping("/history")
    public ResponseEntity<List<ManagerReassignmentHistoryDto>> getReassignmentHistory() {

        log.info("Admin requested manager reassignment history");

        List<ManagerReassignmentHistoryDto> history =
                managerReassignmentService.getReassignmentHistory();

        return ResponseEntity.ok(history);
    }
}
