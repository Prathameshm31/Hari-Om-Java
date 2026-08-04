package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.UserDto;
import com.hariom.enterprise.entity.Role;
import com.hariom.enterprise.entity.User;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.UserRepository;
import com.hariom.enterprise.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public List<UserDto> getAllUsers() {
        return userRepository.findAll(Sort.by("id")).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<UserDto> getAllUsersWithStatus() {
        return userRepository.findAll(Sort.by("id")).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Override
    public UserDto updateUserStatus(Long userId, Boolean isActive) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        user.setIsActive(isActive);
        return toDto(userRepository.save(user));
    }

    @Override
    public UserDto updateUserRole(Long userId, String role) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        try {
            user.setRole(Role.valueOf(role.toUpperCase()));
        } catch (IllegalArgumentException e) {
            throw new CustomException("Invalid role. Allowed roles: ADMIN, USER");
        }
        return toDto(userRepository.save(user));
    }

    private UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .name(user.getFullName())
                .email(user.getEmail())
                .companyName(user.getCompanyName())
                .role(user.getRole().name())
                .isActive(Boolean.TRUE.equals(user.getIsActive()))
                .status(user.getStatus() != null ? user.getStatus().name() : "OFFLINE")
                .lastLoginTime(user.getLastLoginTime() != null ? user.getLastLoginTime().toString() : null)
                .lastLogoutTime(user.getLastLogoutTime() != null ? user.getLastLogoutTime().toString() : null)
                .build();
    }
}
