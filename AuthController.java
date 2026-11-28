
package com.ors;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final JdbcTemplate jdbcTemplate;

    public AuthController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {

        String email = request.get("email");
        String password = request.get("password");

        if (email == null || email.isBlank()
                || password == null || password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email and password are required"));
        }

        var users = jdbcTemplate.queryForList(
            """
            SELECT id, full_name, email, password, role,
                   department_id, enabled
            FROM users
            WHERE email = ?
            """,
            email.trim()
        );

        if (users.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        Map<String, Object> user = users.get(0);

        if (user.get("enabled") == null
                || ((Number) user.get("enabled")).intValue() != 1) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", "This account is disabled"));
        }

        String storedPassword = String.valueOf(user.get("password"));

        // Supports existing plaintext passwords only.
        // Replace with BCrypt verification before production.
        if (!storedPassword.equals(password)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }

        return ResponseEntity.ok(Map.of(
            "message", "Login successful",
            "id", user.get("id"),
            "fullName", user.get("full_name"),
            "email", user.get("email"),
            "role", user.get("role") == null ? "STUDENT" : user.get("role")
        ));
    }
}
