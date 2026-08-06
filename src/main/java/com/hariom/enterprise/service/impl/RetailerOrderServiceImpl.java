package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.CreateOrderRequest;
import com.hariom.enterprise.dto.OrderItemRequest;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.RetailerOrderService;
import com.hariom.enterprise.service.RewardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class RetailerOrderServiceImpl implements RetailerOrderService {

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final BigDecimal LARGE_PURCHASE_THRESHOLD = new BigDecimal("200000");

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

    @Override
    @Transactional
    public Order createOrder(Long retailerId, CreateOrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new CustomException("Order must contain at least one item.");
        }
        Retailer retailer = retailerRepository.findById(retailerId)
                .orElseThrow(() -> new CustomException("Retailer not found with id: " + retailerId));

        LocalDateTime orderTime = request.getOrderDate() != null ? request.getOrderDate() : LocalDateTime.now();
        String orderNumber = generateOrderNumber(orderTime);

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .invoiceNumber("INV-" + orderNumber)
                .retailer(retailer)
                .customerName(retailer.getUser().getFullName())
                .status(normalize(request.getStatus(), OrderStatus.CONFIRMED.name()))
                .paymentStatus(normalize(request.getPaymentStatus(), PaymentStatus.PAID.name()))
                .deliveryStatus(normalize(request.getDeliveryStatus(), DeliveryStatus.PROCESSING.name()))
                .paymentMethod(normalize(request.getPaymentMethod(), "CASH"))
                .salesRepresentative(normalize(request.getSalesRepresentative(), "Admin"))
                .deliveryAddress(request.getDeliveryAddress())
                .deliveryDate(request.getDeliveryDate())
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

        long existingOrders = orderRepository.countOrdersForRetailer(retailerId);
        if (points > 0) {
            rewardService.addPoints(retailer, RewardTransactionType.ORDER, points,
                    "Reward points for order " + orderNumber + " (₹" + finalAmount.toPlainString() + ")");
        }

        BigDecimal totalPurchase = orderRepository.getTotalPurchaseForRetailer(retailerId);
        rewardService.evaluateAndUpgrade(retailer, totalPurchase);

        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(ActivityType.ORDER_PLACED)
                .message("Placed order " + orderNumber + " worth ₹" + finalAmount.toPlainString() + " (" + totalQty + " units).")
                .build());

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

        return saved;
    }

    private String generateOrderNumber(LocalDateTime time) {
        int seq = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "ORD-" + time.format(ORDER_NO_FMT) + "-" + seq;
    }

    private String normalize(String value, String defaultValue) {
        return (value == null || value.isBlank()) ? defaultValue : value.trim().toUpperCase();
    }
}
