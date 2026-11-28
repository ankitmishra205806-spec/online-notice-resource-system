
"use strict";

// ============================================
// ORS STUDENT REGISTRATION
// ============================================

const registerForm = document.getElementById("registerForm");
const collegeSearch = document.getElementById("collegeSearch");
const collegeSelect = document.getElementById("collegeId");
const message = document.getElementById("registerMessage");
const button = document.getElementById("registerButton");

let searchController = null;
let searchTimer = null;
let collegesLoaded = false;

// Show status messages
function showMessage(text, type = "secondary") {
    message.className = `mt-3 mb-0 text-center text-${type}`;
    message.textContent = text;
}

// ============================================
// LOAD AND SEARCH COLLEGES
// ============================================

async function loadColleges(search = "") {
    // Cancel the previous search if it is still running.
    if (searchController) {
        searchController.abort();
    }

    const controller = new AbortController();
    searchController = controller;

    collegesLoaded = false;
    collegeSelect.disabled = true;

    collegeSelect.replaceChildren(
        new Option("Loading colleges...", "")
    );

    try {
        const apiUrl =
            "/api/users/colleges?search=" +
            encodeURIComponent(search);

        const response = await fetch(apiUrl, {
            method: "GET",
            headers: {
                "Accept": "application/json"
            },
            signal: controller.signal
        });

        if (!response.ok) {
            throw new Error(
                `College API returned HTTP ${response.status}`
            );
        }

        const colleges = await response.json();

        if (!Array.isArray(colleges)) {
            throw new Error("Invalid college API response.");
        }

        // Ignore a result if a newer search has started.
        if (searchController !== controller) {
            return;
        }

        collegeSelect.replaceChildren(
            new Option(
                colleges.length > 0
                    ? "Select your college"
                    : "No matching colleges found",
                ""
            )
        );

        colleges.forEach(college => {
            if (college.id == null || !college.name) {
                return;
            }

            const location = [
                college.city,
                college.state
            ].filter(Boolean).join(", ");

            const label = location
                ? `${college.name} — ${location}`
                : college.name;

            collegeSelect.add(
                new Option(label, String(college.id))
            );
        });

        collegesLoaded = true;

        if (colleges.length === 0) {
            showMessage(
                search
                    ? "No matching colleges found. Try another search."
                    : "No college records found. Import college data into MySQL.",
                "warning"
            );
        } else {
            showMessage(
                `${colleges.length} college result(s) found.`,
                "secondary"
            );
        }

    } catch (error) {
        if (error.name === "AbortError") {
            return;
        }

        console.error("College loading error:", error);

        if (searchController !== controller) {
            return;
        }

        collegesLoaded = false;

        collegeSelect.replaceChildren(
            new Option("Unable to load colleges", "")
        );

        showMessage(
            "Could not load colleges. Check the backend API and database.",
            "danger"
        );

    } finally {
        if (searchController === controller) {
            collegeSelect.disabled = false;
        }
    }
}

// Search after the user pauses typing.
collegeSearch.addEventListener("input", function () {
    clearTimeout(searchTimer);

    searchTimer = setTimeout(function () {
        loadColleges(collegeSearch.value.trim());
    }, 300);
});

// ============================================
// REGISTER STUDENT
// ============================================

registerForm.addEventListener("submit", async function (event) {
    event.preventDefault();

    if (!registerForm.reportValidity()) {
        return;
    }

    if (collegeSelect.disabled || !collegesLoaded) {
        showMessage(
            "College list is not available. Please try again.",
            "danger"
        );
        return;
    }

    if (!collegeSelect.value) {
        showMessage("Please select your college.", "danger");
        return;
    }

    const user = {
        fullName: document.getElementById("fullName").value.trim(),
        email: document.getElementById("email").value.trim(),
        collegeId: collegeSelect.value,
        password: document.getElementById("password").value
    };

    if (!user.fullName || !user.email || !user.password) {
        showMessage("Please complete all required fields.", "danger");
        return;
    }

    button.disabled = true;
    button.textContent = "Creating account...";

    showMessage("Creating your account...", "secondary");

    try {
        const response = await fetch("/api/users/register", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "Accept": "application/json"
            },
            body: JSON.stringify(user)
        });

        let result = {};

        try {
            result = await response.json();
        } catch {
            // Handle an empty or non-JSON response.
        }

        if (!response.ok) {
            showMessage(
                result.message ||
                `Registration failed (HTTP ${response.status}).`,
                "danger"
            );
            return;
        }

        showMessage(
            "Registration successful! Redirecting to login...",
            "success"
        );

        registerForm.reset();

        setTimeout(function () {
            window.location.href = "/login.html";
        }, 1200);

    } catch (error) {
        console.error("Registration error:", error);

        showMessage(
            "Cannot connect to ORS. Check that the backend is running.",
            "danger"
        );

    } finally {
        button.disabled = false;
        button.textContent = "Create Account";
    }
});

// Load initial college results when the page opens.
loadColleges();
