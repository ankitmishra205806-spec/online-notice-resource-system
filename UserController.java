
package com.ors;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final JdbcTemplate jdbcTemplate;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile(
                    "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}$",
                    Pattern.CASE_INSENSITIVE
            );

    public UserController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // STUDENT REGISTRATION
    @PostMapping("/register")
    public ResponseEntity<?> register(
            @RequestBody Map<String, String> request) {

        String name = request.get("fullName");
        String email = request.get("email");
        String password = request.get("password");
        String collegeIdText = request.get("collegeId");

        if (name == null || name.isBlank()
                || email == null || email.isBlank()
                || password == null || password.isBlank()
                || collegeIdText == null || collegeIdText.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Name, email, password and college are required"));
        }

        name = name.trim();
        email = email.trim().toLowerCase(java.util.Locale.ROOT);

        if (name.length() > 100 || email.length() > 254
                || !EMAIL_PATTERN.matcher(email).matches()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Enter a valid name and email address"));
        }

        // BCrypt supports passwords up to 72 bytes.
        if (password.length() < 8
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().body(
                    Map.of("message",
                            "Password must be at least 8 characters and at most 72 UTF-8 bytes"));
        }

        long collegeId;

        try {
            collegeId = Long.parseLong(collegeIdText);

            if (collegeId <= 0) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException ex) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Select a valid college"));
        }

        try {
            Integer collegeCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM colleges WHERE id = ?",
                    Integer.class,
                    collegeId
            );

            if (collegeCount == null || collegeCount == 0) {
                return ResponseEntity.badRequest().body(
                        Map.of("message",
                                "Selected college does not exist"));
            }

            Integer existingUser = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)",
                    Integer.class,
                    email
            );

            if (existingUser != null && existingUser > 0) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(
                        Map.of("message",
                                "This email is already registered. Please log in."));
            }

            String hashedPassword = passwordEncoder.encode(password);

            jdbcTemplate.update(
                    """
                    INSERT INTO users
                        (full_name, email, password, role,
                         enabled, college_id)
                    VALUES (?, ?, ?, 'STUDENT', TRUE, ?)
                    """,
                    name,
                    email,
                    hashedPassword,
                    collegeId
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(
                    Map.of("message",
                            "Registration successful. You can now log in."));

        } catch (DuplicateKeyException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    Map.of("message", "This email is already registered"));
        } catch (org.springframework.dao.DataAccessException ex) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(
                    Map.of("message",
                            "Database operation failed. Check the users and colleges table structure."));
        }
    }

    // STUDENT LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestBody Map<String, String> request) {

        String email = request.get("email");
        String password = request.get("password");

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "Email and password are required"));
        }

        var users = jdbcTemplate.query(
                """
                SELECT id, full_name, email, password, role, enabled
                FROM users
                WHERE LOWER(email) = LOWER(?)
                LIMIT 1
                """,
                (rs, rowNum) -> {
                    Map<String, Object> user = new HashMap<>();
                    user.put("id", rs.getLong("id"));
                    user.put("full_name", rs.getString("full_name"));
                    user.put("email", rs.getString("email"));
                    user.put("password", rs.getString("password"));
                    user.put("role", rs.getString("role"));
                    user.put("enabled", rs.getBoolean("enabled"));
                    return user;
                },
                email.trim()
        );

        if (users.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message", "Invalid email or password"));
        }

        Map<String, Object> user = users.get(0);
        String storedPassword = (String) user.get("password");

        if (!Boolean.TRUE.equals(user.get("enabled"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(
                    Map.of("message", "Account is disabled"));
        }

        boolean passwordMatches = false;

        if (storedPassword != null) {
            boolean isBCryptHash =
                    storedPassword.startsWith("$2a$")
                    || storedPassword.startsWith("$2b$")
                    || storedPassword.startsWith("$2y$");

            if (isBCryptHash) {
                passwordMatches =
                        passwordEncoder.matches(password, storedPassword);
            } else {
                // Temporary compatibility for legacy plaintext accounts.
                passwordMatches = password.equals(storedPassword);

                if (passwordMatches) {
                    jdbcTemplate.update(
                            "UPDATE users SET password = ? WHERE id = ?",
                            passwordEncoder.encode(password),
                            user.get("id")
                    );
                }
            }
        }

        if (!passwordMatches) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    Map.of("message", "Invalid email or password"));
        }

        return ResponseEntity.ok(Map.of(
                "message", "Login successful",
                "id", user.get("id"),
                "name", user.get("full_name"),
                "email", user.get("email"),
                "role", user.get("role")
        ));
    }
}
