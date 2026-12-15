
//  PASSWORD VISIBILITY


const passwordInput = document.getElementById("password");
const togglePassword = document.getElementById("togglePassword");

togglePassword.addEventListener("click", function () {

    if (passwordInput.type === "password") {
        passwordInput.type = "text";
        togglePassword.textContent = "Hide";
    } else {
        passwordInput.type = "password";
        togglePassword.textContent = "Show";
    }

});


// LOGIN FORM


const loginForm = document.getElementById("loginForm");
const loginMessage = document.getElementById("loginMessage");
const loginButton = document.getElementById("loginButton");

loginForm.addEventListener("submit", async function (event) {

    event.preventDefault();

    const email = document.getElementById("email").value.trim();
    const password = passwordInput.value;

    loginMessage.textContent = "";
    loginButton.disabled = true;
    loginButton.textContent = "Signing in...";

    try {

        // Send login details to Spring Boot
        const response = await fetch("/api/auth/login", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                email: email,
                password: password
            })
        });

        const data = await response.json();

        // Check login response
        if (!response.ok) {
            throw new Error(data.message || "Invalid email or password.");
        }

        // Store authentication details
        localStorage.setItem("token", data.token);
        localStorage.setItem("email", data.email);
        localStorage.setItem("role", data.role);

        // Redirect based on user role
        const dashboardRoutes = {
            ADMIN: "/admin.html",
            MANAGER: "/manager.html",
            EMPLOYEE: "/employee.html"
        };

        const dashboard = dashboardRoutes[data.role];

        if (!dashboard) {
            throw new Error("Invalid user role.");
        }

        window.location.href = dashboard;

    } catch (error) {

        loginMessage.textContent =
            error.message || "Unable to connect to the server.";

    } finally {

        loginButton.disabled = false;
        loginButton.textContent = "Sign in";

    }

});
