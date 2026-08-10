package com.hariom.enterprise.service.impl;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.*;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.exception.ResourceNotFoundException;
import com.hariom.enterprise.repository.*;
import com.hariom.enterprise.service.RetailerService;
import com.hariom.enterprise.service.RewardService;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RetailerServiceImpl implements RetailerService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");

    @Autowired
    private RetailerRepository retailerRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RewardPointsRepository rewardPointsRepository;

    @Autowired
    private RewardTransactionRepository rewardTransactionRepository;

    @Autowired
    private TierHistoryRepository tierHistoryRepository;

    @Autowired
    private RetailerActivityRepository activityRepository;

    @Autowired
    private RetailerLoginHistoryRepository loginHistoryRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Autowired
    private RetailerAddressRepository retailerAddressRepository;

    @Autowired
    private RewardService rewardService;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    @Override
    public PageResponse<RetailerSummaryDto> getAllRetailers(String search, String tier, String city,
                                                            String activeStatus, String onlineStatus,
                                                            int page, int size, String sortBy, String sortDir) {
        Specification<Retailer> spec = buildRetailerSpec(search, tier, city, activeStatus, onlineStatus);
        Sort sort = buildRetailerSort(sortBy, sortDir);
        Page<Retailer> result = retailerRepository.findAll(spec, PageRequest.of(page, size, sort));

        Map<Long, Object[]> statsMap = buildStatsMap();
        Map<Long, RewardPoints> rewardMap = new HashMap<>();
        List<Long> ids = result.getContent().stream().map(Retailer::getId).collect(Collectors.toList());
        if (!ids.isEmpty()) {
            rewardPointsRepository.findAllByRetailerIdIn(ids)
                    .forEach(rp -> rewardMap.put(rp.getRetailer().getId(), rp));
        }

        List<RetailerSummaryDto> content = result.getContent().stream()
                .map(r -> toSummaryDto(r, statsMap.get(r.getId()), rewardMap.get(r.getId())))
                .collect(Collectors.toList());

        return PageResponse.<RetailerSummaryDto>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    @Override
    public Retailer getRetailer(Long retailerId) {
        return retailerRepository.findByIdAndIsDeletedFalse(retailerId)
                .orElseThrow(() -> new ResourceNotFoundException("Retailer not found with id: " + retailerId));
    }

    @Override
    public Long findRetailerIdByUserId(Long userId) {
        return retailerRepository.findByUserId(userId).map(Retailer::getId).orElse(null);
    }

    @Override
    public RetailerDetailDto getRetailerDetail(Long retailerId) {
        Retailer retailer = getRetailer(retailerId);
        User user = retailer.getUser();
        BigDecimal totalPurchase = orderRepository.getTotalPurchaseForRetailer(retailerId);
        long totalOrders = orderRepository.countOrdersForRetailer(retailerId);
        LocalDateTime lastOrder = orderRepository.getLastOrderDateForRetailer(retailerId);
        RewardInfoDto rewardInfo = rewardService.getRewardInfo(retailer, totalPurchase);

        return RetailerDetailDto.builder()
                .id(retailer.getId())
                .name(user.getFullName())
                .shopName(retailer.getShopName())
                .companyName(user.getCompanyName())
                .mobileNumber(user.getMobileNumber())
                .email(user.getEmail())
                .address(retailer.getAddress())
                .city(retailer.getCity())
                .state(retailer.getState())
                .pincode(retailer.getPincode())
                .gstNumber(retailer.getGstNumber())
                .panNumber(retailer.getPanNumber())
                .profileImageUrl(retailer.getProfileImageUrl())
                .registrationDate(retailer.getRegistrationDate() != null ? retailer.getRegistrationDate().toString() : null)
                .isActive(Boolean.TRUE.equals(user.getIsActive()))
                .onlineStatus(user.getStatus() != null ? user.getStatus().name() : "OFFLINE")
                .lastLoginTime(user.getLastLoginTime() != null ? user.getLastLoginTime().toString() : null)
                .lastLogoutTime(user.getLastLogoutTime() != null ? user.getLastLogoutTime().toString() : null)
                .tier(retailer.getTier().name())
                .totalOrders(totalOrders)
                .totalPurchaseAmount(totalPurchase)
                .lastOrderDate(lastOrder != null ? lastOrder.toString() : null)
                .rewardInfo(rewardInfo)
                .build();
    }

    @Override
    @Transactional
    public RetailerDetailDto updateRetailer(Long retailerId, UpdateRetailerRequest request) {
        return applyRetailerUpdate(retailerId, request, "Retailer profile updated by Admin.");
    }

    @Override
    @Transactional
    public RetailerDetailDto updateMyRetailer(Long retailerId, UpdateRetailerRequest request) {
        return applyRetailerUpdate(retailerId, request, "Profile updated by the retailer.");
    }

    private RetailerDetailDto applyRetailerUpdate(Long retailerId, UpdateRetailerRequest request,
                                                  String activityMessage) {
        Retailer retailer = getRetailer(retailerId);
        User user = retailer.getUser();

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getCompanyName() != null) {
            user.setCompanyName(request.getCompanyName().trim());
        }
        if (request.getMobileNumber() != null && !request.getMobileNumber().isBlank()) {
            String mobile = request.getMobileNumber().trim();
            Optional<User> byMobile = userRepository.findByMobileNumber(mobile);
            if (byMobile.isPresent() && !byMobile.get().getId().equals(user.getId())) {
                throw new CustomException("Mobile number already registered.");
            }
            user.setMobileNumber(mobile);
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()) {
            String email = request.getEmail().trim();
            Optional<User> byEmail = userRepository.findByEmail(email);
            if (byEmail.isPresent() && !byEmail.get().getId().equals(user.getId())) {
                throw new CustomException("Email already registered.");
            }
            user.setEmail(email);
        }

        if (request.getShopName() != null) retailer.setShopName(request.getShopName().trim());
        if (request.getAddress() != null) retailer.setAddress(request.getAddress());
        if (request.getCity() != null) retailer.setCity(request.getCity().trim());
        if (request.getState() != null) retailer.setState(request.getState().trim());
        if (request.getPincode() != null) retailer.setPincode(request.getPincode().trim());
        if (request.getGstNumber() != null) retailer.setGstNumber(request.getGstNumber().trim());
        if (request.getPanNumber() != null) retailer.setPanNumber(request.getPanNumber().trim());
        if (request.getProfileImageUrl() != null) retailer.setProfileImageUrl(request.getProfileImageUrl().trim());

        userRepository.save(user);
        retailerRepository.save(retailer);
        addActivity(retailer, ActivityType.PROFILE_UPDATE, activityMessage);
        return getRetailerDetail(retailerId);
    }

    @Override
    @Transactional
    public RetailerDetailDto createRetailer(CreateRetailerRequest request) {
        if (userRepository.existsByEmail(request.getEmail().trim())) {
            throw new CustomException("Email already registered: " + request.getEmail());
        }
        if (userRepository.existsByMobileNumber(request.getMobileNumber().trim())) {
            throw new CustomException("Mobile number already registered: " + request.getMobileNumber());
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .companyName(request.getCompanyName())
                .mobileNumber(request.getMobileNumber().trim())
                .email(request.getEmail().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.USER)
                .isActive(true)
                .status(UserStatus.OFFLINE)
                .build();
        user = userRepository.save(user);

        Retailer retailer = Retailer.builder()
                .user(user)
                .shopName(request.getShopName())
                .gstNumber(request.getGstNumber())
                .panNumber(request.getPanNumber())
                .address(request.getAddress())
                .city(request.getCity())
                .state(request.getState())
                .pincode(request.getPincode())
                .profileImageUrl(request.getProfileImageUrl())
                .tier(Tier.BRONZE)
                .isDeleted(false)
                .build();
        retailer = retailerRepository.save(retailer);

        rewardService.getOrCreateAccount(retailer);
        addActivity(retailer, ActivityType.REGISTERED, "Retailer account created by Admin.");
        return getRetailerDetail(retailer.getId());
    }

    @Override
    @Transactional
    public void deleteRetailer(Long retailerId) {
        Retailer retailer = getRetailer(retailerId);
        retailer.setIsDeleted(true);
        retailerRepository.save(retailer);

        User user = retailer.getUser();
        user.setIsActive(false);
        user.setStatus(UserStatus.OFFLINE);
        userRepository.save(user);

        addActivity(retailer, ActivityType.STATUS_CHANGE, "Retailer deleted (soft delete) by Admin.");
    }

    @Override
    @Transactional
    public void updateRetailerStatus(Long retailerId, Boolean isActive) {
        Retailer retailer = getRetailer(retailerId);
        User user = retailer.getUser();
        user.setIsActive(isActive);
        if (!Boolean.TRUE.equals(isActive)) {
            user.setStatus(UserStatus.OFFLINE);
        }
        userRepository.save(user);
        addActivity(retailer, ActivityType.STATUS_CHANGE,
                "Retailer account " + (Boolean.TRUE.equals(isActive) ? "activated" : "deactivated") + " by Admin.");
    }

    @Override
    public List<String> getCities() {
        return retailerRepository.findAllCities();
    }

    @Override
    public List<TopRetailerDto> getTopRetailers(String sortBy, String search, int limit) {
        Map<Long, Object[]> statsMap = buildStatsMap();
        Map<Long, RewardPoints> rewardMap = new HashMap<>();
        List<Retailer> retailers = retailerRepository.findAllByIsDeletedFalse();
        List<Long> ids = retailers.stream().map(Retailer::getId).collect(Collectors.toList());
        if (!ids.isEmpty()) {
            rewardPointsRepository.findAllByRetailerIdIn(ids)
                    .forEach(rp -> rewardMap.put(rp.getRetailer().getId(), rp));
        }

        String term = search == null ? "" : search.trim().toLowerCase();
        int max = limit <= 0 ? 5 : Math.min(limit, 100);

        List<TopRetailerDto> result = retailers.stream()
                .filter(r -> term.isEmpty()
                        || r.getUser().getFullName().toLowerCase().contains(term)
                        || (r.getShopName() != null && r.getShopName().toLowerCase().contains(term)))
                .map(r -> {
                    Object[] stats = statsMap.get(r.getId());
                    long totalOrders = stats != null ? ((Number) stats[1]).longValue() : 0;
                    BigDecimal totalPurchase = stats != null
                            ? BigDecimal.valueOf(((Number) stats[2]).doubleValue()) : BigDecimal.ZERO;
                    LocalDateTime lastOrder = stats != null ? (LocalDateTime) stats[3] : null;
                    RewardPoints rp = rewardMap.get(r.getId());
                    return TopRetailerDto.builder()
                            .retailerId(r.getId())
                            .retailerName(r.getUser().getFullName())
                            .shopName(r.getShopName())
                            .tier(r.getTier().name())
                            .rewardPoints(rp != null ? rp.getCurrentBalance() : 0)
                            .totalPurchase(totalPurchase)
                            .totalOrders(totalOrders)
                            .lastOrderDate(lastOrder != null ? lastOrder.toString() : null)
                            .profileImageUrl(r.getProfileImageUrl())
                            .city(r.getCity())
                            .build();
                })
                .sorted(topRetailerComparator(sortBy))
                .limit(max)
                .collect(Collectors.toList());

        for (int i = 0; i < result.size(); i++) {
            result.get(i).setRank(i + 1);
        }
        return result;
    }

    private Comparator<TopRetailerDto> topRetailerComparator(String sortBy) {
        Comparator<TopRetailerDto> cmp;
        if ("purchase".equalsIgnoreCase(sortBy) || "totalPurchase".equalsIgnoreCase(sortBy)) {
            cmp = Comparator.comparing(TopRetailerDto::getTotalPurchase);
        } else if ("orders".equalsIgnoreCase(sortBy) || "totalOrders".equalsIgnoreCase(sortBy)) {
            cmp = Comparator.comparing(TopRetailerDto::getTotalOrders);
        } else {
            cmp = Comparator.comparing(TopRetailerDto::getRewardPoints);
        }
        return cmp.reversed();
    }

    @Override
    @Transactional
    public void resetPassword(Long retailerId, String newPassword) {
        Retailer retailer = getRetailer(retailerId);
        User user = retailer.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        addActivity(retailer, ActivityType.PASSWORD_RESET, "Password reset by Admin.");
    }

    @Override
    public BigDecimal getTotalPurchase(Long retailerId) {
        return orderRepository.getTotalPurchaseForRetailer(retailerId);
    }

    @Override
    public void recordActivity(Long retailerId, ActivityType type, String message) {
        addActivity(getRetailer(retailerId), type, message);
    }

    @Override
    public PageResponse<OrderDto> getRetailerOrders(Long retailerId, String search, String category, String orderStatus,
                                                    String paymentStatus, String fromDate, String toDate,
                                                    int page, int size, String sortBy, String sortDir) {
        getRetailer(retailerId);
        Specification<Order> spec = buildOrderSpec(retailerId, search, category, orderStatus, paymentStatus, fromDate, toDate);
        Sort sort = buildOrderSort(sortBy, sortDir);
        Page<Order> result = orderRepository.findAll(spec, PageRequest.of(page, size, sort));

        List<Long> orderIds = result.getContent().stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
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

    @Override
    public OrderDetailDto getOrderDetail(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
        List<OrderItem> items = orderItemRepository.findByOrderId(orderId);
        List<Payment> payments = paymentRepository.findByOrderId(orderId);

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
                .retailerId(order.getRetailer() != null ? order.getRetailer().getId() : null)
                .retailerName(order.getRetailer() != null ? order.getRetailer().getUser().getFullName() : order.getCustomerName())
                .items(items.stream().map(this::toOrderItemDto).collect(Collectors.toList()))
                .payments(payments.stream().map(this::toPaymentDto).collect(Collectors.toList()))
                .build();
    }

    @Override
    public AnalyticsDto getAnalytics(Long retailerId) {
        getRetailer(retailerId);

        List<MonthValueDto> monthlyPurchase = new ArrayList<>();
        List<MonthValueDto> monthlyOrders = new ArrayList<>();
        List<MonthValueDto> monthlyRewardPoints = new ArrayList<>();

        for (Object[] row : orderRepository.getMonthlyOrderStats(retailerId)) {
            String label = String.format("%04d-%02d", ((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            long count = ((Number) row[2]).longValue();
            double amount = ((Number) row[3]).doubleValue();
            double points = ((Number) row[4]).doubleValue();
            monthlyOrders.add(MonthValueDto.builder().label(label).value(count).build());
            monthlyPurchase.add(MonthValueDto.builder().label(label).value(amount).build());
            monthlyRewardPoints.add(MonthValueDto.builder().label(label).value(points).build());
        }

        List<NameValueDto> categories = orderItemRepository.getCategoryDistribution(retailerId).stream()
                .map(r -> NameValueDto.builder().name(String.valueOf(r[0])).value(((Number) r[1]).doubleValue()).build())
                .collect(Collectors.toList());

        List<NameValueDto> brands = orderItemRepository.getBrandPurchases(retailerId).stream()
                .map(r -> NameValueDto.builder().name(String.valueOf(r[0])).value(((Number) r[1]).doubleValue()).build())
                .collect(Collectors.toList());

        List<FrequentProductDto> frequentProducts = orderItemRepository.getFrequentlyPurchasedProducts(retailerId).stream()
                .map(r -> FrequentProductDto.builder()
                        .productId(r[0] != null ? ((Number) r[0]).longValue() : null)
                        .name(String.valueOf(r[1]))
                        .brand(r[2] != null ? String.valueOf(r[2]) : null)
                        .category(r[3] != null ? String.valueOf(r[3]) : null)
                        .image(r[4] != null ? String.valueOf(r[4]) : null)
                        .totalQuantity(((Number) r[5]).intValue())
                        .totalAmount(BigDecimal.valueOf(((Number) r[6]).doubleValue()))
                        .lastPurchasedDate(r[7] != null ? String.valueOf(r[7]) : null)
                        .build())
                .collect(Collectors.toList());

        return AnalyticsDto.builder()
                .monthlyPurchase(monthlyPurchase)
                .monthlyOrders(monthlyOrders)
                .monthlyRewardPoints(monthlyRewardPoints)
                .categoryDistribution(categories)
                .brandPurchases(brands)
                .frequentProducts(frequentProducts)
                .build();
    }

    @Override
    public List<TimelineDto> getTimeline(Long retailerId) {
        return activityRepository.findByRetailerIdOrderByCreatedDateDesc(retailerId).stream()
                .map(a -> TimelineDto.builder()
                        .id(a.getId())
                        .type(a.getActivityType().name())
                        .message(a.getMessage())
                        .date(a.getCreatedDate() != null ? a.getCreatedDate().toString() : null)
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    public List<RetailerLoginDto> getLoginHistory(Long retailerId) {
        return loginHistoryRepository.findTop50ByRetailerIdOrderByLoginTimeDesc(retailerId).stream()
                .map(h -> RetailerLoginDto.builder()
                        .id(h.getId())
                        .loginTime(h.getLoginTime() != null ? h.getLoginTime().toString() : null)
                        .logoutTime(h.getLogoutTime() != null ? h.getLogoutTime().toString() : null)
                        .ipAddress(h.getIpAddress())
                        .deviceInfo(h.getDeviceInfo())
                        .build())
                .collect(Collectors.toList());
    }

    // ---------------- Export methods ----------------

    @Override
    public byte[] exportRetailersExcel() {
        List<RetailerSummaryDto> data = exportRetailerData();
        String[] headers = {"ID", "Retailer Name", "Shop Name", "Mobile", "City", "GST", "Tier", "Reward Points",
                "Total Orders", "Total Purchase", "Last Order", "Status", "Online"};
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Retailers");
            writeExcelHeader(wb, sheet, headers);
            int r = 1;
            for (RetailerSummaryDto d : data) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(d.getId());
                row.createCell(1).setCellValue(d.getName());
                row.createCell(2).setCellValue(d.getShopName());
                row.createCell(3).setCellValue(d.getMobileNumber());
                row.createCell(4).setCellValue(d.getCity());
                row.createCell(5).setCellValue(d.getGstNumber());
                row.createCell(6).setCellValue(d.getTier());
                row.createCell(7).setCellValue(d.getRewardPoints());
                row.createCell(8).setCellValue(d.getTotalOrders());
                row.createCell(9).setCellValue(d.getTotalPurchaseAmount() == null ? 0 : d.getTotalPurchaseAmount().doubleValue());
                row.createCell(10).setCellValue(d.getLastOrderDate());
                row.createCell(11).setCellValue(Boolean.TRUE.equals(d.getIsActive()) ? "Active" : "Inactive");
                row.createCell(12).setCellValue(d.getOnlineStatus());
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new CustomException("Failed to export retailers to Excel.");
        }
    }

    @Override
    public byte[] exportRetailersPdf() {
        List<RetailerSummaryDto> data = exportRetailerData();
        String[] headers = {"Retailer", "Shop", "Mobile", "City", "Tier", "Points", "Total Purchase"};
        return buildPdf("Hari Om Enterprises — Retailers", headers,
                data.stream().map(d -> new String[]{
                        d.getName(), d.getShopName(), d.getMobileNumber(), d.getCity(),
                        d.getTier(), String.valueOf(d.getRewardPoints()),
                        d.getTotalPurchaseAmount() == null ? "0" : d.getTotalPurchaseAmount().toPlainString()
                }).collect(Collectors.toList()));
    }

    @Override
    public byte[] exportOrdersExcel(Long retailerId, String search, String category, String orderStatus,
                                    String paymentStatus, String fromDate, String toDate) {
        List<OrderDto> data = exportOrderData(retailerId, search, category, orderStatus, paymentStatus, fromDate, toDate);
        String[] headers = {"Order No", "Invoice", "Date", "Product", "Qty", "Amount", "Discount", "GST", "Final",
                "Reward Pts", "Order Status", "Payment Status", "Sales Rep"};
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Orders");
            writeExcelHeader(wb, sheet, headers);
            int r = 1;
            for (OrderDto d : data) {
                Row row = sheet.createRow(r++);
                row.createCell(0).setCellValue(d.getOrderNumber());
                row.createCell(1).setCellValue(d.getInvoiceNumber());
                row.createCell(2).setCellValue(d.getOrderDate());
                row.createCell(3).setCellValue(d.getProductName());
                row.createCell(4).setCellValue(d.getTotalQuantity());
                row.createCell(5).setCellValue(d.getTotalAmount() == null ? 0 : d.getTotalAmount().doubleValue());
                row.createCell(6).setCellValue(d.getDiscount() == null ? 0 : d.getDiscount().doubleValue());
                row.createCell(7).setCellValue(d.getGst() == null ? 0 : d.getGst().doubleValue());
                row.createCell(8).setCellValue(d.getFinalAmount() == null ? 0 : d.getFinalAmount().doubleValue());
                row.createCell(9).setCellValue(d.getRewardPointsEarned());
                row.createCell(10).setCellValue(d.getStatus());
                row.createCell(11).setCellValue(d.getPaymentStatus());
                row.createCell(12).setCellValue(d.getSalesRepresentative());
            }
            for (int i = 0; i < headers.length; i++) sheet.autoSizeColumn(i);
            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new CustomException("Failed to export orders to Excel.");
        }
    }

    @Override
    public byte[] exportOrdersPdf(Long retailerId, String search, String category, String orderStatus,
                                  String paymentStatus, String fromDate, String toDate) {
        List<OrderDto> data = exportOrderData(retailerId, search, category, orderStatus, paymentStatus, fromDate, toDate);
        String[] headers = {"Order No", "Date", "Product", "Final", "Status", "Payment", "Points"};
        return buildPdf("Hari Om Enterprises — Order History", headers,
                data.stream().map(d -> new String[]{
                        d.getOrderNumber(), d.getOrderDate(), d.getProductName(),
                        d.getFinalAmount() == null ? "0" : d.getFinalAmount().toPlainString(),
                        d.getStatus(), d.getPaymentStatus(), String.valueOf(d.getRewardPointsEarned())
                }).collect(Collectors.toList()));
    }

    // ---------------- Helper methods ----------------

    private List<RetailerSummaryDto> exportRetailerData() {
        List<Retailer> retailers = retailerRepository.findAllByIsDeletedFalse();
        Map<Long, Object[]> statsMap = buildStatsMap();
        Map<Long, RewardPoints> rewardMap = new HashMap<>();
        List<Long> ids = retailers.stream().map(Retailer::getId).collect(Collectors.toList());
        if (!ids.isEmpty()) {
            rewardPointsRepository.findAllByRetailerIdIn(ids)
                    .forEach(rp -> rewardMap.put(rp.getRetailer().getId(), rp));
        }
        return retailers.stream()
                .map(r -> toSummaryDto(r, statsMap.get(r.getId()), rewardMap.get(r.getId())))
                .collect(Collectors.toList());
    }

    private List<OrderDto> exportOrderData(Long retailerId, String search, String category, String orderStatus,
                                           String paymentStatus, String fromDate, String toDate) {
        Specification<Order> spec = buildOrderSpec(retailerId, search, category, orderStatus, paymentStatus, fromDate, toDate);
        List<Order> orders = orderRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "orderDate"));
        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        Map<Long, List<OrderItem>> itemsByOrder = new HashMap<>();
        if (!orderIds.isEmpty()) {
            orderItemRepository.findByOrderIdIn(orderIds)
                    .forEach(item -> itemsByOrder.computeIfAbsent(item.getOrder().getId(), k -> new ArrayList<>()).add(item));
        }
        return orders.stream()
                .map(o -> toOrderDto(o, itemsByOrder.getOrDefault(o.getId(), List.of())))
                .collect(Collectors.toList());
    }

    private Map<Long, Object[]> buildStatsMap() {
        Map<Long, Object[]> map = new HashMap<>();
        for (Object[] row : orderRepository.getRetailerOrderStats()) {
            map.put(((Number) row[0]).longValue(), row);
        }
        return map;
    }

    private RetailerSummaryDto toSummaryDto(Retailer retailer, Object[] stats, RewardPoints rewardPoints) {
        User user = retailer.getUser();
        long totalOrders = 0;
        BigDecimal totalPurchase = BigDecimal.ZERO;
        LocalDateTime lastOrder = null;
        if (stats != null) {
            totalOrders = ((Number) stats[1]).longValue();
            totalPurchase = BigDecimal.valueOf(((Number) stats[2]).doubleValue());
            lastOrder = (LocalDateTime) stats[3];
        }
        return RetailerSummaryDto.builder()
                .id(retailer.getId())
                .name(user.getFullName())
                .shopName(retailer.getShopName())
                .companyName(user.getCompanyName())
                .mobileNumber(user.getMobileNumber())
                .email(user.getEmail())
                .city(retailer.getCity())
                .gstNumber(retailer.getGstNumber())
                .tier(retailer.getTier().name())
                .rewardPoints(rewardPoints != null ? rewardPoints.getCurrentBalance() : 0)
                .totalOrders(totalOrders)
                .totalPurchaseAmount(totalPurchase)
                .lastOrderDate(lastOrder != null ? lastOrder.toString() : null)
                .isActive(Boolean.TRUE.equals(user.getIsActive()))
                .onlineStatus(user.getStatus() != null ? user.getStatus().name() : "OFFLINE")
                .profileImageUrl(retailer.getProfileImageUrl())
                .registrationDate(retailer.getRegistrationDate() != null ? retailer.getRegistrationDate().toString() : null)
                .build();
    }

    private OrderDto toOrderDto(Order order, List<OrderItem> items) {
        OrderItem primary = items.isEmpty() ? null : items.get(0);
        return OrderDto.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .invoiceNumber(order.getInvoiceNumber())
                .orderDate(order.getOrderDate() != null ? order.getOrderDate().toString() : null)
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
                .itemCount(items.size())
                .productName(primary != null ? primary.getProductName() : order.getProductName())
                .category(primary != null ? primary.getCategory() : null)
                .brand(primary != null ? primary.getBrand() : null)
                .unit(primary != null ? primary.getUnit() : null)
                .pricePerUnit(primary != null ? primary.getPricePerUnit() : null)
                .build();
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

    private void addActivity(Retailer retailer, ActivityType type, String message) {
        activityRepository.save(RetailerActivity.builder()
                .retailer(retailer)
                .activityType(type)
                .message(message)
                .build());
    }

    private Specification<Retailer> buildRetailerSpec(String search, String tier, String city,
                                                      String activeStatus, String onlineStatus) {
        return (root, query, cb) -> {
            Join<Retailer, User> user = root.join("user");
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("isDeleted"), false));
            if (search != null && !search.isBlank()) {
                String like = "%" + search.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(user.get("fullName")), like),
                        cb.like(cb.lower(user.get("mobileNumber")), like),
                        cb.like(cb.lower(root.get("shopName")), like),
                        cb.like(cb.lower(root.get("gstNumber")), like),
                        cb.like(cb.lower(user.get("email")), like)
                ));
            }
            if (tier != null && !tier.isBlank()) {
                try {
                    predicates.add(cb.equal(root.get("tier"), Tier.valueOf(tier.trim().toUpperCase())));
                } catch (IllegalArgumentException ignored) {
                }
            }
            if (city != null && !city.isBlank()) {
                predicates.add(cb.equal(root.get("city"), city.trim()));
            }
            if (activeStatus != null && !activeStatus.isBlank()) {
                predicates.add(cb.equal(user.get("isActive"), Boolean.parseBoolean(activeStatus)));
            }
            if (onlineStatus != null && !onlineStatus.isBlank()) {
                try {
                    predicates.add(cb.equal(user.get("status"), UserStatus.valueOf(onlineStatus.trim().toUpperCase())));
                } catch (IllegalArgumentException ignored) {
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Sort buildRetailerSort(String sortBy, String sortDir) {
        String field = switch (sortBy == null || sortBy.isBlank() ? "id" : sortBy) {
            case "name" -> "user.fullName";
            case "shopName" -> "shopName";
            case "city" -> "city";
            case "tier" -> "tier";
            case "gstNumber" -> "gstNumber";
            case "registrationDate" -> "registrationDate";
            case "mobileNumber" -> "user.mobileNumber";
            default -> "id";
        };
        Sort.Direction dir = "desc".equalsIgnoreCase(sortDir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        return Sort.by(dir, field);
    }

    private Specification<Order> buildOrderSpec(Long retailerId, String search, String category, String orderStatus,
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
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Sort buildOrderSort(String sortBy, String sortDir) {
        String field = switch (sortBy == null || sortBy.isBlank() ? "orderDate" : sortBy) {
            case "orderNumber" -> "orderNumber";
            case "finalAmount" -> "finalAmount";
            case "status" -> "status";
            case "paymentStatus" -> "paymentStatus";
            case "rewardPointsEarned" -> "rewardPointsEarned";
            default -> "orderDate";
        };
        Sort.Direction dir = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }

    // ---------------- Excel/PDF helpers ----------------

    private void writeExcelHeader(Workbook wb, Sheet sheet, String[] headers) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(new org.apache.poi.xssf.usermodel.XSSFColor(new byte[]{(byte) 0x25, (byte) 0x63, (byte) 0xeb}, null));
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        Row row = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            Cell cell = row.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(style);
        }
    }

    private byte[] buildPdf(String title, String[] headers, List<String[]> rows) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document();
            PdfWriter.getInstance(document, out);
            document.open();
            document.add(new Paragraph(title, com.lowagie.text.FontFactory.getFont(
                    com.lowagie.text.FontFactory.HELVETICA_BOLD, 16, com.lowagie.text.Font.BOLD,
                    new java.awt.Color(0x25, 0x63, 0xeb))));
            document.add(new Paragraph("Generated: " + LocalDateTime.now().format(DT_FMT),
                    com.lowagie.text.FontFactory.getFont(com.lowagie.text.FontFactory.HELVETICA, 9,
                            com.lowagie.text.Font.NORMAL, java.awt.Color.GRAY)));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            table.setSpacingBefore(5);
            for (String h : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(h, com.lowagie.text.FontFactory.getFont(
                        com.lowagie.text.FontFactory.HELVETICA_BOLD, 9, com.lowagie.text.Font.BOLD,
                        java.awt.Color.WHITE)));
                cell.setBackgroundColor(new java.awt.Color(0x25, 0x63, 0xeb));
                cell.setPadding(5);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(cell);
            }
            for (String[] row : rows) {
                for (String val : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(val == null ? "" : val,
                            com.lowagie.text.FontFactory.getFont(com.lowagie.text.FontFactory.HELVETICA, 8)));
                    cell.setPadding(4);
                    table.addCell(cell);
                }
            }
            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new CustomException("Failed to export to PDF.");
        }
    }
}
