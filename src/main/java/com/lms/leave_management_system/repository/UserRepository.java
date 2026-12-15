
package com.lms.leave_management_system.repository;

import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.Role;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRoleAndEnabled(Role role, boolean enabled);
}
