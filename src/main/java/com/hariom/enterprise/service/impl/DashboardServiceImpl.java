package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.ActivityDto;
import com.hariom.enterprise.dto.DashboardSummaryDto;
import com.hariom.enterprise.repository.ActivityRepository;
import com.hariom.enterprise.repository.CustomerRepository;
import com.hariom.enterprise.repository.OrderRepository;
import com.hariom.enterprise.repository.ProductRepository;
import com.hariom.enterprise.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private ActivityRepository activityRepository;

    @Override
    public DashboardSummaryDto getSummary() {
        long totalProducts = productRepository.count();
        long totalOrders = orderRepository.count();
        long totalCustomers = customerRepository.count();
        BigDecimal totalSales = orderRepository.getTotalSales();
        if (totalSales == null) {
            totalSales = BigDecimal.ZERO;
        }

        return DashboardSummaryDto.builder()
                .totalProducts(totalProducts)
                .totalOrders(totalOrders)
                .totalCustomers(totalCustomers)
                .totalSales(totalSales)
                .build();
    }

    @Override
    public List<ActivityDto> getRecentActivities() {
        return activityRepository.findTop10ByOrderByCreatedDateDesc().stream()
                .map(activity -> ActivityDto.builder()
                        .message(activity.getActivityMessage())
                        .date(activity.getCreatedDate().toLocalDate())
                        .build())
                .collect(Collectors.toList());
    }
}
