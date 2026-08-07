package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Role;
import com.hariom.enterprise.entity.User;
import com.hariom.enterprise.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByMobileNumber(String mobileNumber);
    boolean existsByEmail(String email);
    boolean existsByMobileNumber(String mobileNumber);
    List<User> findByStatusAndLastLoginTimeBefore(UserStatus status, LocalDateTime time);
    List<User> findByRole(Role role);
}
