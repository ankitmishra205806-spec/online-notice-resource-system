package com.ors;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/department-posts")
public class DepartmentPostController {

    private final JdbcTemplate jdbc;

    // Files are stored outside the public static resources directory.
    private final Path uploadDir = Paths.get("uploads", "department-posts")
            .toAbsolutePath()
            .normalize();

    public DepartmentPostController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // Students' uploads await review. Faculty uploads publish immediately.
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Map<String, Object> upload(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam String postType,
            @RequestParam(required = false) MultipartFile file,
            Authentication authentication) throws IOException {

        User user = currentUser(authentication);
        requireDepartment(user);

        String role = user.role().toUpperCase(Locale.ROOT);
        if (!role.equals("STUDENT") && !role.equals("FACULTY")) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        String type = postType.toUpperCase(Locale.ROOT);
        if (!Set.of("NOTICE", "RESOURCE").contains(type)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "postType must be NOTICE or RESOURCE");
        }

        String cleanTitle = title == null ? "" : title.trim();
        if (cleanTitle.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Title is required");
        }

        String storedFile = saveFile(file);
        String status = role.equals("FACULTY") ? "PUBLISHED" : "PENDING";

        jdbc.update("""
                INSERT INTO ors_db.department_posts
                    (department_id, uploaded_by, post_type, title, description,
                     file_path, status)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                user.departmentId(),
                user.id(),
                type,
                cleanTitle,
                description,
                storedFile,
                status);

        return Map.of(
                "message", "Upload received",
                "status", status);
    }

    // Users see published posts belonging to their own department.
    @GetMapping
    public List<Map<String, Object>> published(
            Authentication authentication) {

        User user = currentUser(authentication);
        requireDepartment(user);

        return jdbc.queryForList("""
                SELECT id, post_type, title, description, uploaded_by, created_at
                FROM ors_db.department_posts
                WHERE department_id = ?
                  AND status = 'PUBLISHED'
                ORDER BY created_at DESC
                """,
                user.departmentId());
    }

    // Only faculty can view pending submissions in their own department.
    @GetMapping("/pending")
    public List<Map<String, Object>> pending(
            Authentication authentication) {

        User user = currentUser(authentication);
        requireFaculty(user);
        requireDepartment(user);

        return jdbc.queryForList("""
                SELECT id, post_type, title, description, uploaded_by, created_at
                FROM ors_db.department_posts
                WHERE department_id = ?
                  AND status = 'PENDING'
                ORDER BY created_at ASC
                """,
                user.departmentId());
    }

    // Faculty can publish or reject pending posts in their own department.
    @PostMapping("/{postId}/review")
    public Map<String, String> review(
            @PathVariable long postId,
            @RequestParam String decision,
            Authentication authentication) {

        User user = currentUser(authentication);
        requireFaculty(user);
        requireDepartment(user);

        String status = decision.toUpperCase(Locale.ROOT);
        if (!Set.of("PUBLISHED", "REJECTED").contains(status)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "decision must be PUBLISHED or REJECTED");
        }

        int changed = jdbc.update("""
                UPDATE ors_db.department_posts
                SET status = ?,
                    reviewed_by = ?,
                    reviewed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                  AND department_id = ?
                  AND status = 'PENDING'
                """,
                status,
                user.id(),
                postId,
                user.departmentId());

        if (changed == 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Pending post not found in your department");
        }

        return Map.of("message", "Post " + status.toLowerCase(Locale.ROOT));
    }

    // Published files are available to the department.
    // Pending files are available to their uploader and department faculty.
    @GetMapping("/{postId}/file")
    public ResponseEntity<Resource> download(
            @PathVariable long postId,
            Authentication authentication) {

        User user = currentUser(authentication);
        requireDepartment(user);

        Map<String, Object> post;
        try {
            post = jdbc.queryForMap("""
                    SELECT department_id, uploaded_by, file_path, status
                    FROM ors_db.department_posts
                    WHERE id = ?
                    """,
                    postId);
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Post not found");
        }

        long departmentId =
                ((Number) post.get("department_id")).longValue();
        long uploaderId =
                ((Number) post.get("uploaded_by")).longValue();
        String status = post.get("status").toString();

        boolean sameDepartment = departmentId == user.departmentId();
        boolean faculty = user.role().equalsIgnoreCase("FACULTY");
        boolean ownPost = uploaderId == user.id();

        boolean canAccess =
                sameDepartment
                && (status.equals("PUBLISHED")
                    || (status.equals("PENDING") && (faculty || ownPost)));

        if (!canAccess) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Object storedName = post.get("file_path");
        if (storedName == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "No file is attached to this post");
        }

        Path file = uploadDir.resolve(storedName.toString()).normalize();

        if (!file.startsWith(uploadDir) || !Files.exists(file)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "File not found");
        }

        Resource resource = new FileSystemResource(file);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + file.getFileName() + "\"")
                .body(resource);
    }

    private String saveFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            return null;
        }

        if (file.getSize() > 10 * 1024 * 1024) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "Maximum file size is 10 MB");
        }

        String originalName = Objects.requireNonNullElse(
                file.getOriginalFilename(), "upload");

        String safeOriginalName = Paths.get(originalName)
                .getFileName()
                .toString();

        int dot = safeOriginalName.lastIndexOf('.');
        String extension = dot >= 0
                ? safeOriginalName.substring(dot + 1).toLowerCase(Locale.ROOT)
                : "";

        Set<String> allowedExtensions = Set.of(
                "pdf", "doc", "docx", "ppt", "pptx",
                "txt", "png", "jpg", "jpeg");

        if (!allowedExtensions.contains(extension)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Allowed file types: PDF, DOC, DOCX, PPT, PPTX, TXT, PNG, JPG");
        }

        Files.createDirectories(uploadDir);

        String storedName = UUID.randomUUID() + "." + extension;
        file.transferTo(uploadDir.resolve(storedName));

        return storedName;
    }

    private User currentUser(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Please log in");
        }

        try {
            return jdbc.queryForObject("""
                    SELECT id, role, department_id
                    FROM ors_db.users
                    WHERE email = ?
                    """,
                    (resultSet, rowNumber) -> {
                        long departmentValue =
                                resultSet.getLong("department_id");

                        Long departmentId = resultSet.wasNull()
                                ? null
                                : departmentValue;

                        return new User(
                                resultSet.getLong("id"),
                                resultSet.getString("role"),
                                departmentId);
                    },
                    authentication.getName());
        } catch (org.springframework.dao.EmptyResultDataAccessException e) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "User account not found");
        }
    }

    private void requireFaculty(User user) {
        if (!user.role().equalsIgnoreCase("FACULTY")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Faculty access is required");
        }
    }

    private void requireDepartment(User user) {
        if (user.departmentId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Your account has no department assigned");
        }
    }

    private record User(long id, String role, Long departmentId) {
    }
}