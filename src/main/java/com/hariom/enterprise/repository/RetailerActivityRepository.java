package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.RetailerActivity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RetailerActivityRepository extends JpaRepository<RetailerActivity, Long> {
    List<RetailerActivity> findByRetailerIdOrderByCreatedDateDesc(Long retailerId);

    List<RetailerActivity> findAllByOrderByCreatedDateDesc(Pageable pageable);
}
