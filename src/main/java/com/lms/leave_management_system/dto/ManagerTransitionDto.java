
package com.lms.leave_management_system.dto;

public class ManagerTransitionDto {

    private Long managerId;
    private String managerName;
    private String managerEmail;
    private int affectedEmployeeCount;
    private int pendingLeaveRequestCount;

    public ManagerTransitionDto() {
    }

    public ManagerTransitionDto(
            Long managerId,
            String managerName,
            String managerEmail,
            int affectedEmployeeCount,
            int pendingLeaveRequestCount) {

        this.managerId = managerId;
        this.managerName = managerName;
        this.managerEmail = managerEmail;
        this.affectedEmployeeCount = affectedEmployeeCount;
        this.pendingLeaveRequestCount = pendingLeaveRequestCount;
    }

    public Long getManagerId() {
        return managerId;
    }

    public void setManagerId(Long managerId) {
        this.managerId = managerId;
    }

    public String getManagerName() {
        return managerName;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    public String getManagerEmail() {
        return managerEmail;
    }

    public void setManagerEmail(String managerEmail) {
        this.managerEmail = managerEmail;
    }

    public int getAffectedEmployeeCount() {
        return affectedEmployeeCount;
    }

    public void setAffectedEmployeeCount(int affectedEmployeeCount) {
        this.affectedEmployeeCount = affectedEmployeeCount;
    }

    public int getPendingLeaveRequestCount() {
        return pendingLeaveRequestCount;
    }

    public void setPendingLeaveRequestCount(int pendingLeaveRequestCount) {
        this.pendingLeaveRequestCount = pendingLeaveRequestCount;
    }
}
