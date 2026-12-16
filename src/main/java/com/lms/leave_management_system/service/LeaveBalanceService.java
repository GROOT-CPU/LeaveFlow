
package com.lms.leave_management_system.service;

import com.lms.leave_management_system.dto.LeaveBalanceDto;

public interface LeaveBalanceService {

    LeaveBalanceDto getMyLeaveBalance(Integer year);

}
