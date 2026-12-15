
package com.lms.leave_management_system.service;

import com.lms.leave_management_system.dto.LeaveResponseDto;
import com.lms.leave_management_system.dto.LeaveReviewDto;
import com.lms.leave_management_system.enums.LeaveStatus;

import java.util.List;

public interface ManagerLeaveService {

    List<LeaveResponseDto> getTeamLeaveRequests(LeaveStatus status);

    LeaveResponseDto reviewLeaveRequest(Long requestId, LeaveReviewDto dto);
}
