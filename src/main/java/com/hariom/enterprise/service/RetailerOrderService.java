package com.hariom.enterprise.service;

import com.hariom.enterprise.dto.CreateOrderRequest;
import com.hariom.enterprise.entity.Order;

public interface RetailerOrderService {
    Order createOrder(Long retailerId, CreateOrderRequest request);
}
