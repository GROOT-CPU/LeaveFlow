
document.addEventListener("DOMContentLoaded", async function () {

    // ==========================================
    // LEAVE YEAR SELECTOR
    // ==========================================

    const leaveYearSelector =
        document.getElementById("leaveYearSelector");
2
    const selectedYearMessage =
        document.getElementById("selectedYearMessage");

    const currentYear = new Date().getFullYear();

    // Populate previous, current and next year
    for (let year = currentYear - 1; year <= currentYear + 1; year++) {

        const option = document.createElement("option");

        option.value = year;
        option.textContent = year;

        leaveYearSelector.appendChild(option);
    }

    // Select current year by default
    leaveYearSelector.value = currentYear;


    // ==========================================
    // LOAD EMPLOYEE LEAVE BALANCE
    // ==========================================

    async function loadLeaveBalance() {

        const selectedYear = leaveYearSelector.value;

        try {

            const balance = await apiRequest(
                `/api/leaves/balance/my-balance?year=${selectedYear}`
            );

            document.getElementById("availableBalance").textContent =
                balance.remainingEL ?? "--";

            document.getElementById("usedBalance").textContent =
                balance.usedEL ?? "--";

            document.getElementById("allocatedBalance").textContent =
                balance.allocatedEL ?? "--";

            selectedYearMessage.textContent =
                `Showing leave balance for ${selectedYear}`;

            selectedYearMessage.style.color = "#16a34a";

        } catch (error) {

            document.getElementById("dashboardMessage").textContent =
                error.message;

            selectedYearMessage.textContent =
                `Unable to load balance for ${selectedYear}`;

            selectedYearMessage.style.color = "#dc2626";

        }
    }

    // Load balance when year changes
    leaveYearSelector.addEventListener("change", loadLeaveBalance);

    // Load current year's balance initially
    await loadLeaveBalance();


    // ==========================================
    // LOGOUT
    // ==========================================

    document.getElementById("logoutButton").addEventListener(
        "click",
        logout
    );


    // ==========================================
    // LEAVE FORM CONTROLS
    // ==========================================

    const applyLeaveButton =
        document.getElementById("applyLeaveButton");

    const leaveFormSection =
        document.getElementById("leaveFormSection");

    const leaveForm =
        document.getElementById("leaveForm");

    const cancelLeaveButton =
        document.getElementById("cancelLeaveButton");

    const leaveFormMessage =
        document.getElementById("leaveFormMessage");

    applyLeaveButton.addEventListener("click", function () {

        leaveFormSection.hidden = false;
        leaveFormMessage.textContent = "";

        leaveFormSection.scrollIntoView({
            behavior: "smooth"
        });

    });

    cancelLeaveButton.addEventListener("click", function () {

        leaveForm.reset();
        leaveFormSection.hidden = true;
        leaveFormMessage.textContent = "";

    });


    // ==========================================
    // SUBMIT LEAVE APPLICATION
    // ==========================================

    leaveForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        const startDate =
            document.getElementById("startDate").value;

        const endDate =
            document.getElementById("endDate").value;

        const reason =
            document.getElementById("reason").value.trim();

        const submitButton =
            leaveForm.querySelector('button[type="submit"]');

        leaveFormMessage.textContent = "";

        if (endDate < startDate) {

            leaveFormMessage.textContent =
                "End date cannot be before start date.";

            leaveFormMessage.style.color = "#dc2626";
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = "Submitting...";

        try {

            await apiRequest("/api/leaves", {
                method: "POST",
                body: JSON.stringify({
                    startDate: startDate,
                    endDate: endDate,
                    reason: reason
                })
            });

            leaveFormMessage.textContent =
                "Leave application submitted successfully!";

            leaveFormMessage.style.color = "#16a34a";

            leaveForm.reset();

            // Refresh the currently selected year's balance
            await loadLeaveBalance();

            await loadLeaveHistory();

        } catch (error) {

            leaveFormMessage.textContent = error.message;
            leaveFormMessage.style.color = "#dc2626";

        } finally {

            submitButton.disabled = false;
            submitButton.textContent = "Submit Application";

        }

    });


    // ==========================================
    // LOAD EMPLOYEE LEAVE HISTORY
    // ==========================================

    async function loadLeaveHistory() {

        const historyBody =
            document.getElementById("leaveHistoryBody");

        const historyMessage =
            document.getElementById("historyMessage");

        historyBody.innerHTML = `
            <tr>
                <td colspan="8">Loading leave history...</td>
            </tr>
        `;

        historyMessage.textContent = "";

        try {

            const requests = await apiRequest(
                "/api/leaves/my-requests"
            );

            historyBody.innerHTML = "";

            if (!Array.isArray(requests) || requests.length === 0) {

                historyBody.innerHTML = `
                    <tr>
                        <td colspan="8">No leave applications found.</td>
                    </tr>
                `;

                return;
            }

            requests.forEach(function (leave) {

                const row = document.createElement("tr");

                const appliedDate = leave.appliedAt
                    ? new Date(leave.appliedAt).toLocaleDateString()
                    : "-";

                const leaveDates =
                    `${leave.startDate} to ${leave.endDate}`;

                const status = leave.status || "PENDING";

                const cells = [
                    appliedDate,
                    leaveDates,
                    leave.totalDays ?? "-",
                    leave.reason ?? "-",
                    leave.elDays ?? "-",
                    leave.lopDays ?? "-",
                    status,
                    leave.managerComment || "-"
                ];

                cells.forEach(function (value, index) {

                    const cell = document.createElement("td");

                    cell.textContent = value;

                    if (index === 6) {
                        cell.classList.add(
                            "status",
                            status.toLowerCase()
                        );
                    }

                    row.appendChild(cell);

                });

                historyBody.appendChild(row);

            });

        } catch (error) {

            historyBody.innerHTML = `
                <tr>
                    <td colspan="8">Unable to load leave history.</td>
                </tr>
            `;

            historyMessage.textContent = error.message;

        }

    }


    //HISTORY BUTTONS
    

    document.getElementById("viewHistoryButton")
        .addEventListener("click", function () {

            document.getElementById("leaveHistorySection")
                .scrollIntoView({
                    behavior: "smooth"
                });

        });

    document.getElementById("refreshHistoryButton")
        .addEventListener("click", loadLeaveHistory);


    // Load history automatically when dashboard opens
    await loadLeaveHistory();

});
