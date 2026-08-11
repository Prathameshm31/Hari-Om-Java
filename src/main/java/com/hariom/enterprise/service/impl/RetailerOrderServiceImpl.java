package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.EmailService;
import com.hariom.enterprise.service.NotificationService;
import com.hariom.enterprise.service.RetailerOrderService;
import com.hariom.enterprise.service.RewardService;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

@Service
public class RetailerOrderServiceImpl implements RetailerOrderService {

    private static final Logger log = LoggerFactory.getLogger(RetailerOrderServiceImpl.class);

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final BigDecimal LARGE_PURCHASE_THRESHOLD = new BigDecimal("200000");
    private static final BigDecimal DEFAULT_GST_RATE = new BigDecimal("18");

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private InvoiceRepository invoiceRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RetailerActivityRepository activityRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private RewardService rewardService;

    @Autowired
    private EmailService emailService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    // ---------------- Creation ----------------

    @Override
    @Transactional
    public Order createOrder(Long retailerId, CreateOrderRequest request) {
        validateItems(request);
        Retailer retailer = retailerRepository.findById(retailerId)
                .orElseThrow(() -> new CustomException("Retailer not found with id: " + retailerId));

        LocalDateTime orderTime = request.getOrderDate() != null ? request.getOrderDate() : LocalDateTime.now();
        String orderNumber = generateOrderNumber(orderTime);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .invoiceNumber("INV-" + orderNumber)
                .retailer(retailer)
                .customerName(retailer.getUser().getFullName())
                .status(normalize(request.getStatus(), OrderStatus.PENDING.name()))
                .paymentStatus(normalize(request.getPaymentStatus(), PaymentStatus.PENDING.name()))
                .deliveryStatus(normalize(request.getDeliveryStatus(), DeliveryStatus.PENDING.name()))
                .paymentMethod(normalize(request.getPaymentMethod(), "CASH"))
                .salesRepresentative(normalize(request.getSalesRepresentative(), "Admin"))
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryDate(request.getDeliveryDate())
                .remarks(request.getRemarks())
                .build();
        order.setOrderDate(orderTime);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalDiscount = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        int totalQty = 0;
        List<OrderItem> items = new ArrayList<>();

        for (OrderItemRequest ir : request.getItems()) {
            BigDecimal price = ir.getPricePerUnit() == null ? BigDecimal.ZERO : ir.getPricePerUnit();
            BigDecimal qty = BigDecimal.valueOf(ir.getQuantity());
            BigDecimal lineSubtotal = price.multiply(qty);
            BigDecimal discount = ir.getDiscount() == null ? BigDecimal.ZERO : ir.getDiscount();
            BigDecimal gstRate = ir.getGst() == null ? BigDecimal.ZERO : ir.getGst();
            BigDecimal taxable = lineSubtotal.subtract(discount).max(BigDecimal.ZERO);
            BigDecimal gstAmount = taxable.multiply(gstRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = taxable.add(gstAmount);

            subtotal = subtotal.add(lineSubtotal);
            totalDiscount = totalDiscount.add(discount);
            totalGst = totalGst.add(gstAmount);
            totalQty += ir.getQuantity();

            Product product = productRepository.findById(ir.getProductId()).orElse(null);
            items.add(OrderItem.builder()
                    .order(order)
                    .productId(ir.getProductId())
                    .productName(ir.getProductName())
                    .brand(ir.getBrand())
                    .category(ir.getCategory())
                    .quantity(ir.getQuantity())
                    .unit(ir.getUnit())
                    .pricePerUnit(price)
                    .discount(discount)
                    .gst(gstRate)
                    .totalAmount(lineTotal)
                    .productImageUrl(product != null ? product.getImageUrl() : null)
                    .build());
        }

        BigDecimal finalAmount = subtotal.subtract(totalDiscount).add(totalGst).max(BigDecimal.ZERO);
        order.setAmount(subtotal);
        order.setDiscount(totalDiscount);
        order.setGst(totalGst);
        order.setFinalAmount(finalAmount);
        order.setTotalQuantity(totalQty);

        int points = rewardService.computeOrderPoints(finalAmount, retailer.getTier());
        order.setRewardPointsEarned(points);

        order.setItems(items);
        Order saved = orderRepository.save(order);

        invoiceRepository.save(Invoice.builder()
                .order(saved)
                .invoiceNumber("INV-" + orderNumber)
                .invoiceDate(orderTime.toLocalDate())
                .subtotal(subtotal)
                .discount(totalDiscount)
                .gst(totalGst)
                .total(finalAmount)
                .build());

        paymentRepository.save(Payment.builder()
                .order(saved)
                .retailer(retailer)
                .amount(finalAmount)
                .method(order.getPaymentMethod())
                .status(order.getPaymentStatus())
                .transactionId("TXN-" + orderNumber)
                .paymentDate(orderTime)
                .build());

        allocateRewards(retailer, orderNumber, points, finalAmount);

        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.ORDER_PLACED)
                .message("Placed order " + orderNumber + " worth ₹" + finalAmount.toPlainString() + " (" + totalQty + " units).")
                .build());

        recordFirstOrderActivity(retailer, orderNumber, totalQty, existingOrderCount(retailerId), finalAmount);
        notificationService.create(retailer.getUser().getId(),
                "Order recorded",
                "An order " + orderNumber + " worth ₹" + finalAmount.toPlainString()
                        + " was recorded for you.",
                NotificationType.ORDER, "/orders?order=" + saved.getId());
        return saved;
    }

    @Override
    @Transactional
    public Order createRetailerOrder(Long retailerId, CreateOrderRequest request) {
        validateItems(request);
        Retailer retailer = retailerRepository.findById(retailerId)
                .orElseThrow(() -> new CustomException("Retailer not found with id: " + retailerId));

        LocalDateTime orderTime = LocalDateTime.now();
        String orderNumber = generateOrderNumber(orderTime);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .retailer(retailer)
                .customerName(retailer.getUser().getFullName())
                .status(OrderStatus.PENDING.name())
                .paymentStatus(PaymentStatus.PENDING.name())
                .deliveryStatus(DeliveryStatus.PENDING.name())
                .paymentMethod("CASH")
                .salesRepresentative("Admin")
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryDate(request.getDeliveryDate())
                .remarks(request.getRemarks())
                .build();
        order.setOrderDate(orderTime);

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalGst = BigDecimal.ZERO;
        int totalQty = 0;
        List<OrderItem> items = new ArrayList<>();

        for (OrderItemRequest ir : request.getItems()) {
            if (ir.getProductId() == null) {
                throw new CustomException("Each order item must reference a product.");
            }
            Product product = productRepository.findById(ir.getProductId())
                    .orElseThrow(() -> new CustomException("Product not found with id: " + ir.getProductId()));
            validateProductUnit(product, ir.getUnit());

            BigDecimal price = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            int qty = ir.getQuantity() == null ? 0 : ir.getQuantity();
            if (qty <= 0) {
                throw new CustomException("Quantity must be greater than zero for " + product.getProductName() + ".");
            }
            BigDecimal qtyDec = BigDecimal.valueOf(qty);
            BigDecimal lineSubtotal = price.multiply(qtyDec);
            BigDecimal gstRate = ir.getGst() == null ? DEFAULT_GST_RATE : ir.getGst();
            BigDecimal gstAmount = lineSubtotal.multiply(gstRate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = lineSubtotal.add(gstAmount);

            subtotal = subtotal.add(lineSubtotal);
            totalGst = totalGst.add(gstAmount);
            totalQty += qty;

            items.add(OrderItem.builder()
                    .order(order)
                    .productId(product.getId())
                    .productName(product.getProductName())
                    .brand(product.getBrand() != null ? product.getBrand().getName() : null)
                    .category(product.getCategory() != null ? product.getCategory().getName() : null)
                    .quantity(qty)
                    .unit(ir.getUnit() != null && !ir.getUnit().isBlank() ? ir.getUnit().trim() : product.getUnit())
                    .pricePerUnit(price)
                    .discount(BigDecimal.ZERO)
                    .gst(gstRate)
                    .totalAmount(lineTotal)
                    .productImageUrl(product.getImageUrl())
                    .build());
        }

        BigDecimal finalAmount = subtotal.add(totalGst);
        order.setAmount(subtotal);
        order.setDiscount(BigDecimal.ZERO);
        order.setGst(totalGst);
        order.setFinalAmount(finalAmount);
        order.setTotalQuantity(totalQty);
        order.setRewardPointsEarned(0);
        order.setItems(items);

        Order saved = orderRepository.save(order);

        long existingOrders = existingOrderCount(retailerId);
        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.ORDER_PLACED)
                .message("Placed order request " + orderNumber + " worth ₹" + finalAmount.toPlainString()
                        + " (" + totalQty + " units) — awaiting approval.")
                .build());
        recordFirstOrderActivity(retailer, orderNumber, totalQty, existingOrders, finalAmount);
        notificationService.create(retailer.getUser().getId(),
                "Order placed",
                "Your order " + orderNumber + " worth ₹" + finalAmount.toPlainString()
                        + " was placed and is awaiting approval.",
                NotificationType.ORDER, "/orders?order=" + saved.getId());

        String retailerName = retailer.getUser().getFullName();
        userRepository.findByRole(Role.ADMIN).forEach(admin ->
                notificationService.create(admin.getId(),
                        "New order request",
                        retailerName + " placed a new order " + orderNumber + " worth ₹"
                                + finalAmount.toPlainString() + ".",
                        NotificationType.ORDER, "/order-requests/" + saved.getId()));

        try {
            emailService.sendNewOrderAdminEmail(saved,
                    retailer.getUser().getEmail(),
                    retailer.getUser().getMobileNumber());
        } catch (Exception e) {
            log.warn("Failed to send new-order admin email for order {}: {}",
                    saved.getOrderNumber(), e.getMessage());
        }

        return saved;
    }

    private void recordFirstOrderActivity(Retailer retailer, String orderNumber, int totalQty,
                                          long existingOrders, BigDecimal finalAmount) {
        if (existingOrders == 0) {
            activityRepository.save(RetailerActivity.builder()
                    .retailer(retailer)
                    .activityType(ActivityType.FIRST_ORDER)
                    .message("Placed first order " + orderNumber + " — welcome to Hari Om Enterprises.")
                    .build());
        }
        if (finalAmount.compareTo(LARGE_PURCHASE_THRESHOLD) >= 0) {
            activityRepository.save(RetailerActivity.builder()
                    .retailer(retailer)
                    .activityType(ActivityType.LARGE_PURCHASE)
                    .message("Large purchase of ₹" + finalAmount.toPlainString() + " on order " + orderNumber + ".")
                    .build());
        }
    }

    private long existingOrderCount(Long retailerId) {
        return orderRepository.countAllOrdersForRetailer(retailerId);
    }

    private void validateProductUnit(Product product, String unit) {
        if (unit == null || unit.isBlank()) {
            return;
        }
        if (product.getUnit() == null || product.getUnit().isBlank()) {
            return;
        }
        List<String> available = java.util.Arrays.stream(product.getUnit().split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(String::toLowerCase)
                .collect(Collectors.toList());
        if (available.isEmpty()) {
            return;
        }
        String selected = unit != null ? unit.trim().toLowerCase() : "";
        if (!available.contains(selected)) {
            throw new CustomException("Unit '" + unit + "' is not available for " + product.getProductName()
                    + ". Available units: " + product.getUnit());
        }
    }

    private void allocateRewards(Retailer retailer, String orderNumber, int points, BigDecimal finalAmount) {
        if (points > 0) {
            rewardService.addPoints(retailer, RewardTransactionType.ORDER, points,
                    "Reward points for order " + orderNumber + " (₹" + finalAmount.toPlainString() + ")");
        }
        BigDecimal totalPurchase = orderRepository.getTotalPurchaseForRetailer(retailer.getId());
        rewardService.evaluateAndUpgrade(retailer, totalPurchase);
    }

    private void validateItems(CreateOrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new CustomException("Order must contain at least one item.");
        }
    }

    // ---------------- Retailer queries ----------------

    @Override
    public PageResponse<OrderDto> getRetailerOrders(Long retailerId, String search, String category, String orderStatus,
                                                    String paymentStatus, String fromDate, String toDate,
                                                    int page, int size, String sortBy, String sortDir) {
        retailerRepository.findById(retailerId)
                .orElseThrow(() -> new ResourceNotFoundException("Retailer not found with id: " + retailerId));
        Specification<Order> spec = buildRetailerSpec(retailerId, search, category, orderStatus, paymentStatus, fromDate, toDate);
        Page<Order> result = orderRepository.findAll(spec, PageRequest.of(page, size, buildOrderSort(sortBy, sortDir)));
        return toPage(result);
    }

    @Override
    public OrderDetailDto getRetailerOrderDetail(Long retailerId, Long orderId) {
        OrderDetailDto dto = buildOrderDetail(orderId);
        if (dto.getRetailerId() == null || !retailerId.equals(dto.getRetailerId())) {
            throw new ResourceNotFoundException("Order not found.");
        }
        return dto;
    }

    @Override
    @Transactional
    public Order cancelRetailerOrder(Long retailerId, Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (order.getRetailer() == null || !retailerId.equals(order.getRetailer().getId())) {
            throw new ResourceNotFoundException("Order not found.");
        }
        if (!OrderStatus.PENDING.name().equals(order.getStatus())) {
            throw new CustomException("Only pending orders can be cancelled.");
        }
        order.setStatus(OrderStatus.CANCELLED.name());
        Order saved = orderRepository.save(order);
        activityRepository.save(RetailerActivity.builder()
                .retailer(order.getRetailer())
                .activityType(ActivityType.ORDER_CANCELLED)
                .message("Cancelled order " + order.getOrderNumber() + ".")
                .build());
        notificationService.create(order.getRetailer().getUser().getId(),
                "Order cancelled",
                "Order " + order.getOrderNumber() + " was cancelled.",
                NotificationType.ORDER, "/orders?order=" + saved.getId());
        return saved;
    }

    // ---------------- Admin queries ----------------

    @Override
    public PageResponse<OrderDto> getOrderRequests(String search, String status, int page, int size,
                                                   String sortBy, String sortDir) {
        Specification<Order> spec = buildAdminSpec(search, status);
        Page<Order> result = orderRepository.findAll(spec, PageRequest.of(page, size, buildOrderSort(sortBy, sortDir)));
        return toPage(result);
    }

    @Override
    public OrderDetailDto getOrderRequestDetail(Long orderId) {
        return buildOrderDetail(orderId);
    }

    // ---------------- Admin actions ----------------

    @Override
    @Transactional
    public Order approveOrder(Long orderId, String adminName) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (!OrderStatus.PENDING.name().equals(order.getStatus())) {
            throw new CustomException("Only pending orders can be approved. Current status: " + order.getStatus());
        }
        Retailer retailer = order.getRetailer();
        if (retailer == null) {
            throw new CustomException("Order has no linked retailer.");
        }

        order.setStatus(OrderStatus.APPROVED.name());
        order.setApprovedBy(adminName);
        order.setApprovedDate(LocalDateTime.now());

        if (order.getInvoiceNumber() == null || order.getInvoiceNumber().isBlank()) {
            order.setInvoiceNumber("INV-" + order.getOrderNumber());
            invoiceRepository.save(Invoice.builder()
                    .order(order)
                    .invoiceNumber(order.getInvoiceNumber())
                    .invoiceDate(LocalDate.now())
                    .subtotal(order.getAmount())
                    .discount(order.getDiscount())
                    .gst(order.getGst())
                    .total(order.getFinalAmount())
                    .build());
        }

        int points = rewardService.computeOrderPoints(order.getFinalAmount(), retailer.getTier());
        order.setRewardPointsEarned(points);
        if (points > 0) {
            rewardService.addPoints(retailer, RewardTransactionType.ORDER, points,
                    "Reward points for approved order " + order.getOrderNumber()
                            + " (₹" + order.getFinalAmount().toPlainString() + ")");
        }
        BigDecimal totalPurchase = orderRepository.getTotalPurchaseForRetailer(retailer.getId());
        rewardService.evaluateAndUpgrade(retailer, totalPurchase);

        Order saved = orderRepository.save(order);

        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.ORDER_APPROVED)
                .message("Order " + order.getOrderNumber() + " was approved. " + points + " reward points credited.")
                .build());

        notificationService.create(retailer.getUser().getId(),
                "Order approved",
                "Order " + order.getOrderNumber() + " was approved. " + points
                        + " reward points credited to your account.",
                NotificationType.ORDER, "/orders?order=" + orderId);

        String email = retailer.getUser().getEmail();
        try {
            emailService.sendOrderApprovedEmail(retailer.getUser().getFullName(), email, order);
        } catch (Exception e) {
            // Email failure should not roll back the approval.
        }
        return saved;
    }

    @Override
    @Transactional
    public Order rejectOrder(Long orderId, String adminName, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new CustomException("Rejection reason is required.");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (!OrderStatus.PENDING.name().equals(order.getStatus())) {
            throw new CustomException("Only pending orders can be rejected. Current status: " + order.getStatus());
        }
        Retailer retailer = order.getRetailer();
        if (retailer == null) {
            throw new CustomException("Order has no linked retailer.");
        }

        order.setStatus(OrderStatus.REJECTED.name());
        order.setRejectionReason(reason.trim());
        order.setRejectedBy(adminName);
        order.setRejectedDate(LocalDateTime.now());
        Order saved = orderRepository.save(order);

        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.ORDER_REJECTED)
                .message("Order " + order.getOrderNumber() + " was rejected. Reason: " + reason.trim())
                .build());

        notificationService.create(retailer.getUser().getId(),
                "Order rejected",
                "Order " + order.getOrderNumber() + " was rejected. Reason: " + reason.trim(),
                NotificationType.ORDER, "/orders?order=" + saved.getId());

        String email = retailer.getUser().getEmail();
        try {
            emailService.sendOrderRejectedEmail(retailer.getUser().getFullName(), email, order.getOrderNumber(), reason.trim());
        } catch (Exception e) {
            // Email failure should not roll back the rejection.
        }
        return saved;
    }

    @Override
    @Transactional
    public Order updateOrderStatus(Long orderId, String status, String adminName) {
        OrderStatus target;
        try {
            target = OrderStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new CustomException("Invalid order status: " + status);
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        if (target == OrderStatus.PENDING || target == OrderStatus.REJECTED || target == OrderStatus.APPROVED) {
            throw new CustomException("Status " + target + " cannot be set through this endpoint.");
        }
        order.setStatus(target.name());
        Order saved = orderRepository.save(order);
        if (order.getRetailer() != null) {
            activityRepository.save(RetailerActivity.builder()
                    .retailer(order.getRetailer())
                    .activityType(ActivityType.ORDER_APPROVED)
                    .message("Order " + order.getOrderNumber() + " status updated to " + target.name() + ".")
                    .build());
        }
        return saved;
    }

    // ---------------- Mapping helpers ----------------

    private PageResponse<OrderDto> toPage(Page<Order> result) {
        List<Long> orderIds = result.getContent().stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemsByOrder = new java.util.HashMap<>();
        if (!orderIds.isEmpty()) {
            orderItemRepository.findByOrderIdIn(orderIds)
                    .forEach(item -> itemsByOrder.computeIfAbsent(item.getOrder().getId(), k -> new ArrayList<>()).add(item));
        }
        List<OrderDto> content = result.getContent().stream()
                .map(o -> toOrderDto(o, itemsByOrder.getOrDefault(o.getId(), List.of())))
                .collect(Collectors.toList());
        return PageResponse.<OrderDto>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    private OrderDto toOrderDto(Order order, List<OrderItem> items) {
        OrderItem primary = items.isEmpty() ? null : items.get(0);
        return OrderDto.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .invoiceNumber(order.getInvoiceNumber())
                .orderDate(order.getOrderDate() != null ? order.getOrderDate().toString() : null)
                .deliveryDate(order.getDeliveryDate() != null ? order.getDeliveryDate().toString() : null)
                .totalQuantity(order.getTotalQuantity())
                .totalAmount(order.getAmount())
                .discount(order.getDiscount())
                .gst(order.getGst())
                .finalAmount(order.getFinalAmount())
                .rewardPointsEarned(order.getRewardPointsEarned())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .deliveryStatus(order.getDeliveryStatus())
                .paymentMethod(order.getPaymentMethod())
                .salesRepresentative(order.getSalesRepresentative())
                .retailerId(order.getRetailer() != null ? order.getRetailer().getId() : null)
                .retailerName(order.getRetailer() != null ? order.getRetailer().getUser().getFullName() : order.getCustomerName())
                .shopName(order.getRetailer() != null ? order.getRetailer().getShopName() : null)
                .mobileNumber(order.getRetailer() != null ? order.getRetailer().getUser().getMobileNumber() : null)
                .deliveryAddress(order.getDeliveryAddress())
                .remarks(order.getRemarks())
                .rejectionReason(order.getRejectionReason())
                .approvedBy(order.getApprovedBy())
                .rejectedBy(order.getRejectedBy())
                .approvedDate(order.getApprovedDate() != null ? order.getApprovedDate().toString() : null)
                .rejectedDate(order.getRejectedDate() != null ? order.getRejectedDate().toString() : null)
                .itemCount(items.size())
                .productName(primary != null ? primary.getProductName() : order.getProductName())
                .category(primary != null ? primary.getCategory() : null)
                .brand(primary != null ? primary.getBrand() : null)
                .unit(primary != null ? primary.getUnit() : null)
                .pricePerUnit(primary != null ? primary.getPricePerUnit() : null)
                .build();
    }

    private OrderDetailDto buildOrderDetail(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<Payment> payments = paymentRepository.findByOrderId(orderId);
        Retailer retailer = order.getRetailer();
        User user = retailer != null ? retailer.getUser() : null;

        return OrderDetailDto.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .invoiceNumber(order.getInvoiceNumber())
                .orderDate(order.getOrderDate() != null ? order.getOrderDate().toString() : null)
                .deliveryDate(order.getDeliveryDate() != null ? order.getDeliveryDate().toString() : null)
                .deliveryAddress(order.getDeliveryAddress())
                .status(order.getStatus())
                .paymentStatus(order.getPaymentStatus())
                .deliveryStatus(order.getDeliveryStatus())
                .paymentMethod(order.getPaymentMethod())
                .salesRepresentative(order.getSalesRepresentative())
                .totalQuantity(order.getTotalQuantity())
                .totalAmount(order.getAmount())
                .discount(order.getDiscount())
                .gst(order.getGst())
                .finalAmount(order.getFinalAmount())
                .rewardPointsEarned(order.getRewardPointsEarned())
                .retailerId(retailer != null ? retailer.getId() : null)
                .retailerName(user != null ? user.getFullName() : order.getCustomerName())
                .shopName(retailer != null ? retailer.getShopName() : null)
                .retailerMobile(user != null ? user.getMobileNumber() : null)
                .retailerEmail(user != null ? user.getEmail() : null)
                .retailerAddress(retailer != null ? joinAddress(retailer) : null)
                .remarks(order.getRemarks())
                .rejectionReason(order.getRejectionReason())
                .approvedBy(order.getApprovedBy())
                .rejectedBy(order.getRejectedBy())
                .approvedDate(order.getApprovedDate() != null ? order.getApprovedDate().toString() : null)
                .rejectedDate(order.getRejectedDate() != null ? order.getRejectedDate().toString() : null)
                .items(items.stream().map(this::toOrderItemDto).collect(Collectors.toList()))
                .payments(payments.stream().map(this::toPaymentDto).collect(Collectors.toList()))
                .build();
    }

    private String joinAddress(Retailer retailer) {
        StringBuilder sb = new StringBuilder();
        if (retailer.getAddress() != null && !retailer.getAddress().isBlank()) sb.append(retailer.getAddress());
        if (retailer.getCity() != null && !retailer.getCity().isBlank()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(retailer.getCity());
        }
        if (retailer.getState() != null && !retailer.getState().isBlank()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(retailer.getState());
        }
        if (retailer.getPincode() != null && !retailer.getPincode().isBlank()) {
            if (sb.length() > 0) sb.append(" - ");
            sb.append(retailer.getPincode());
        }
        return sb.toString();
    }

    private OrderItemDto toOrderItemDto(OrderItem item) {
        return OrderItemDto.builder()
                .id(item.getId())
                .productId(item.getProductId())
                .productName(item.getProductName())
                .brand(item.getBrand())
                .category(item.getCategory())
                .quantity(item.getQuantity())
                .unit(item.getUnit())
                .pricePerUnit(item.getPricePerUnit())
                .discount(item.getDiscount())
                .gst(item.getGst())
                .totalAmount(item.getTotalAmount())
                .productImageUrl(item.getProductImageUrl())
                .build();
    }

    private PaymentDto toPaymentDto(Payment p) {
        return PaymentDto.builder()
                .id(p.getId())
                .amount(p.getAmount())
                .method(p.getMethod())
                .status(p.getStatus())
                .transactionId(p.getTransactionId())
                .paymentDate(p.getPaymentDate() != null ? p.getPaymentDate().toString() : null)
                .build();
    }

    // ---------------- Specifications ----------------

    private Specification<Order> buildRetailerSpec(Long retailerId, String search, String category, String orderStatus,
                                                   String paymentStatus, String fromDate, String toDate) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("retailer").get("id"), retailerId));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                Join<Order, OrderItem> items = root.join("items");
                query.distinct(true);
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("orderNumber")), like),
                        cb.like(cb.lower(root.get("invoiceNumber")), like),
                        cb.like(cb.lower(items.get("productName")), like)
                ));
            }
            if (category != null && !category.isBlank()) {
                Join<Order, OrderItem> items = root.join("items");
                query.distinct(true);
                predicates.add(cb.equal(items.get("category"), category.trim()));
            }
            if (orderStatus != null && !orderStatus.isBlank()) {
                predicates.add(cb.equal(root.get("status"), orderStatus.trim().toUpperCase()));
            }
            if (paymentStatus != null && !paymentStatus.isBlank()) {
                predicates.add(cb.equal(root.get("paymentStatus"), paymentStatus.trim().toUpperCase()));
            }
            applyDateRange(predicates, root, cb, fromDate, toDate);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Specification<Order> buildAdminSpec(String search, String status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isNotNull(root.get("retailer")));
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                Join<Order, Retailer> retailer = root.join("retailer");
                Join<Retailer, User> user = retailer.join("user");
                Join<Order, OrderItem> items = root.join("items");
                query.distinct(true);
                predicates.add(cb.or(
                        cb.like(cb.lower(user.get("fullName")), like),
                        cb.like(cb.lower(user.get("mobileNumber")), like),
                        cb.like(cb.lower(retailer.get("shopName")), like),
                        cb.like(cb.lower(root.get("orderNumber")), like),
                        cb.like(cb.lower(items.get("productName")), like)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void applyDateRange(List<Predicate> predicates, jakarta.persistence.criteria.Root<Order> root,
                                jakarta.persistence.criteria.CriteriaBuilder cb, String fromDate, String toDate) {
        if (fromDate != null && !fromDate.isBlank()) {
            try {
                LocalDate from = LocalDate.parse(fromDate);
                predicates.add(cb.greaterThanOrEqualTo(root.get("orderDate"), from.atStartOfDay()));
            } catch (Exception ignored) {
            }
        }
        if (toDate != null && !toDate.isBlank()) {
            try {
                LocalDate to = LocalDate.parse(toDate);
                predicates.add(cb.lessThanOrEqualTo(root.get("orderDate"), to.atTime(23, 59, 59)));
            } catch (Exception ignored) {
            }
        }
    }

    private Sort buildOrderSort(String sortBy, String sortDir) {
        String field = switch (sortBy == null || sortBy.isBlank() ? "orderDate" : sortBy) {
            case "orderNumber" -> "orderNumber";
            case "finalAmount" -> "finalAmount";
            case "status" -> "status";
            case "retailerName" -> "retailer.user.fullName";
            case "shopName" -> "retailer.shopName";
            default -> "orderDate";
        };
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }

    // ---------------- Utilities ----------------

    private String generateOrderNumber(LocalDateTime time) {
        int seq = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "ORD-" + time.format(ORDER_NO_FMT) + "-" + seq;
    }

    private String normalize(String value, String defaultValue) {
        return (value == null || value.isBlank()) ? defaultValue : value.trim().toUpperCase();
    }
}
