package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ApiResponse;
import com.hariom.enterprise.dto.UpdateUserRoleRequest;
import com.hariom.enterprise.dto.UpdateUserStatusRequest;
import com.hariom.enterprise.dto.UserDto;
import com.hariom.enterprise.service.AdminService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @GetMapping("/users/status")
    public ResponseEntity<List<UserDto>> getAllUsersWithStatus() {
        return ResponseEntity.ok(adminService.getAllUsersWithStatus());
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse> updateUserStatus(@PathVariable Long id, @Valid @RequestBody UpdateUserStatusRequest request) {
        adminService.updateUserStatus(id, request.getIsActive());
        return ResponseEntity.ok(new ApiResponse(true, "User status updated successfully."));
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<ApiResponse> updateUserRole(@PathVariable Long id, @Valid @RequestBody UpdateUserRoleRequest request) {
        adminService.updateUserRole(id, request.getRole());
        return ResponseEntity.ok(new ApiResponse(true, "User role updated successfully."));
    }
}
