
package com.ors;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class CollegeController {

    private final JdbcTemplate jdbcTemplate;

    public CollegeController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/colleges")
    public List<Map<String, Object>> searchColleges(
            @RequestParam(defaultValue = "") String search) {

        String keyword = "%" + search.trim() + "%";

        String sql = """
            SELECT id, name, email_domain, enabled
            FROM colleges
            WHERE enabled = 1
              AND (
                  name LIKE ?
                  OR email_domain LIKE ?
              )
            ORDER BY name
            LIMIT 100
            """;

        return jdbcTemplate.queryForList(sql, keyword, keyword);
    }
}
