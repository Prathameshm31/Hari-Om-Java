package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.Retailer;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.RetailerService;
import com.hariom.enterprise.service.RewardService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/me")
@PreAuthorize("hasAnyRole('USER', 'ADMIN')")
public class RetailerSelfServiceController {

    @Autowired
    private RetailerService retailerService;

    @Autowired
    private RewardService rewardService;

    private Retailer currentRetailer(UserDetailsImpl user) {
        Long retailerId = retailerService.findRetailerIdByUserId(user.getId());
        if (retailerId == null) {
            throw new ResourceNotFoundException("Retailer account not found for the logged-in user.");
        }
        return retailerService.getRetailer(retailerId);
    }

    @GetMapping("/retailer")
    public ResponseEntity<RetailerDetailDto> getMyRetailer(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(retailerService.getRetailerDetail(currentRetailer(user).getId()));
    }

    @PutMapping("/retailer")
    public ResponseEntity<RetailerDetailDto> updateMyRetailer(@Valid @RequestBody UpdateRetailerRequest request,
                                                              @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(retailerService.updateMyRetailer(currentRetailer(user).getId(), request));
    }

    @GetMapping("/orders")
    public ResponseEntity<PageResponse<OrderDto>> getMyOrders(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "orderDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        Long retailerId = currentRetailer(user).getId();
        return ResponseEntity.ok(retailerService.getRetailerOrders(retailerId, search, category, orderStatus,
                paymentStatus, fromDate, toDate, page, size, sortBy, sortDir));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderDetailDto> getMyOrder(@PathVariable Long orderId,
                                                     @AuthenticationPrincipal UserDetailsImpl user) {
        Long retailerId = currentRetailer(user).getId();
        OrderDetailDto dto = retailerService.getOrderDetail(orderId);
        if (dto == null || !retailerId.equals(dto.getRetailerId())) {
            throw new ResourceNotFoundException("Order not found.");
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/reward-history")
    public ResponseEntity<List<RewardTransactionDto>> getMyRewardHistory(
            @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(rewardService.getRewardHistory(currentRetailer(user).getId()));
    }

    @GetMapping("/activities")
    public ResponseEntity<List<TimelineDto>> getMyActivities(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(retailerService.getTimeline(currentRetailer(user).getId()));
    }

    @GetMapping("/tier-history")
    public ResponseEntity<List<TierHistoryDto>> getMyTierHistory(@AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(rewardService.getTierHistory(currentRetailer(user).getId()));
    }
}
