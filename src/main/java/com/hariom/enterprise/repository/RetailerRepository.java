package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Retailer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface RetailerRepository extends JpaRepository<Retailer, Long>, JpaSpecificationExecutor<Retailer> {
    Optional<Retailer> findByUserId(Long userId);

    List<Retailer> findByUserIdIn(List<Long> userIds);

    Optional<Retailer> findByIdAndIsDeletedFalse(Long id);

    List<Retailer> findAllByIsDeletedFalse();

    long countByIsDeletedFalse();

    long countByIsDeletedFalseAndUserIsActiveTrue();

    long countByIsDeletedFalseAndUserIsActiveFalse();

    long countByIsDeletedFalseAndRegistrationDateBetween(LocalDateTime from, LocalDateTime to);

    @Query("SELECT DISTINCT r.city FROM Retailer r WHERE r.isDeleted = false AND r.city IS NOT NULL AND r.city <> '' ORDER BY r.city")
    List<String> findAllCities();
}
