package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.CreateOrderRequest;
import com.hariom.enterprise.dto.OrderDetailDto;
import com.hariom.enterprise.dto.OrderDto;
import com.hariom.enterprise.dto.PageResponse;
import com.hariom.enterprise.entity.Retailer;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.RetailerOrderService;
import com.hariom.enterprise.service.RetailerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@PreAuthorize("hasRole('USER')")
public class OrderController {

    @Autowired
    private RetailerOrderService orderService;

    @Autowired
    private RetailerService retailerService;

    private Retailer currentRetailer(UserDetailsImpl user) {
        Long retailerId = retailerService.findRetailerIdByUserId(user.getId());
        if (retailerId == null) {
            throw new ResourceNotFoundException("Retailer account not found for the logged-in user.");
        }
        return retailerService.getRetailer(retailerId);
    }

    @PostMapping
    public ResponseEntity<OrderDetailDto> createOrder(@Valid @RequestBody CreateOrderRequest request,
                                                      @AuthenticationPrincipal UserDetailsImpl user) {
        Long retailerId = currentRetailer(user).getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(orderService.getOrderRequestDetail(orderService.createRetailerOrder(retailerId, request).getId()));
    }

    @GetMapping
    public ResponseEntity<PageResponse<OrderDto>> getMyOrders(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String orderStatus,
            @RequestParam(required = false) String paymentStatus,
            @RequestParam(required = false) String fromDate,
            @RequestParam(required = false) String toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "orderDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir,
            @AuthenticationPrincipal UserDetailsImpl user) {
        Long retailerId = currentRetailer(user).getId();
        return ResponseEntity.ok(orderService.getRetailerOrders(retailerId, search, category, orderStatus,
                paymentStatus, fromDate, toDate, page, size, sortBy, sortDir));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderDetailDto> getMyOrder(@PathVariable Long orderId,
                                                     @AuthenticationPrincipal UserDetailsImpl user) {
        Long retailerId = currentRetailer(user).getId();
        return ResponseEntity.ok(orderService.getRetailerOrderDetail(retailerId, orderId));
    }

    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<OrderDetailDto> cancelOrder(@PathVariable Long orderId,
                                                      @AuthenticationPrincipal UserDetailsImpl user) {
        Long retailerId = currentRetailer(user).getId();
        return ResponseEntity.ok(orderService.getOrderRequestDetail(orderService.cancelRetailerOrder(retailerId, orderId).getId()));
    }
}
