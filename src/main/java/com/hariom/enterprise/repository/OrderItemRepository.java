package com.hariom.enterprise.repository;

import com.hariom.enterprise.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);

    List<OrderItem> findByOrderIdIn(Collection<Long> orderIds);

    @Query("SELECT oi.category, COALESCE(SUM(oi.totalAmount), 0) FROM OrderItem oi JOIN oi.order o " +
            "WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED' AND oi.category IS NOT NULL GROUP BY oi.category")
    List<Object[]> getCategoryDistribution(Long retailerId);

    @Query("SELECT oi.brand, COALESCE(SUM(oi.totalAmount), 0) FROM OrderItem oi JOIN oi.order o " +
            "WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED' AND oi.brand IS NOT NULL GROUP BY oi.brand")
    List<Object[]> getBrandPurchases(Long retailerId);

    @Query("SELECT oi.productId, oi.productName, oi.brand, oi.category, oi.productImageUrl, SUM(oi.quantity), COALESCE(SUM(oi.totalAmount), 0), MAX(o.orderDate) " +
            "FROM OrderItem oi JOIN oi.order o WHERE o.retailer.id = :retailerId AND o.status <> 'CANCELLED' " +
            "GROUP BY oi.productId, oi.productName, oi.brand, oi.category, oi.productImageUrl " +
            "ORDER BY COALESCE(SUM(oi.totalAmount), 0) DESC")
    List<Object[]> getFrequentlyPurchasedProducts(Long retailerId);
}
