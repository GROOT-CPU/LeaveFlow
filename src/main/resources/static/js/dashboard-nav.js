
document.addEventListener("DOMContentLoaded", () => {

    const navLinks = document.querySelectorAll(".nav-link");

    // All dashboard sections
    const allSectionIds = [
        // Employee
        "dashboardHome",
        "leaveYearSection",
        "leaveBalance",
        "leaveManagement",
        "leaveFormSection",
        "leaveHistorySection",

        // Admin
        "adminHome",
        "employeeManagement",
        "employeeListSection",
        "registrationSection",
        "employeeDetailsSection",

        // Manager
        "managerHome",
        "teamRequestsSection",
        "reviewSection"
    ];

    // Display selected content and hide the remaining sections
    function showSections(sectionIds) {

        allSectionIds.forEach(id => {

            const section = document.getElementById(id);

            if (section) {
                section.hidden = !sectionIds.includes(id);
            }

        });

    }

    // Highlight active navigation link
    function setActiveLink(sectionId) {

        navLinks.forEach(link => {

            link.classList.toggle(
                "active",
                link.getAttribute("href") === `#${sectionId}`
            );

        });

    }

    // Employee dashboard navigation
    function handleEmployeeNavigation(targetId) {

        switch (targetId) {

            case "dashboardHome":
                showSections(["dashboardHome"]);
                setActiveLink("dashboardHome");
                return true;

            case "leaveBalance":
                showSections([
                    "leaveYearSection",
                    "leaveBalance"
                ]);
                setActiveLink("leaveBalance");
                return true;

            case "leaveManagement":
                showSections([
                    "leaveManagement",
                    "leaveFormSection"
                ]);
                setActiveLink("leaveManagement");
                return true;

            case "leaveHistorySection":
                showSections(["leaveHistorySection"]);
                setActiveLink("leaveHistorySection");
                return true;

            default:
                return false;
        }

    }

    // Admin dashboard navigation
    function handleAdminNavigation(targetId, link) {

        switch (targetId) {

            case "adminHome":
                showSections(["adminHome"]);
                setActiveLink("adminHome");
                return true;

            case "employeeManagement":
                showSections([
                    "employeeManagement",
                    "employeeListSection"
                ]);
                setActiveLink("employeeManagement");
                return true;

            case "registrationSection":

                showSections(["registrationSection"]);
                setActiveLink("registrationSection");

                return true;

            default:
                return false;
        }

    }

    // Manager dashboard navigation
    function handleManagerNavigation(targetId) {

        switch (targetId) {

            case "managerHome":
                showSections(["managerHome"]);
                setActiveLink("managerHome");
                return true;

            case "teamRequestsSection":
                showSections(["teamRequestsSection"]);
                setActiveLink("teamRequestsSection");
                return true;

            case "reviewSection":
                showSections(["reviewSection"]);
                setActiveLink("reviewSection");
                return true;

            default:
                return false;
        }

    }

    // Navigation click events
    navLinks.forEach(link => {

        link.addEventListener("click", event => {

            const href = link.getAttribute("href");

            if (!href || !href.startsWith("#")) {
                return;
            }

            const targetId = href.substring(1);

            const target = document.getElementById(targetId);

            if (!target) {
                return;
            }

            event.preventDefault();

            // Employee: Apply Leave
            if (link.id === "navApplyLeave") {

                showSections([
                    "leaveManagement",
                    "leaveFormSection"
                ]);

                setActiveLink("leaveManagement");
                return;
            }

            // Admin: Register Employee
            if (link.id === "navRegisterEmployee") {

                showSections(["registrationSection"]);
                setActiveLink("registrationSection");

                return;
            }

            // Try Employee navigation
            if (handleEmployeeNavigation(targetId)) {
                return;
            }

            // Try Admin navigation
            if (handleAdminNavigation(targetId, link)) {
                return;
            }

            // Try Manager navigation
            if (handleManagerNavigation(targetId)) {
                return;
            }

            // Default navigation
            showSections([targetId]);
            setActiveLink(targetId);

        });

    });

    // Set the correct dashboard when the page loads
    if (document.getElementById("dashboardHome")) {

        showSections(["dashboardHome"]);
        setActiveLink("dashboardHome");

    } else if (document.getElementById("adminHome")) {

        showSections(["adminHome"]);
        setActiveLink("adminHome");

    } else if (document.getElementById("managerHome")) {

        showSections(["managerHome"]);
        setActiveLink("managerHome");

    }

});
