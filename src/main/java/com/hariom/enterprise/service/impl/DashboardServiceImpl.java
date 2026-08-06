package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.DashboardStatsDto;
import com.hariom.enterprise.dto.OrderDto;
import com.hariom.enterprise.dto.RecentRewardTransactionDto;
import com.hariom.enterprise.dto.TimelineDto;
import com.hariom.enterprise.entity.OrderStatus;
import com.hariom.enterprise.entity.RewardTransaction;
import com.hariom.enterprise.entity.RetailerActivity;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.DashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private RewardPointsRepository rewardPointsRepository;

    @Autowired
    private RewardTransactionRepository rewardTransactionRepository;

    @Autowired
    private RetailerActivityRepository activityRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Override
    @Transactional(readOnly = true)
    public DashboardStatsDto getStats() {
        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime startOfTomorrow = LocalDate.now().plusDays(1).atStartOfDay();
        long active = retailerRepository.countByIsDeletedFalseAndUserIsActiveTrue();
        long inactive = retailerRepository.countByIsDeletedFalseAndUserIsActiveFalse();

        return DashboardStatsDto.builder()
                .totalRetailers(retailerRepository.countByIsDeletedFalse())
                .activeRetailers(active)
                .inactiveRetailers(inactive)
                .retailersAddedThisMonth(retailerRepository.countByIsDeletedFalseAndRegistrationDateBetween(startOfMonth, LocalDateTime.now()))
                .totalRewardPoints(rewardPointsRepository.getTotalDistributedPoints())
                .pendingOrders(orderRepository.countPendingOrders())
                .approvedToday(orderRepository.countApprovedBetween(startOfDay, startOfTomorrow))
                .rejectedToday(orderRepository.countRejectedBetween(startOfDay, startOfTomorrow))
                .processingOrders(orderRepository.countProcessingOrders())
                .deliveredOrders(orderRepository.countDeliveredOrders())
                .totalOrders(orderRepository.countAllOrders())
                .totalPurchase(orderRepository.getTotalPurchase())
                .totalProducts(productRepository.count())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderDto> getRecentOrderRequests(int limit) {
        int max = limit <= 0 ? 10 : Math.min(limit, 50);
        return orderRepository.findTopByStatusOrderByOrderDateDesc(OrderStatus.PENDING.name(), PageRequest.of(0, max))
                .stream()
                .map(o -> OrderDto.builder()
                        .id(o.getId())
                        .orderNumber(o.getOrderNumber())
                        .orderDate(o.getOrderDate() != null ? o.getOrderDate().toString() : null)
                        .finalAmount(o.getFinalAmount())
                        .status(o.getStatus())
                        .retailerId(o.getRetailer() != null ? o.getRetailer().getId() : null)
                        .retailerName(o.getRetailer() != null ? o.getRetailer().getUser().getFullName() : o.getCustomerName())
                        .shopName(o.getRetailer() != null ? o.getRetailer().getShopName() : null)
                        .mobileNumber(o.getRetailer() != null ? o.getRetailer().getUser().getMobileNumber() : null)
                        .itemCount(o.getItems() != null ? o.getItems().size() : 0)
                        .totalQuantity(o.getTotalQuantity())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecentRewardTransactionDto> getRecentRewardTransactions(int limit) {
        int max = limit <= 0 ? 8 : Math.min(limit, 100);
        return rewardTransactionRepository.findAllByOrderByCreatedDateDesc(PageRequest.of(0, max))
                .stream()
                .map(t -> {
                    String retailerName = t.getRetailer() != null
                            ? t.getRetailer().getUser().getFullName() : "Unknown";
                    return RecentRewardTransactionDto.builder()
                            .id(t.getId())
                            .retailerId(t.getRetailer() != null ? t.getRetailer().getId() : null)
                            .retailerName(retailerName)
                            .type(t.getType().name())
                            .pointsEarned(t.getPointsEarned())
                            .pointsRedeemed(t.getPointsRedeemed())
                            .balance(t.getBalanceAfter())
                            .reason(t.getRemarks())
                            .createdBy(t.getCreatedBy())
                            .date(t.getCreatedDate() != null ? t.getCreatedDate().toString() : null)
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimelineDto> getRecentActivities(int limit) {
        int max = limit <= 0 ? 8 : Math.min(limit, 100);
        return activityRepository.findAllByOrderByCreatedDateDesc(PageRequest.of(0, max))
                .stream()
                .map(a -> {
                    String retailerName = a.getRetailer() != null
                            ? a.getRetailer().getUser().getFullName() : null;
                    String message = a.getMessage();
                    if (retailerName != null && !message.toLowerCase().contains(retailerName.toLowerCase())) {
                        message = retailerName + " — " + message;
                    }
                    return TimelineDto.builder()
                            .id(a.getId())
                            .type(a.getActivityType().name())
                            .message(message)
                            .date(a.getCreatedDate() != null ? a.getCreatedDate().toString() : null)
                            .build();
                })
                .collect(Collectors.toList());
    }
}
