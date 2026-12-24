
document.addEventListener("DOMContentLoaded", function () {

    // GET HTML ELEMENTS

    const requestsBody =
        document.getElementById("managerRequestsBody");

    const managerMessage =
        document.getElementById("managerMessage");

    const statusFilter =
        document.getElementById("statusFilter");

    const reviewSection =
        document.getElementById("reviewSection");

    const reviewForm =
        document.getElementById("reviewForm");

    const reviewMessage =
        document.getElementById("reviewMessage");

    let selectedRequestId = null;


    // IDENTIFY MANAGER TABLE

    const managerTable = requestsBody.closest("table");

    if (managerTable) {
        managerTable.classList.add("manager-requests-table");
    }


    // LOGOUT

    document.getElementById("logoutButton")
        .addEventListener("click", logout);


    // LOAD TEAM LEAVE REQUESTS

    async function loadLeaveRequests() {

        requestsBody.innerHTML = `
            <tr>
                <td colspan="10">Loading leave requests...</td>
            </tr>
        `;

        managerMessage.textContent = "";

        try {

            const status = statusFilter.value;

            let url = "/api/manager/leaves";

            if (status) {
                url += `?status=${encodeURIComponent(status)}`;
            }

            const requests = await apiRequest(url);

            requestsBody.innerHTML = "";

            if (!Array.isArray(requests) || requests.length === 0) {

                requestsBody.innerHTML = `
                    <tr>
                        <td colspan="10">
                            No leave requests found.
                        </td>
                    </tr>
                `;

                return;
            }


            // CREATE EACH LEAVE REQUEST ROW

            requests.forEach(function (leave) {

                const row = document.createElement("tr");

                const cells = [
                    leave.employeeName ?? "-",
                    leave.employeeCode ?? "-",
                    `${leave.startDate} to ${leave.endDate}`,
                    leave.totalDays ?? "-",
                    leave.reason ?? "-",
                    leave.status ?? "-",
                    leave.elDays ?? 0,
                    leave.lopDays ?? 0,
                    leave.managerComment || "-"
                ];


                // CREATE TABLE CELLS

                cells.forEach(function (value, index) {

                    const cell = document.createElement("td");

                    // STATUS COLUMN

                    if (index === 5) {

                        const badge = document.createElement("span");

                        const statusValue =
                            String(value).toUpperCase();

                        badge.textContent = statusValue;

                        badge.classList.add(
                            "leave-status-badge",
                            `leave-status-${statusValue.toLowerCase()}`
                        );

                        cell.classList.add("leave-status-cell");

                        cell.appendChild(badge);

                    } else {

                        cell.textContent = value;

                    }

                    row.appendChild(cell);

                });


                // ACTION COLUMN

                const actionCell = document.createElement("td");

                if (leave.status === "PENDING") {

                    const reviewButton =
                        document.createElement("button");

                    reviewButton.textContent = "Review";

                    reviewButton.classList.add("primary-button");

                    reviewButton.addEventListener("click", function () {

                        openReviewForm(leave);

                    });

                    actionCell.appendChild(reviewButton);

                } else {

                    actionCell.textContent = "Reviewed";

                }

                row.appendChild(actionCell);

                requestsBody.appendChild(row);

            });

        } catch (error) {

            requestsBody.innerHTML = `
                <tr>
                    <td colspan="10">
                        Unable to load leave requests.
                    </td>
                </tr>
            `;

            managerMessage.textContent = error.message;

        }

    }


    // OPEN REVIEW FORM

    function openReviewForm(leave) {

        selectedRequestId = leave.id;

        reviewForm.reset();

        reviewMessage.textContent = "";


        // DISPLAY EMPLOYEE AND LEAVE DETAILS

        const detailsContainer =
            document.getElementById("selectedRequestDetails");

        detailsContainer.replaceChildren();

        const details = [
            ["Employee", leave.employeeName ?? "-"],
            ["Employee Code", leave.employeeCode ?? "-"],
            ["Leave Dates", `${leave.startDate} to ${leave.endDate}`],
            ["Total Days", leave.totalDays ?? "-"]
        ];

        details.forEach(function (item) {

            const paragraph = document.createElement("p");

            const label = document.createElement("strong");

            label.textContent = item[0] + ": ";

            paragraph.appendChild(label);

            paragraph.appendChild(
                document.createTextNode(item[1])
            );

            detailsContainer.appendChild(paragraph);

        });


        // DISPLAY REASON FOR LEAVE

        const reasonContainer = document.createElement("div");

        reasonContainer.classList.add("leave-reason-display");

        const reasonTitle = document.createElement("h4");

        reasonTitle.textContent = "Reason for Leave";

        const reasonText = document.createElement("p");

        reasonText.textContent = leave.reason || "No reason provided.";

        reasonContainer.appendChild(reasonTitle);

        reasonContainer.appendChild(reasonText);

        detailsContainer.appendChild(reasonContainer);


        // SHOW REVIEW SECTION

        reviewSection.hidden = false;

        reviewSection.scrollIntoView({
            behavior: "smooth"
        });

    }


    // CANCEL REVIEW

    document.getElementById("cancelReviewButton")
        .addEventListener("click", function () {

            reviewForm.reset();

            reviewSection.hidden = true;

            selectedRequestId = null;

            reviewMessage.textContent = "";

        });


    // SUBMIT APPROVE / REJECT DECISION

    reviewForm.addEventListener("submit", async function (event) {

        event.preventDefault();

        if (selectedRequestId === null) {
            return;
        }

        const status =
            document.getElementById("reviewStatus").value;

        const managerComment =
            document.getElementById("managerComment").value.trim();

        if (!status) {

            reviewMessage.textContent =
                "Please select Approve or Reject.";

            reviewMessage.style.color = "#dc2626";

            return;

        }

        const submitButton =
            reviewForm.querySelector('button[type="submit"]');

        submitButton.disabled = true;

        submitButton.textContent = "Submitting...";

        reviewMessage.textContent = "";

        try {

            await apiRequest(
                `/api/manager/leaves/${selectedRequestId}/review`,
                {
                    method: "PUT",

                    body: JSON.stringify({
                        status: status,
                        managerComment: managerComment
                    })
                }
            );

            reviewMessage.textContent =
                `Leave request ${status.toLowerCase()} successfully!`;

            reviewMessage.style.color = "#16a34a";

            reviewForm.reset();

            selectedRequestId = null;

            await loadLeaveRequests();

            setTimeout(function () {

                reviewSection.hidden = true;

                reviewMessage.textContent = "";

            }, 1500);

        } catch (error) {

            reviewMessage.textContent = error.message;

            reviewMessage.style.color = "#dc2626";

        } finally {

            submitButton.disabled = false;

            submitButton.textContent = "Submit Review";

        }

    });


    // FILTER AND REFRESH BUTTONS

    statusFilter.addEventListener(
        "change",
        loadLeaveRequests
    );

    document.getElementById("refreshRequestsButton")
        .addEventListener("click", loadLeaveRequests);


    // INITIAL LOAD

    loadLeaveRequests();

});
