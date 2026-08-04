package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.UserDto;

import java.util.List;

public interface AdminService {
    List<UserDto> getAllUsers();
    List<UserDto> getAllUsersWithStatus();
    UserDto updateUserStatus(Long userId, Boolean isActive);
    UserDto updateUserRole(Long userId, String role);
}
