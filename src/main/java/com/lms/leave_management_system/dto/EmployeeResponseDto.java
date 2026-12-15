
package com.lms.leave_management_system.dto;

import com.lms.leave_management_system.enums.Role;

public class EmployeeResponseDto {

    private Long id;
    private String employeeCode;
    private String employeeName;
    private String email;
    private String department;
    private Role role;
    private String managerName;
    private boolean enabled;

    public EmployeeResponseDto() {
    }//jackson to create an empty dto object when needed for json processing.

    public EmployeeResponseDto(
            Long id,
            String employeeCode,
            String employeeName,
            String email,
            String department,
            Role role,
            String managerName,
            boolean enabled) {

        this.id = id;
        this.employeeCode = employeeCode;
        this.employeeName = employeeName;
        this.email = email;
        this.department = department;
        this.role = role;
        this.managerName = managerName;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public void setEmployeeName(String employeeName) {
        this.employeeName = employeeName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getManagerName() {
        return managerName;
    }

    public void setManagerName(String managerName) {
        this.managerName = managerName;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
