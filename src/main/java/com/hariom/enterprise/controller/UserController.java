package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.ApiResponse;
import com.hariom.enterprise.dto.UserIdRequest;
import com.hariom.enterprise.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private AuthService authService;

    @PostMapping("/heartbeat")
    public ResponseEntity<ApiResponse> heartbeat(@Valid @RequestBody UserIdRequest userIdRequest) {
        return ResponseEntity.ok(authService.heartbeat(userIdRequest.getUserId()));
    }
}
