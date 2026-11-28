
/* =========================================================
   ORS - Online Notice and Resource System
   Frontend application and backend login integration
   ========================================================= */

/* -------------------- SAMPLE NOTICES -------------------- */

const notices = [
    {
        title: "Semester Examination Announcement",
        category: "Examinations",
        department: "Examination Section",
        date: "2026-10-14",
        description:
            "Check the examination timetable and follow the official examination guidelines."
    },
    {
        title: "Campus Technical Workshop",
        category: "Workshops",
        department: "Technical Club",
        date: "2026-10-13",
        description:
            "A practical workshop for students interested in technology and emerging skills."
    },
    {
        title: "Placement Registration Update",
        category: "Placements",
        department: "Placement & Career Development Cell",
        date: "2026-10-12",
        description:
            "Eligible students should review placement announcements and registration instructions."
    },
    {
        title: "Inter-Department Sports Activities",
        category: "Sports",
        department: "Sports Department",
        date: "2026-10-11",
        description:
            "View upcoming sports activities, tournaments and team announcements."
    },
    {
        title: "College Fest Announcement",
        category: "Fests & Events",
        department: "Cultural and Fest Committee",
        date: "2026-10-10",
        description:
            "Find event schedules, participation details and registration information."
    },
    {
        title: "Academic Resource Update",
        category: "Academics",
        department: "Academic Section",
        date: "2026-10-09",
        description:
            "Check department resources such as syllabi, timetables and learning materials."
    }
];

/* -------------------- DEPARTMENTS -------------------- */

const departments = [
    ["💻", "Computer Science & Engineering", "CSE"],
    ["🖥️", "Information Science & Engineering", "ISE"],
    ["📡", "Electronics & Communication", "ECE"],
    ["⚡", "Electrical & Electronics", "EEE"],
    ["⚙️", "Mechanical Engineering", "ME"],
    ["🏗️", "Civil Engineering", "CIVIL"],
    ["📝", "Examination Section", "EXAM"],
    ["🎉", "Cultural & Fest Committee", "FEST"],
    ["🏆", "Sports Department", "SPORTS"],
    ["💼", "Placement & Career Development Cell", "CDC"],
    ["📚", "Library & Learning Resources", "LIB"],
    ["🤝", "Student Welfare Cell", "WELFARE"]
];

let selectedCategory = "All";

/* -------------------- HTML SAFETY -------------------- */

function escapeHTML(value) {
    const replacements = {
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    };

    return String(value ?? "").replace(/[&<>"']/g, function (character) {
        return replacements[character];
    });
}

/* -------------------- NOTICE RENDERING -------------------- */

function renderNotices() {
    const searchElement = document.getElementById("noticeSearch");
    const noticeList = document.getElementById("noticeList");
    const emptyMessage = document.getElementById("emptyNotices");

    if (!noticeList || !searchElement || !emptyMessage) {
        return;
    }

    const search = searchElement.value.trim().toLowerCase();

    const filteredNotices = notices.filter(function (notice) {
        const categoryMatches =
            selectedCategory === "All" ||
            notice.category === selectedCategory;

        const searchableText = [
            notice.title,
            notice.category,
            notice.department,
            notice.description
        ].join(" ").toLowerCase();

        return categoryMatches && searchableText.includes(search);
    });

    noticeList.innerHTML = filteredNotices.map(function (notice) {
        return `
            <div class="col-md-6 col-xl-4">
                <article class="notice-card">
                    <span class="category-badge">
                        ${escapeHTML(notice.category)}
                    </span>

                    <h5>${escapeHTML(notice.title)}</h5>

                    <p>${escapeHTML(notice.description)}</p>

                    <div class="notice-meta">
                        ${escapeHTML(notice.department)}
                        ·
                        ${escapeHTML(notice.date)}
                    </div>
                </article>
            </div>
        `;
    }).join("");

    emptyMessage.classList.toggle(
        "d-none",
        filteredNotices.length > 0
    );
}

/* -------------------- DEPARTMENT RENDERING -------------------- */

function renderDepartments() {
    const departmentList = document.getElementById("departmentList");

    if (!departmentList) {
        return;
    }

    departmentList.innerHTML = departments.map(function (department) {
        const icon = department[0];
        const name = department[1];
        const code = department[2];

        return `
            <div class="col-6 col-md-4 col-xl-3">
                <a
                    class="department-card"
                    href="/departments.html?code=${encodeURIComponent(code)}"
                >
                    <div class="department-icon">${icon}</div>
                    <h5>${escapeHTML(name)}</h5>
                    <p>${escapeHTML(code)} · View section</p>
                </a>
            </div>
        `;
    }).join("");
}

/* -------------------- LOGIN API INTEGRATION -------------------- */

function initializeLogin() {
    const loginForm = document.getElementById("loginForm");

    if (!loginForm) {
        return;
    }

    const emailInput = document.getElementById("email");
    const passwordInput = document.getElementById("password");

    // Supports either message element ID in login.html.
    const messageElement =
        document.getElementById("loginMessage") ||
        document.getElementById("message");

    const submitButton = loginForm.querySelector(
        'button[type="submit"], input[type="submit"]'
    );

    if (!emailInput || !passwordInput || !messageElement) {
        console.error(
            "ORS login: Check the IDs loginForm, email, password and loginMessage in login.html."
        );
        return;
    }

    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const email = emailInput.value.trim();
        const password = passwordInput.value;

        if (!email || !password) {
            messageElement.textContent =
                "Please enter your email and password.";
            return;
        }

        messageElement.textContent = "Signing in...";

        if (submitButton) {
            submitButton.disabled = true;
        }

        try {
            const response = await fetch("/api/users/login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json",
                    "Accept": "application/json"
                },
                body: JSON.stringify({
                    email: email,
                    password: password
                })
            });

            let result;

            try {
                result = await response.json();
            } catch {
                result = {};
            }

            if (!response.ok) {
                if (response.status === 401) {
                    messageElement.textContent =
                        "Invalid email or password.";
                } else if (response.status === 403) {
                    messageElement.textContent =
                        result.message || "Your account is disabled.";
                } else {
                    messageElement.textContent =
                        result.message ||
                        `Login failed. Server returned ${response.status}.`;
                }

                return;
            }

            // Stores basic user details for this browser tab.
            // This is not a substitute for server-side authentication.
            sessionStorage.setItem("orsUser", JSON.stringify(result));

            messageElement.textContent =
                "Login successful! Redirecting...";

            window.location.assign("/dashboard.html");

        } catch (error) {
            console.error("ORS login request failed:", error);

            messageElement.textContent =
                "Cannot connect to the ORS server. Check that Spring Boot is running.";
        } finally {
            if (submitButton) {
                submitButton.disabled = false;
            }
        }
    });
}

/* -------------------- CATEGORY FILTERS -------------------- */

function initializeNoticeFilters() {
    const searchElement = document.getElementById("noticeSearch");

    if (searchElement) {
        searchElement.addEventListener("input", renderNotices);
    }

    document.querySelectorAll(".filter-btn").forEach(function (button) {
        button.addEventListener("click", function () {
            document.querySelectorAll(".filter-btn").forEach(function (item) {
                item.classList.remove("active");
            });

            button.classList.add("active");

            selectedCategory = button.dataset.category || "All";

            renderNotices();
        });
    });
}

/* -------------------- DASHBOARD USER DETAILS -------------------- */

function initializeDashboard() {
    const userText = document.getElementById("loggedInUser");
    const storedUser = sessionStorage.getItem("orsUser");

    if (!userText || !storedUser) {
        return;
    }

    try {
        const user = JSON.parse(storedUser);

        userText.textContent =
            `Welcome, ${user.name || user.email || "ORS User"}`;

    } catch (error) {
        console.error("Unable to read saved ORS user details:", error);
        sessionStorage.removeItem("orsUser");
    }
}

/* -------------------- LOGOUT -------------------- */

function initializeLogout() {
    document.querySelectorAll("[data-ors-logout]").forEach(function (button) {
        button.addEventListener("click", function () {
            sessionStorage.removeItem("orsUser");
            window.location.assign("/login.html");
        });
    });
}

/* -------------------- APPLICATION STARTUP -------------------- */

function initializeORS() {
    initializeNoticeFilters();
    renderNotices();
    renderDepartments();
    initializeLogin();
    initializeDashboard();
    initializeLogout();

    console.log("ORS frontend initialized successfully.");
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", initializeORS);
} else {
    initializeORS();
}
