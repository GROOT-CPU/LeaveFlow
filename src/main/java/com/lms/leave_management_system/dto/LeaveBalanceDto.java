
package com.lms.leave_management_system.dto;

public class LeaveBalanceDto {

    private Integer leaveYear;

    private Integer allocatedEL;

    private Integer usedEL;

    private Integer remainingEL;

    // NEW: Total approved LOP days
    private Integer usedLOP;

    public LeaveBalanceDto() {
    }

    // Existing constructor preserved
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
        this.usedLOP = 0;
    }

    // New constructor
    public LeaveBalanceDto(
            Integer leaveYear,
            Integer allocatedEL,
            Integer usedEL,
            Integer remainingEL,
            Integer usedLOP
    ) {
        this.leaveYear = leaveYear;
        this.allocatedEL = allocatedEL;
        this.usedEL = usedEL;
        this.remainingEL = remainingEL;
        this.usedLOP = usedLOP;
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

    public Integer getUsedLOP() {
        return usedLOP;
    }

    public void setUsedLOP(Integer usedLOP) {
        this.usedLOP = usedLOP;
    }
}
