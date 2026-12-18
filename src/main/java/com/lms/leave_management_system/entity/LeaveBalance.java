
package com.lms.leave_management_system.entity;

import jakarta.persistence.*;

@Entity
@Table(
    name = "leave_balances",
    uniqueConstraints = {
        @UniqueConstraint(
            columnNames = {"employee_id", "leave_year"}
        )
    }
)
public class LeaveBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "leave_year", nullable = false)
    private Integer leaveYear;

    @Column(nullable = false)
    private Integer allocatedEL = 18;

    @Column(nullable = false)
    private Integer usedEL = 0;

    // Used LOP days for this calendar year
    @Column(nullable = false)
    private Integer usedLOP = 0;

    public LeaveBalance() {
    }

    public Integer getRemainingEL() {
        return allocatedEL - usedEL;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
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

    public Integer getUsedLOP() {
        return usedLOP;
    }

    public void setUsedLOP(Integer usedLOP) {
        this.usedLOP = usedLOP;
    }
}
