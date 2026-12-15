
package com.lms.leave_management_system.dto;

public class LeaveBalanceDto {

    private Integer leaveYear;

    private Integer allocatedEL;

    private Integer usedEL;

    private Integer remainingEL;

    public LeaveBalanceDto() {
    }

    public LeaveBalanceDto(
            Integer leaveYear,
            Integer allocatedEL,
            Integer usedEL,
            Integer remainingEL
    ) {
        this.leaveYear = leaveYear;
        this.allocatedEL = allocatedEL;
        this.usedEL = usedEL;
        this.remainingEL = remainingEL;
    }

    public Integer getLeaveYear() {
        return leaveYear;
    }

    public void setLeaveYear(Integer leaveYear) {
        this.leaveYear = leaveYear;
    }

    public Integer getAllocatedEL() {
        return allocatedEL;
    }

    public void setAllocatedEL(Integer allocatedEL) {
        this.allocatedEL = allocatedEL;
    }

    public Integer getUsedEL() {
        return usedEL;
    }

    public void setUsedEL(Integer usedEL) {
        this.usedEL = usedEL;
    }

    public Integer getRemainingEL() {
        return remainingEL;
    }

    public void setRemainingEL(Integer remainingEL) {
        this.remainingEL = remainingEL;
    }
}
