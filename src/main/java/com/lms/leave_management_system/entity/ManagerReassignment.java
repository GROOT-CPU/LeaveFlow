
package com.lms.leave_management_system.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "manager_reassignments")
public class ManagerReassignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Employee who was reassigned
    @ManyToOne
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    // Employee's previous manager
    @ManyToOne
    @JoinColumn(name = "previous_manager_id", nullable = false)
    private Employee previousManager;

    // Employee's new manager
    @ManyToOne
    @JoinColumn(name = "new_manager_id", nullable = false)
    private Employee newManager;

    // Admin who performed the reassignment
    @ManyToOne
    @JoinColumn(name = "reassigned_by", nullable = false)
    private Employee reassignedBy;

    // Date and time of reassignment
    @Column(nullable = false)
    private LocalDateTime reassignedAt;

    public ManagerReassignment() {
    }

    @PrePersist
    protected void onCreate() {
        reassignedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public Employee getPreviousManager() {
        return previousManager;
    }

    public void setPreviousManager(Employee previousManager) {
        this.previousManager = previousManager;
    }

    public Employee getNewManager() {
        return newManager;
    }

    public void setNewManager(Employee newManager) {
        this.newManager = newManager;
    }

    public Employee getReassignedBy() {
        return reassignedBy;
    }

    public void setReassignedBy(Employee reassignedBy) {
        this.reassignedBy = reassignedBy;
    }

    public LocalDateTime getReassignedAt() {
        return reassignedAt;
    }
}
