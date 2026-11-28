
package com.ors;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DepartmentController {

    private final JdbcTemplate jdbcTemplate;

    public DepartmentController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/api/departments")
    public List<Map<String, Object>> getDepartments() {
        return jdbcTemplate.queryForList(
            "SELECT id, name, code, department_type, description " +
            "FROM departments ORDER BY name"
        );
    }
}
