
document.addEventListener("DOMContentLoaded", () => {

    const navLinks = document.querySelectorAll(".nav-link");

    // Admin dashboard sections
    const sectionIds = [
        "adminHome",
        "employeeManagement",
        "employeeListSection",
        "managerReassignment",
        "registrationSection",
        "employeeDetailsSection"
    ];

    // Show selected content and hide other sections
    function showSections(selectedIds) {

        sectionIds.forEach(id => {

            const section = document.getElementById(id);

            if (section) {
                section.hidden = !selectedIds.includes(id);
            }

        });

    }

    // Highlight the selected navigation item
    function setActiveLink(sectionId) {

        navLinks.forEach(link => {

            link.classList.toggle(
                "active",
                link.getAttribute("href") === `#${sectionId}`
            );

        });

    }

    // Handle navigation clicks
    navLinks.forEach(link => {

        link.addEventListener("click", event => {

            const href = link.getAttribute("href");

            if (!href || !href.startsWith("#")) {
                return;
            }

            const targetId = href.substring(1);

            event.preventDefault();

            // Dashboard
            if (targetId === "adminHome") {

                showSections(["adminHome"]);
                setActiveLink("adminHome");

                return;
            }

            // Employees
            if (targetId === "employeeManagement") {

                showSections([
                    "employeeManagement",
                    "employeeListSection"
                ]);

                setActiveLink("employeeManagement");

                return;
            }

            // Manager Reassignment
            if (targetId === "managerReassignment") {

                showSections([
                    "managerReassignment"
                ]);

                setActiveLink("managerReassignment");

                return;
            }

            // Register Employee
            if (link.id === "navRegisterEmployee") {

                showSections(["registrationSection"]);
                setActiveLink("registrationSection");

                return;
            }

        });

    });

    // Display Dashboard when the page opens
    showSections(["adminHome"]);

    setActiveLink("adminHome");

});
