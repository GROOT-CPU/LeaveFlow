
package com.lms.leave_management_system.service;

import com.lms.leave_management_system.dto.ManagerReassignmentHistoryDto;
import com.lms.leave_management_system.dto.ManagerReassignmentRequestDto;
import com.lms.leave_management_system.dto.ManagerTransitionDto;

import java.util.List;

public interface ManagerReassignmentService {

    List<ManagerTransitionDto> getInactiveManagerTransitions();

    void reassignEmployees(ManagerReassignmentRequestDto requestDto);

    List<ManagerReassignmentHistoryDto> getReassignmentHistory();
}
