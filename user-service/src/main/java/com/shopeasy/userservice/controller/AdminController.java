package com.shopeasy.userservice.controller;

import com.shopeasy.userservice.dto.AdminUserResponse;
import com.shopeasy.userservice.dto.PageResponse;
import com.shopeasy.userservice.service.AdminUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

/** Admin user management. SecurityConfig lets only ROLE_ADMIN reach /api/v1/admin/** (others get 403). */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminController {

    private final AdminUserService adminUserService;

    // GET /api/v1/admin/users?q=veera&status=ACTIVE&page=0&size=20
    @GetMapping
    public PageResponse<AdminUserResponse> search(@RequestParam(required = false) String q,
                                                  @RequestParam(required = false) String status,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return adminUserService.search(q, status, page, size);
    }

    @GetMapping("/{id}")
    public AdminUserResponse get(@PathVariable Long id) {
        return adminUserService.get(id);
    }

    @PatchMapping("/{id}/block")
    public AdminUserResponse block(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return adminUserService.block(Long.valueOf(jwt.getSubject()), id);
    }

    @PatchMapping("/{id}/unblock")
    public AdminUserResponse unblock(@AuthenticationPrincipal Jwt jwt, @PathVariable Long id) {
        return adminUserService.unblock(Long.valueOf(jwt.getSubject()), id);
    }
}
