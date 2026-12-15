
package com.lms.leave_management_system.config;

import com.lms.leave_management_system.entity.Employee;
import com.lms.leave_management_system.entity.LeaveBalance;
import com.lms.leave_management_system.entity.User;
import com.lms.leave_management_system.enums.Role;
import com.lms.leave_management_system.repository.EmployeeRepository;
import com.lms.leave_management_system.repository.LeaveBalanceRepository;
import com.lms.leave_management_system.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
@ConditionalOnProperty(
        prefix = "app.bootstrap-admin",
        name = "enabled",
        havingValue = "true"
)
public class BootstrapAdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final EmployeeRepository employeeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap-admin.email}")
    private String email;

    @Value("${app.bootstrap-admin.password}")
    private String password;

    @Value("${app.bootstrap-admin.employee-code}")
    private String employeeCode;

    @Value("${app.bootstrap-admin.name}")
    private String employeeName;

    public BootstrapAdminInitializer(
            UserRepository userRepository,
            EmployeeRepository employeeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.employeeRepository = employeeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {

        if (userRepository.count() > 0) {
            System.out.println(
                    "Admin initialization skipped: Users already exist."
            );
            return;
        }

        User adminUser = new User();
        adminUser.setEmail(email);
        adminUser.setPassword(passwordEncoder.encode(password));
        adminUser.setRole(Role.ADMIN);
        adminUser.setEnabled(true);

        User savedUser = userRepository.save(adminUser);

        Employee adminEmployee = new Employee();
        adminEmployee.setEmployeeCode(employeeCode);
        adminEmployee.setEmployeeName(employeeName);
        adminEmployee.setEmail(email);
        adminEmployee.setDepartment("Administration");
        adminEmployee.setUser(savedUser);
        adminEmployee.setManager(null);

        Employee savedEmployee = employeeRepository.save(adminEmployee);

        LeaveBalance balance = new LeaveBalance();
        balance.setEmployee(savedEmployee);
        balance.setLeaveYear(LocalDate.now().getYear());
        balance.setAllocatedEL(18);
        balance.setUsedEL(0);

        leaveBalanceRepository.save(balance);

        System.out.println("Initial ADMIN account created successfully.");
    }
}
