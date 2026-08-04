package com.hariom.enterprise.service;

import com.hariom.enterprise.entity.Order;

import java.util.List;

public interface OrderService {
    Order createOrder(Order order);
    List<Order> getAllOrders();
}
