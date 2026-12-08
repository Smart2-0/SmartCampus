package com.smartcampus.controller;

import com.smartcampus.dto.MessageResponse;
import com.smartcampus.dto.PasswordResetRequest;
import com.smartcampus.dto.RoleUpdateRequest;
import com.smartcampus.dto.UserCreateRequest;
import com.smartcampus.dto.UserProfileResponse;
import com.smartcampus.dto.UserStatusUpdateRequest;
import com.smartcampus.entity.Role;
import com.smartcampus.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API d'administration des comptes. Toutes les routes sont réservées à ADMIN.
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<UserProfileResponse>> getUsers(
            @RequestParam(required = false) Role role
    ) {
        return ResponseEntity.ok(userService.getUsers(role));
    }

    @PostMapping
    public ResponseEntity<UserProfileResponse> createUser(@Valid @RequestBody UserCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @PutMapping("/{id}/role")
    public ResponseEntity<UserProfileResponse> updateRole(
            @PathVariable Long id,
            @Valid @RequestBody RoleUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(userService.updateRole(id, request, authentication.getName()));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<UserProfileResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UserStatusUpdateRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(userService.updateStatus(id, request, authentication.getName()));
    }

    @PutMapping("/{id}/reset-password")
    public ResponseEntity<MessageResponse> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody PasswordResetRequest request
    ) {
        return ResponseEntity.ok(userService.resetPassword(id, request));
    }
}
