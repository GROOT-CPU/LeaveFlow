
package com.lms.leave_management_system.dto;

import java.time.LocalDateTime;

public class ManagerReassignmentHistoryDto {

    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String previousManagerName;
    private String newManagerName;
    private String reassignedBy;
    private LocalDateTime reassignedAt;

    public ManagerReassignmentHistoryDto() {
    }

    public ManagerReassignmentHistoryDto(
            Long id,
            Long employeeId,
            String employeeCode,
            String employeeName,
            String previousManagerName,
            String newManagerName,
            String reassignedBy,
            LocalDateTime reassignedAt) {

        this.id = id;
        this.employeeId = employeeId;
        this.employeeCode = employeeCode;
        this.employeeName = employeeName;
        this.previousManagerName = previousManagerName;
        this.newManagerName = newManagerName;
        this.reassignedBy = reassignedBy;
        this.reassignedAt = reassignedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getPreviousManagerName() {
        return previousManagerName;
    }

    public String getNewManagerName() {
        return newManagerName;
    }

    public String getReassignedBy() {
        return reassignedBy;
    }

    public LocalDateTime getReassignedAt() {
        return reassignedAt;
    }
}
