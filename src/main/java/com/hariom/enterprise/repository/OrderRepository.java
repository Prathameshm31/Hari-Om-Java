package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.Order;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {
    List<Order> findTopByStatusOrderByOrderDateDesc(String status, Pageable pageable);
    @Query("SELECT SUM(o.amount) FROM Order o")
    BigDecimal getTotalSales();

    @Query("SELECT o.retailer.id, COUNT(o.id), COALESCE(SUM(o.finalAmount), 0), MAX(o.orderDate) " +
            "FROM Order o WHERE o.status <> 'CANCELLED' AND o.retailer IS NOT NULL GROUP BY o.retailer.id")
    List<Object[]> getRetailerOrderStats();

    @Query("SELECT COALESCE(SUM(o.finalAmount), 0) FROM Order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED'")
    BigDecimal getTotalPurchaseForRetailer(Long retailerId);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED'")
    long countOrdersForRetailer(Long retailerId);

    @Query("SELECT MAX(o.orderDate) FROM Order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED'")
    java.time.LocalDateTime getLastOrderDateForRetailer(Long retailerId);

    @Query("SELECT COALESCE(SUM(o.rewardPointsEarned), 0) FROM Order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED'")
    Integer getTotalRewardPointsForRetailer(Long retailerId);

    @Query("SELECT YEAR(o.orderDate), MONTH(o.orderDate), COUNT(o.id), COALESCE(SUM(o.finalAmount), 0), COALESCE(SUM(o.rewardPointsEarned), 0) " +
            "FROM Order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED' " +
            "GROUP BY YEAR(o.orderDate), MONTH(o.orderDate) ORDER BY YEAR(o.orderDate), MONTH(o.orderDate)")
    List<Object[]> getMonthlyOrderStats(Long retailerId);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.status = 'PENDING' AND o.retailer IS NOT NULL AND o.retailer.isDeleted = false")
    long countPendingOrders();

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.status = 'APPROVED' AND o.approvedDate IS NOT NULL " +
            "AND o.approvedDate >= :start AND o.approvedDate < :end")
    long countApprovedBetween(java.time.LocalDateTime start, java.time.LocalDateTime end);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.status = 'REJECTED' AND o.rejectedDate IS NOT NULL " +
            "AND o.rejectedDate >= :start AND o.rejectedDate < :end")
    long countRejectedBetween(java.time.LocalDateTime start, java.time.LocalDateTime end);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.status = 'PROCESSING' AND o.retailer IS NOT NULL AND o.retailer.isDeleted = false")
    long countProcessingOrders();

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.status = 'DELIVERED' AND o.retailer IS NOT NULL AND o.retailer.isDeleted = false")
    long countDeliveredOrders();

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.retailer.id = :retailerId AND o.status = :status")
    long countOrdersByStatusForRetailer(Long retailerId, String status);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.retailer.id = :retailerId")
    long countAllOrdersForRetailer(Long retailerId);

    @Query("SELECT COUNT(o.id) FROM Order o WHERE o.retailer IS NOT NULL AND o.retailer.isDeleted = false")
    long countAllOrders();

    @Query("SELECT COALESCE(SUM(o.finalAmount), 0) FROM Order o WHERE o.status <> 'CANCELLED' AND o.retailer IS NOT NULL AND o.retailer.isDeleted = false")
    BigDecimal getTotalPurchase();
}
