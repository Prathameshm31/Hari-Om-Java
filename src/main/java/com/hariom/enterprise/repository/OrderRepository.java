package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("SELECT SUM(o.amount) FROM Order o")
    BigDecimal getTotalSales();
}
