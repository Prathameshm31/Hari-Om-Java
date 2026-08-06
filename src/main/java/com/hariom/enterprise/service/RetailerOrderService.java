package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.CreateOrderRequest;
import com.hariom.enterprise.dto.OrderDetailDto;
import com.hariom.enterprise.dto.OrderDto;
import com.hariom.enterprise.dto.PageResponse;
import com.hariom.enterprise.entity.Order;

public interface RetailerOrderService {
    Order createOrder(Long retailerId, CreateOrderRequest request);

    Order createRetailerOrder(Long retailerId, CreateOrderRequest request);

    PageResponse<OrderDto> getRetailerOrders(Long retailerId, String search, String category, String orderStatus,
                                             String paymentStatus, String fromDate, String toDate,
                                             int page, int size, String sortBy, String sortDir);

    OrderDetailDto getRetailerOrderDetail(Long retailerId, Long orderId);

    Order cancelRetailerOrder(Long retailerId, Long orderId);

    PageResponse<OrderDto> getOrderRequests(String search, String status, int page, int size, String sortBy, String sortDir);

    OrderDetailDto getOrderRequestDetail(Long orderId);

    Order approveOrder(Long orderId, String adminName);

    Order rejectOrder(Long orderId, String adminName, String reason);

    Order updateOrderStatus(Long orderId, String status, String adminName);
}
