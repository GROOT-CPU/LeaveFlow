
package com.lms.leave_management_system.dto;

public class ManagerReassignmentRequestDto {

    private Long previousManagerId;
    private Long newManagerId;

    public ManagerReassignmentRequestDto() {
    }

    public Long getPreviousManagerId() {
        return previousManagerId;
    }

    public void setPreviousManagerId(Long previousManagerId) {
        this.previousManagerId = previousManagerId;
    }

    public Long getNewManagerId() {
        return newManagerId;
    }

    public void setNewManagerId(Long newManagerId) {
        this.newManagerId = newManagerId;
    }
}
