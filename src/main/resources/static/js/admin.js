
document.addEventListener("DOMContentLoaded", function () {

    // GET HTML ELEMENTS

    const employeesBody = document.getElementById("employeesBody");
    const adminMessage = document.getElementById("adminMessage");

    const registrationSection = document.getElementById("registrationSection");
    const registrationForm = document.getElementById("employeeRegistrationForm");
    const registrationMessage = document.getElementById("registrationMessage");

    const roleSelect = document.getElementById("role");
    const managerField = document.getElementById("managerField");
    const managerSelect = document.getElementById("managerId");

    const employeeDetailsSection = document.getElementById("employeeDetailsSection");

    // SMART MANAGER REASSIGNMENT ELEMENTS

    const reassignmentMessage =
        document.getElementById("reassignmentMessage");

    const inactiveManagersBody =
        document.getElementById("inactiveManagersBody");

    const reassignmentEmployeesBody =
        document.getElementById("reassignmentEmployeesBody");

    const replacementManagerSelect =
        document.getElementById("replacementManagerId");

    const reassignmentFormSection =
        document.getElementById("reassignmentFormSection");

    const selectedInactiveManager =
        document.getElementById("selectedInactiveManager");

    const reassignmentHistoryBody =
        document.getElementById("reassignmentHistoryBody");

    const refreshReassignmentButton =
        document.getElementById("refreshReassignmentButton");

    const reassignEmployeesButton =
        document.getElementById("reassignEmployeesButton");

    const cancelReassignmentButton =
        document.getElementById("cancelReassignmentButton");

    let employees = [];

    let currentInactiveManager = null;


    // LOGOUT

    const logoutButton = document.getElementById("logoutButton");

    if (logoutButton) {
        logoutButton.addEventListener("click", logout);
    }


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
                <td colspan="9">Loading employees...</td>
            </tr>
        `;

        adminMessage.textContent = "";

        try {

            employees = await apiRequest("/api/employees");

            employeesBody.innerHTML = "";

            if (!Array.isArray(employees) || employees.length === 0) {

                employeesBody.innerHTML = `
                    <tr>
                        <td colspan="9">No employees found.</td>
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
                    cell.textContent = value ?? "-";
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


                // ACTION BUTTONS

                const actionCell = document.createElement("td");

                // CHANGE MANAGER BUTTON - EMPLOYEE ACCOUNTS ONLY

                if (employee.role === "EMPLOYEE") {

                    const changeManagerButton =
                        document.createElement("button");

                    changeManagerButton.type = "button";
                    changeManagerButton.textContent = "Change Manager";
                    changeManagerButton.className = "primary-button";

                    changeManagerButton.style.marginRight = "6px";

                    changeManagerButton.addEventListener(
                        "click",
                        function (event) {

                            event.stopPropagation();

                            openIndividualManagerChange(
                                employee,
                                actionCell,
                                changeManagerButton
                            );

                        }
                    );

                    actionCell.appendChild(changeManagerButton);

                }


                // ACTIVATE / DEACTIVATE BUTTON

                const accountButton = document.createElement("button");

                accountButton.type = "button";

                if (employee.enabled) {

                    accountButton.textContent = "Deactivate";
                    accountButton.className = "btn-danger";

                } else {

                    accountButton.textContent = "Activate";
                    accountButton.className = "btn-success";

                }


                // ACTIVATE / DEACTIVATE ACCOUNT

                accountButton.addEventListener("click", async function (event) {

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

                        await loadManagerReassignmentData();

                    } catch (error) {

                        // DISPLAY MANAGER REASSIGNMENT WARNING

                        adminMessage.hidden = false;
                        adminMessage.style.display = "block";

                        adminMessage.style.color = "#dc2626";

                        if (action === "deactivate" &&
                            employee.role === "MANAGER") {

                            adminMessage.textContent =
                                "Manager deactivation blocked! " +
                                error.message +
                                " Please open Smart Manager Reassignment, transfer all assigned employees, and then deactivate this manager.";

                        } else {

                            adminMessage.textContent = error.message;

                        }

                        adminMessage.scrollIntoView({
                            behavior: "smooth",
                            block: "start"
                        });

                        accountButton.disabled = false;

                        accountButton.textContent =
                            action === "activate"
                                ? "Activate"
                                : "Deactivate";

                    }

                });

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
                    <td colspan="9">Unable to load employees.</td>
                </tr>
            `;

            adminMessage.textContent = error.message;
            adminMessage.style.color = "#dc2626";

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


    // INDIVIDUAL EMPLOYEE MANAGER CHANGE

    function openIndividualManagerChange(
        employee,
        actionCell,
        changeManagerButton
    ) {

        if (actionCell.querySelector(".individual-manager-controls")) {
            return;
        }

        const controls = document.createElement("div");

        controls.className = "individual-manager-controls";

        controls.style.marginTop = "8px";
        controls.style.display = "flex";
        controls.style.flexDirection = "column";
        controls.style.gap = "6px";

        // MANAGER DROPDOWN

        const managerDropdown = document.createElement("select");

        managerDropdown.style.maxWidth = "220px";

        const defaultOption = document.createElement("option");

        defaultOption.value = "";
        defaultOption.textContent = "Select new manager";

        managerDropdown.appendChild(defaultOption);

        // SHOW ALL ACTIVE MANAGERS

        const activeManagers = employees.filter(function (manager) {

            return manager.role === "MANAGER" &&
                   manager.enabled === true;

        });

        activeManagers.forEach(function (manager) {

            const option = document.createElement("option");

            option.value = manager.id;

            option.textContent =
                `${manager.employeeName} (${manager.employeeCode})`;

            managerDropdown.appendChild(option);

        });

        // SAVE BUTTON

        const saveButton = document.createElement("button");

        saveButton.type = "button";
        saveButton.textContent = "Save Manager";
        saveButton.className = "btn-success";

        // CANCEL BUTTON

        const cancelButton = document.createElement("button");

        cancelButton.type = "button";
        cancelButton.textContent = "Cancel";
        cancelButton.className = "btn-danger";

        // BUTTON CONTAINER

        const buttonContainer = document.createElement("div");

        buttonContainer.style.display = "flex";
        buttonContainer.style.gap = "6px";

        buttonContainer.appendChild(saveButton);
        buttonContainer.appendChild(cancelButton);

        controls.appendChild(managerDropdown);
        controls.appendChild(buttonContainer);

        actionCell.appendChild(controls);

        changeManagerButton.disabled = true;


        // CANCEL MANAGER CHANGE

        cancelButton.addEventListener("click", function (event) {

            event.stopPropagation();

            controls.remove();

            changeManagerButton.disabled = false;

        });


        // SAVE MANAGER CHANGE

        saveButton.addEventListener("click", async function (event) {

            event.stopPropagation();

            const newManagerId = Number(managerDropdown.value);

            if (!newManagerId) {

                adminMessage.textContent =
                    "Please select a new active manager.";

                adminMessage.style.color = "#dc2626";

                return;

            }

            const selectedManager = employees.find(function (manager) {
                return manager.id === newManagerId;
            });

            if (!selectedManager) {

                adminMessage.textContent =
                    "Selected manager could not be found. Refresh and try again.";

                adminMessage.style.color = "#dc2626";

                return;

            }

            const confirmed = confirm(

                `Change ${employee.employeeName}'s manager from ` +
                `${employee.managerName || "Unassigned"} to ` +
                `${selectedManager.employeeName}?`

            );

            if (!confirmed) {
                return;
            }

            saveButton.disabled = true;
            cancelButton.disabled = true;
            managerDropdown.disabled = true;

            saveButton.textContent = "Saving...";

            try {

                await apiRequest(
                    `/api/employees/${employee.id}/manager`,
                    {
                        method: "PUT",

                        body: JSON.stringify({
                            managerId: newManagerId
                        })
                    }
                );

                adminMessage.textContent =
                    `${employee.employeeName}'s manager was changed to ` +
                    `${selectedManager.employeeName} successfully.`;

                adminMessage.style.color = "#16a34a";

                await loadEmployees();

                await loadManagerReassignmentData();

            } catch (error) {

                adminMessage.textContent = error.message;
                adminMessage.style.color = "#dc2626";

                saveButton.disabled = false;
                cancelButton.disabled = false;
                managerDropdown.disabled = false;

                saveButton.textContent = "Save Manager";

            }

        });

    }


    // SMART MANAGER REASSIGNMENT


    // DISPLAY REASSIGNMENT MESSAGE

    function showReassignmentMessage(message, color) {

        reassignmentMessage.textContent = message;
        reassignmentMessage.style.color = color;

    }


    // LOAD MANAGERS AND REASSIGNMENT HISTORY

    async function loadManagerReassignmentData() {

        inactiveManagersBody.innerHTML = `
            <tr>
                <td colspan="5">Loading managers with assigned employees...</td>
            </tr>
        `;

        reassignmentHistoryBody.innerHTML = `
            <tr>
                <td colspan="5">Loading reassignment history...</td>
            </tr>
        `;

        try {

            const [transitions, history] = await Promise.all([

                apiRequest("/api/manager-reassignment/transitions"),

                apiRequest("/api/manager-reassignment/history")

            ]);

            // DISPLAY ACTIVE AND INACTIVE MANAGERS

            inactiveManagersBody.innerHTML = "";

            if (!Array.isArray(transitions) ||
                transitions.length === 0) {

                inactiveManagersBody.innerHTML = `
                    <tr>
                        <td colspan="5">
                            No managers have employees requiring reassignment.
                        </td>
                    </tr>
                `;

            } else {

                transitions.forEach(function (manager) {

                    const row = document.createElement("tr");

                    const managerAccount = employees.find(function (employee) {
                        return employee.id === manager.managerId;
                    });

                    const isActive =
                        managerAccount ? managerAccount.enabled : null;

                    // MANAGER ID

                    const idCell = document.createElement("td");

                    idCell.textContent = manager.managerId;

                    row.appendChild(idCell);


                    // MANAGER NAME AND STATUS

                    const nameCell = document.createElement("td");

                    nameCell.style.whiteSpace = "nowrap";

                    const nameText = document.createElement("span");

                    nameText.textContent = manager.managerName;

                    nameCell.appendChild(nameText);

                    nameCell.appendChild(document.createTextNode(" "));

                    const statusBadge = document.createElement("span");

                    statusBadge.style.display = "inline-flex";
                    statusBadge.style.alignItems = "center";
                    statusBadge.style.marginLeft = "5px";
                    statusBadge.style.padding = "4px 9px";
                    statusBadge.style.borderRadius = "20px";
                    statusBadge.style.fontSize = "11px";
                    statusBadge.style.fontWeight = "600";
                    statusBadge.style.verticalAlign = "middle";

                    if (isActive === true) {

                        statusBadge.textContent = "Active";
                        statusBadge.style.backgroundColor = "#dcfce7";
                        statusBadge.style.color = "#166534";

                    } else if (isActive === false) {

                        statusBadge.textContent = "Inactive";
                        statusBadge.style.backgroundColor = "#fee2e2";
                        statusBadge.style.color = "#991b1b";

                    } else {

                        statusBadge.textContent = "Status unavailable";
                        statusBadge.style.backgroundColor = "#e5e7eb";
                        statusBadge.style.color = "#374151";

                    }

                    nameCell.appendChild(statusBadge);

                    row.appendChild(nameCell);


                    // ASSIGNED EMPLOYEE COUNT

                    const employeeCountCell = document.createElement("td");

                    employeeCountCell.textContent =
                        manager.affectedEmployeeCount;

                    row.appendChild(employeeCountCell);


                    // PENDING REQUEST COUNT

                    const pendingCell = document.createElement("td");

                    pendingCell.textContent =
                        manager.pendingLeaveRequestCount ??
                        manager.pendingRequestCount ?? 0;

                    row.appendChild(pendingCell);


                    // REASSIGN BUTTON

                    const actionCell = document.createElement("td");

                    const reassignButton =
                        document.createElement("button");

                    reassignButton.type = "button";

                    reassignButton.textContent = "Reassign All";

                    reassignButton.className = "primary-button";

                    reassignButton.addEventListener("click", function () {

                        openReassignmentForm(manager);

                    });

                    actionCell.appendChild(reassignButton);

                    row.appendChild(actionCell);

                    inactiveManagersBody.appendChild(row);

                });

            }


            // DISPLAY REASSIGNMENT HISTORY

            reassignmentHistoryBody.innerHTML = "";

            if (!Array.isArray(history) || history.length === 0) {

                reassignmentHistoryBody.innerHTML = `
                    <tr>
                        <td colspan="5">
                            No reassignment history available.
                        </td>
                    </tr>
                `;

            } else {

                history.forEach(function (record) {

                    const row = document.createElement("tr");

                    let reassignmentDate = "-";

                    if (record.reassignedAt) {

                        const date = new Date(record.reassignedAt);

                        reassignmentDate =
                            isNaN(date.getTime())
                                ? record.reassignedAt
                                : date.toLocaleString();

                    }

                    const values = [

                        record.employeeName || "-",

                        record.previousManagerName || "-",

                        record.newManagerName || "-",

                        record.reassignedBy || "-",

                        reassignmentDate

                    ];

                    values.forEach(function (value) {

                        const cell = document.createElement("td");

                        cell.textContent = value;

                        row.appendChild(cell);

                    });

                    reassignmentHistoryBody.appendChild(row);

                });

            }

        } catch (error) {

            inactiveManagersBody.innerHTML = `
                <tr>
                    <td colspan="5">
                        Unable to load managers requiring reassignment.
                    </td>
                </tr>
            `;

            reassignmentHistoryBody.innerHTML = `
                <tr>
                    <td colspan="5">
                        Unable to load reassignment history.
                    </td>
                </tr>
            `;

            showReassignmentMessage(
                error.message,
                "#dc2626"
            );

        }

    }


    // OPEN REASSIGNMENT FORM

    function openReassignmentForm(manager) {

        currentInactiveManager = manager;

        const managerAccount = employees.find(function (employee) {
            return employee.id === manager.managerId;
        });

        const managerStatus = managerAccount
            ? (managerAccount.enabled ? "Active" : "Inactive")
            : "Status unavailable";

        selectedInactiveManager.textContent =
            `Manager: ${manager.managerName} (${managerStatus}) | ` +
            `Assigned Employees: ${manager.affectedEmployeeCount} | ` +
            `Pending Requests: ${
                manager.pendingLeaveRequestCount ??
                manager.pendingRequestCount ?? 0
            }`;

        reassignmentEmployeesBody.innerHTML = "";

        // FIND EMPLOYEES ASSIGNED TO THIS MANAGER

        const assignedEmployees = employees.filter(function (employee) {

            return employee.role === "EMPLOYEE" &&
                   employee.managerName === manager.managerName;

        });

        if (assignedEmployees.length === 0) {

            reassignmentEmployeesBody.innerHTML = `
                <tr>
                    <td colspan="6">
                        Employee details could not be matched in the employee list.
                        The backend will still validate the reassignment.
                    </td>
                </tr>
            `;

        } else {

            assignedEmployees.forEach(function (employee) {

                const row = document.createElement("tr");

                const values = [
                    employee.id,
                    employee.employeeCode,
                    employee.employeeName,
                    employee.email,
                    employee.department || "-"
                ];

                values.forEach(function (value) {

                    const cell = document.createElement("td");

                    cell.textContent = value ?? "-";

                    row.appendChild(cell);

                });

                const includedCell = document.createElement("td");

                includedCell.textContent = "Included";

                row.appendChild(includedCell);

                reassignmentEmployeesBody.appendChild(row);

            });

        }


        // LOAD ACTIVE REPLACEMENT MANAGERS

        replacementManagerSelect.innerHTML = `
            <option value="">
                Select replacement manager
            </option>
        `;

        const activeManagers = employees.filter(function (employee) {

            return employee.role === "MANAGER" &&
                   employee.enabled === true &&
                   employee.id !== manager.managerId;

        });

        activeManagers.forEach(function (activeManager) {

            const option = document.createElement("option");

            option.value = activeManager.id;

            option.textContent =
                `${activeManager.employeeName} (${activeManager.employeeCode})`;

            replacementManagerSelect.appendChild(option);

        });


        reassignmentFormSection.hidden = false;

        showReassignmentMessage(
            "",
            "#16a34a"
        );

        reassignmentFormSection.scrollIntoView({
            behavior: "smooth",
            block: "start"
        });

    }


    // CANCEL REASSIGNMENT

    cancelReassignmentButton.addEventListener("click", function () {

        currentInactiveManager = null;

        reassignmentFormSection.hidden = true;

        replacementManagerSelect.value = "";

        reassignmentEmployeesBody.innerHTML = "";

        showReassignmentMessage("", "#16a34a");

    });


    // REASSIGN EMPLOYEES

    reassignEmployeesButton.addEventListener("click", async function () {

        if (!currentInactiveManager) {

            showReassignmentMessage(
                "Please select a manager first.",
                "#dc2626"
            );

            return;

        }

        const newManagerId = Number(
            replacementManagerSelect.value
        );

        if (!newManagerId) {

            showReassignmentMessage(
                "Please select an active replacement manager.",
                "#dc2626"
            );

            return;

        }

        const selectedManager = employees.find(function (employee) {
            return employee.id === newManagerId;
        });

        if (!selectedManager ||
            selectedManager.role !== "MANAGER" ||
            selectedManager.enabled !== true) {

            showReassignmentMessage(
                "Please select a valid active manager.",
                "#dc2626"
            );

            return;

        }

        const confirmed = confirm(

            `Are you sure you want to reassign all ` +
            `${currentInactiveManager.affectedEmployeeCount} employees from ` +
            `${currentInactiveManager.managerName} to ` +
            `${selectedManager.employeeName}?`

        );

        if (!confirmed) {
            return;
        }

        reassignEmployeesButton.disabled = true;

        reassignEmployeesButton.textContent =
            "Reassigning Employees...";

        try {

            await apiRequest(
                "/api/manager-reassignment/reassign",
                {
                    method: "POST",

                    body: JSON.stringify({

                        previousManagerId:
                            currentInactiveManager.managerId,

                        newManagerId: newManagerId

                    })
                }
            );

            const previousManagerName =
                currentInactiveManager.managerName;

            reassignmentFormSection.hidden = true;

            currentInactiveManager = null;

            replacementManagerSelect.value = "";

            await loadEmployees();

            await loadManagerReassignmentData();

            showReassignmentMessage(
                "Successfully reassigned all employees from " +
                previousManagerName +
                " to " +
                selectedManager.employeeName +
                ". You can now deactivate the previous manager from Employee Management.",
                "#16a34a"
            );

        } catch (error) {

            showReassignmentMessage(
                error.message,
                "#dc2626"
            );

        } finally {

            reassignEmployeesButton.disabled = false;

            reassignEmployeesButton.textContent =
                "Reassign All Employees";

        }

    });


    // REFRESH REASSIGNMENT DATA

    refreshReassignmentButton.addEventListener("click", async function () {

        refreshReassignmentButton.disabled = true;

        refreshReassignmentButton.textContent = "Refreshing...";

        await loadEmployees();

        await loadManagerReassignmentData();

        refreshReassignmentButton.disabled = false;

        refreshReassignmentButton.textContent = "↻ Refresh";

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

            await loadManagerReassignmentData();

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

            const container = document.getElementById("employeeDetails");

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

        } catch (error) {

            adminMessage.textContent = error.message;
            adminMessage.style.color = "#dc2626";

        }

    }


    // CLOSE EMPLOYEE DETAILS

    document.getElementById("closeDetailsButton")
        .addEventListener("click", function () {

            employeeDetailsSection.hidden = true;

        });


    // REFRESH EMPLOYEE LIST

    document.getElementById("refreshEmployeesButton")
        .addEventListener("click", loadEmployees);


    // INITIAL LOAD

    async function initializeDashboard() {

        await loadEmployees();

        await loadManagerReassignmentData();

    }

    initializeDashboard();

});
