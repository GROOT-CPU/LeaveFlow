
package com.lms.leave_management_system.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ChangeEmployeeManagerDto {

    @NotNull(message = "Manager ID is required")
    @Positive(message = "Manager ID must be positive")
    private Long managerId;

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }
}
