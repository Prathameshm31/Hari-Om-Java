package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.Order;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.AuditLogService;
import com.hariom.enterprise.service.RetailerOrderService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/orders")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    @Autowired
    private RetailerOrderService orderService;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<PageResponse<OrderDto>> getOrderRequests(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "orderDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(orderService.getOrderRequests(search, status, page, size, sortBy, sortDir));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderDetailDto> getOrderRequestDetail(@PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrderRequestDetail(orderId));
    }

    @PutMapping("/{orderId}/approve")
    public ResponseEntity<ApiResponse> approveOrder(@PathVariable Long orderId,
                                                    @AuthenticationPrincipal UserDetailsImpl admin,
                                                    HttpServletRequest httpRequest) {
        Order order = orderService.approveOrder(orderId, admin.getFullName());
        auditLogService.log(admin.getId(), admin.getFullName(), "APPROVE_ORDER", orderId,
                order.getOrderNumber(), "Admin approved order " + order.getOrderNumber() + ".", clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Order approved successfully."));
    }

    @PutMapping("/{orderId}/reject")
    public ResponseEntity<ApiResponse> rejectOrder(@PathVariable Long orderId,
                                                   @Valid @RequestBody RejectOrderRequest request,
                                                   @AuthenticationPrincipal UserDetailsImpl admin,
                                                   HttpServletRequest httpRequest) {
        Order order = orderService.rejectOrder(orderId, admin.getFullName(), request.getReason());
        auditLogService.log(admin.getId(), admin.getFullName(), "REJECT_ORDER", orderId,
                order.getOrderNumber(), "Admin rejected order " + order.getOrderNumber()
                        + ". Reason: " + request.getReason(), clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Order rejected."));
    }

    @PutMapping("/{orderId}/status")
    public ResponseEntity<ApiResponse> updateOrderStatus(@PathVariable Long orderId,
                                                         @Valid @RequestBody OrderStatusUpdateRequest request,
                                                         @AuthenticationPrincipal UserDetailsImpl admin,
                                                         HttpServletRequest httpRequest) {
        Order order = orderService.updateOrderStatus(orderId, request.getStatus(), admin.getFullName());
        auditLogService.log(admin.getId(), admin.getFullName(), "UPDATE_ORDER_STATUS", orderId,
                order.getOrderNumber(), "Admin updated order " + order.getOrderNumber()
                        + " status to " + order.getStatus() + ".", clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Order status updated to " + order.getStatus() + "."));
    }

    private String clientIp(HttpServletRequest request) {
        if (request == null) return null;
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
