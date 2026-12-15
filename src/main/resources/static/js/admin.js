
document.addEventListener("DOMContentLoaded", function () {

    // GET HTML ELEMENTS

    const employeesBody =
        document.getElementById("employeesBody");

    const adminMessage =
        document.getElementById("adminMessage");

    const registrationSection =
        document.getElementById("registrationSection");

    const registrationForm =
        document.getElementById("employeeRegistrationForm");

    const registrationMessage =
        document.getElementById("registrationMessage");

    const roleSelect =
        document.getElementById("role");

    const managerField =
        document.getElementById("managerField");

    const managerSelect =
        document.getElementById("managerId");

    const employeeDetailsSection =
        document.getElementById("employeeDetailsSection");

    let employees = [];


    // LOGOUT

    document.getElementById("logoutButton")
        .addEventListener("click", logout);


    // SHOW / HIDE MANAGER FIELD

    function updateManagerField() {

        const selectedRole = roleSelect.value;

        const shouldShow = selectedRole === "EMPLOYEE";

        if (shouldShow) {

            managerField.hidden = false;
            managerField.style.display = "flex";
            managerSelect.required = true;

        } else {

            managerField.hidden = true;
            managerField.style.display = "none";
            managerSelect.required = false;
            managerSelect.value = "";

        }
    }

    roleSelect.addEventListener("change", updateManagerField);

    updateManagerField();


    // LOAD ALL ACCOUNTS

    async function loadEmployees() {

        employeesBody.innerHTML = `
            <tr>
                <td colspan="9">Loading accounts...</td>
            </tr>
        `;

        adminMessage.textContent = "";

        try {

            employees = await apiRequest("/api/employees");

            employeesBody.innerHTML = "";

            if (!Array.isArray(employees) || employees.length === 0) {

                employeesBody.innerHTML = `
                    <tr>
                        <td colspan="9">No accounts found.</td>
                    </tr>
                `;

                await loadManagers();
                return;
            }

            employees.forEach(function (employee) {

                const row = document.createElement("tr");

                const values = [
                    employee.id,
                    employee.employeeCode,
                    employee.employeeName,
                    employee.email,
                    employee.department || "-",
                    employee.role,
                    employee.managerName || "-"
                ];

                values.forEach(function (value) {

                    const cell = document.createElement("td");
                    cell.textContent = value;
                    row.appendChild(cell);

                });


                // ACCOUNT STATUS

                const statusCell = document.createElement("td");

                const statusBadge = document.createElement("span");

                statusBadge.textContent =
                    employee.enabled ? "Active" : "Inactive";

                statusBadge.className = employee.enabled
                    ? "status-badge status-approved"
                    : "status-badge status-rejected";

                statusCell.appendChild(statusBadge);

                row.appendChild(statusCell);


                // ACTION BUTTON

                const actionCell = document.createElement("td");

                const accountButton =
                    document.createElement("button");

                accountButton.type = "button";

                if (employee.enabled) {

                    accountButton.textContent = "Deactivate";
                    accountButton.className = "btn-danger";

                } else {

                    accountButton.textContent = "Activate";
                    accountButton.className = "btn-success";

                }


                // ACTIVATE / DEACTIVATE ACCOUNT

                accountButton.addEventListener(
                    "click",
                    async function (event) {

                        event.stopPropagation();

                        const action = employee.enabled
                            ? "deactivate"
                            : "activate";

                        const confirmed = confirm(
                            `Are you sure you want to ${action} ${employee.employeeName}'s account?`
                        );

                        if (!confirmed) {
                            return;
                        }

                        accountButton.disabled = true;

                        accountButton.textContent =
                            action === "activate"
                                ? "Activating..."
                                : "Deactivating...";

                        try {

                            await apiRequest(
                                `/api/employees/${employee.id}/${action}`,
                                {
                                    method: "PUT"
                                }
                            );

                            adminMessage.textContent =
                                `${employee.employeeName}'s account was ${action}d successfully.`;

                            adminMessage.style.color = "#16a34a";

                            await loadEmployees();

                        } catch (error) {

                            adminMessage.textContent = error.message;
                            adminMessage.style.color = "#dc2626";

                            accountButton.disabled = false;

                            accountButton.textContent =
                                action === "activate"
                                    ? "Activate"
                                    : "Deactivate";

                        }

                    }
                );

                actionCell.appendChild(accountButton);

                row.appendChild(actionCell);


                // CLICK ROW TO VIEW DETAILS

                row.style.cursor = "pointer";

                row.addEventListener("click", function () {

                    loadEmployeeDetails(employee.id);

                });

                employeesBody.appendChild(row);

            });

            await loadManagers();

        } catch (error) {

            employeesBody.innerHTML = `
                <tr>
                    <td colspan="9">Unable to load accounts.</td>
                </tr>
            `;

            adminMessage.textContent = error.message;

        }

    }


    // LOAD ACTIVE MANAGERS ONLY

    async function loadManagers() {

        managerSelect.innerHTML = `
            <option value="">Select manager</option>
        `;

        const managers = employees.filter(function (employee) {

            return employee.role === "MANAGER" &&
                   employee.enabled === true;

        });

        managers.forEach(function (manager) {

            const option = document.createElement("option");

            option.value = manager.id;

            option.textContent =
                `${manager.employeeName} (${manager.employeeCode})`;

            managerSelect.appendChild(option);

        });

    }


    // OPEN REGISTRATION FORM

    document.getElementById("showRegistrationButton")
        .addEventListener("click", function () {

            registrationSection.hidden = false;

            registrationMessage.textContent = "";

            updateManagerField();

            registrationSection.scrollIntoView({
                behavior: "smooth"
            });

        });


    // CANCEL REGISTRATION

    document.getElementById("cancelRegistrationButton")
        .addEventListener("click", function () {

            registrationForm.reset();

            updateManagerField();

            registrationSection.hidden = true;

            registrationMessage.textContent = "";

        });


    // REGISTER NEW ACCOUNT

    registrationForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        const role = roleSelect.value;

        const employeeData = {

            employeeCode:
                document.getElementById("employeeCode").value.trim(),

            employeeName:
                document.getElementById("employeeName").value.trim(),

            email:
                document.getElementById("employeeEmail").value.trim(),

            password:
                document.getElementById("employeePassword").value,

            department:
                document.getElementById("department").value.trim(),

            role: role,

            managerId: role === "EMPLOYEE"
                ? Number(managerSelect.value)
                : null

        };

        if (role === "EMPLOYEE" && !employeeData.managerId) {

            registrationMessage.textContent =
                "Please select an assigned manager.";

            registrationMessage.style.color = "#dc2626";

            return;

        }

        const submitButton =
            registrationForm.querySelector('button[type="submit"]');

        submitButton.disabled = true;
        submitButton.textContent = "Registering...";

        registrationMessage.textContent = "";

        try {

            const createdEmployee = await apiRequest(
                "/api/employees",
                {
                    method: "POST",
                    body: JSON.stringify(employeeData)
                }
            );

            registrationMessage.textContent =
                `Account ${createdEmployee.employeeName} registered successfully!`;

            registrationMessage.style.color = "#16a34a";

            registrationForm.reset();

            updateManagerField();

            await loadEmployees();

        } catch (error) {

            registrationMessage.textContent = error.message;

            registrationMessage.style.color = "#dc2626";

        } finally {

            submitButton.disabled = false;
            submitButton.textContent = "Register Employee";

        }

    });


    // LOAD ACCOUNT DETAILS

    async function loadEmployeeDetails(employeeId) {

        try {

            const employee = await apiRequest(
                `/api/employees/${employeeId}`
            );

            const container =
                document.getElementById("employeeDetails");

            container.innerHTML = "";

            const details = [
                ["Employee ID", employee.id],
                ["Employee Code", employee.employeeCode],
                ["Employee Name", employee.employeeName],
                ["Email", employee.email],
                ["Department", employee.department || "-"],
                ["Role", employee.role],
                ["Manager", employee.managerName || "Not assigned"],
                ["Account Status", employee.enabled ? "Active" : "Inactive"]
            ];

            details.forEach(function (detail) {

                const paragraph = document.createElement("p");

                const label = document.createElement("strong");

                label.textContent = detail[0] + ": ";

                paragraph.appendChild(label);

                paragraph.appendChild(
                    document.createTextNode(detail[1] ?? "-")
                );

                container.appendChild(paragraph);

            });

            employeeDetailsSection.hidden = false;

            employeeDetailsSection.scrollIntoView({
                behavior: "smooth"
            });

        } catch (error) {

            adminMessage.textContent = error.message;

        }

    }


    // CLOSE EMPLOYEE DETAILS

    document.getElementById("closeDetailsButton")
        .addEventListener("click", function () {

            employeeDetailsSection.hidden = true;

        });


    // REFRESH ACCOUNT LIST

    document.getElementById("refreshEmployeesButton")
        .addEventListener("click", loadEmployees);


    // INITIAL LOAD

    loadEmployees();

});
