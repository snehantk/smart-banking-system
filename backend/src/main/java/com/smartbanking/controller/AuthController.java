package com.smartbanking.controller;

import com.smartbanking.dto.AuthResponse;
import com.smartbanking.dto.LoginRequest;
import com.smartbanking.dto.RegisterRequest;
import com.smartbanking.dto.UserSummaryDto;
import com.smartbanking.entity.User;
import com.smartbanking.service.ActivityLogService;
import com.smartbanking.service.AuthService;
import com.smartbanking.service.CurrentUserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.Collections;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;
    private final ActivityLogService activityLogService;

    public AuthController(AuthService authService,
                          CurrentUserService currentUserService,
                          ActivityLogService activityLogService) {
        this.authService = authService;
        this.currentUserService = currentUserService;
        this.activityLogService = activityLogService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req, false));
    }

    @PostMapping("/admin/login")
    public ResponseEntity<AuthResponse> adminLogin(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req, true));
    }

    @GetMapping("/me")
    public ResponseEntity<UserSummaryDto> me() {
        User user = currentUserService.getCurrentUser();
        return ResponseEntity.ok(authService.toUserDto(user));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        try {
            Long userId = currentUserService.getCurrentUserId();
            activityLogService.logAsync(userId, "Logged out of SmartBank");
        } catch (Exception ignored) {
        }
        return ResponseEntity.ok(Collections.singletonMap("message", "Logged out successfully."));
    }
}
