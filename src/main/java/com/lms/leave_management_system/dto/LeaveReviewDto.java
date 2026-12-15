
package com.lms.leave_management_system.dto;

import com.lms.leave_management_system.enums.LeaveStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class LeaveReviewDto {

    @NotNull(message = "Decision is required")
    private LeaveStatus status;

    @Size(max = 500, message = "Comment cannot exceed 500 characters")
    private String managerComment;

    public LeaveReviewDto() {
    }

    public LeaveStatus getStatus() {
        return status;
    }

    public void setStatus(LeaveStatus status) {
        this.status = status;
    }

    public String getManagerComment() {
        return managerComment;
    }

    public void setManagerComment(String managerComment) {
        this.managerComment = managerComment;
    }
}
