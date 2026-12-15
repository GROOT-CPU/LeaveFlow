package com.lms.leave_management_system.service;

import com.lms.leave_management_system.dto.LeaveRequestDto;
import com.lms.leave_management_system.dto.LeaveResponseDto;

import java.util.List;

public interface LeaveRequestService {

    LeaveResponseDto applyLeave(LeaveRequestDto dto);

    List<LeaveResponseDto> getEmployeeLeaveRequests();// current use leave appliaction and hsistroy
}
