package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RegistrationOtpRequest;
import com.hariom.enterprise.entity.RegistrationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RegistrationOtpRequestRepository extends JpaRepository<RegistrationOtpRequest, Long> {
    Optional<RegistrationOtpRequest> findByEmailAndStatus(String email, RegistrationStatus status);
    Optional<RegistrationOtpRequest> findByEmail(String email);
    boolean existsByEmailAndStatus(String email, RegistrationStatus status);
    boolean existsByEmail(String email);
}
