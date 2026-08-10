package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.ActivityType;
import com.hariom.enterprise.entity.Retailer;

import java.math.BigDecimal;
import java.util.List;

public interface RetailerService {
    PageResponse<RetailerSummaryDto> getAllRetailers(String search, String tier, String city,
                                                     String activeStatus, String onlineStatus,
                                                     int page, int size, String sortBy, String sortDir);

    Retailer getRetailer(Long retailerId);

    Long findRetailerIdByUserId(Long userId);

    RetailerDetailDto getRetailerDetail(Long retailerId);

    RetailerDetailDto updateRetailer(Long retailerId, UpdateRetailerRequest request);

    RetailerDetailDto updateMyRetailer(Long retailerId, UpdateRetailerRequest request);

    RetailerDetailDto createRetailer(CreateRetailerRequest request);

    void deleteRetailer(Long retailerId);

    void updateRetailerStatus(Long retailerId, Boolean isActive);

    void resetPassword(Long retailerId, String newPassword);

    BigDecimal getTotalPurchase(Long retailerId);

    void recordActivity(Long retailerId, ActivityType type, String message);

    List<String> getCities();

    List<TopRetailerDto> getTopRetailers(String sortBy, String search, int limit);

    PageResponse<OrderDto> getRetailerOrders(Long retailerId, String search, String category, String orderStatus,
                                             String paymentStatus, String fromDate, String toDate,
                                             int page, int size, String sortBy, String sortDir);

    OrderDetailDto getOrderDetail(Long orderId);

    AnalyticsDto getAnalytics(Long retailerId);

    List<TimelineDto> getTimeline(Long retailerId);

    List<RetailerLoginDto> getLoginHistory(Long retailerId);

    byte[] exportRetailersExcel();

    byte[] exportRetailersPdf();

    byte[] exportOrdersExcel(Long retailerId, String search, String category, String orderStatus,
                             String paymentStatus, String fromDate, String toDate);

    byte[] exportOrdersPdf(Long retailerId, String search, String category, String orderStatus,
                           String paymentStatus, String fromDate, String toDate);
}
