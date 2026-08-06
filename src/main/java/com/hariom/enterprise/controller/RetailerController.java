package com.hariom.enterprise.controller;

import com.hariom.enterprise.dto.*;
import com.hariom.enterprise.entity.ActivityType;
import com.hariom.enterprise.entity.Retailer;
import com.hariom.enterprise.entity.RewardTransactionType;
import com.hariom.enterprise.entity.Tier;
import com.hariom.enterprise.exception.CustomException;
import com.hariom.enterprise.security.UserDetailsImpl;
import com.hariom.enterprise.service.AuditLogService;
import com.hariom.enterprise.service.RetailerService;
import com.hariom.enterprise.service.RewardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/retailers")
@PreAuthorize("hasRole('ADMIN')")
public class RetailerController {

    @Autowired
    private RetailerService retailerService;

    @Autowired
    private RewardService rewardService;

    @Autowired
    private AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<PageResponse<RetailerSummaryDto>> getRetailers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String tier,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String activeStatus,
            @RequestParam(required = false) String onlineStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        return ResponseEntity.ok(retailerService.getAllRetailers(search, tier, city, activeStatus, onlineStatus,
                page, size, sortBy, sortDir));
    }

    @GetMapping("/cities")
    public ResponseEntity<List<String>> getCities() {
        return ResponseEntity.ok(retailerService.getCities());
    }

    @PostMapping
    public ResponseEntity<ApiResponse> createRetailer(@Valid @RequestBody CreateRetailerRequest request,
                                                      @AuthenticationPrincipal UserDetailsImpl admin,
                                                      HttpServletRequest httpRequest) {
        RetailerDetailDto dto = retailerService.createRetailer(request);
        auditLogService.log(admin.getId(), admin.getFullName(), "ADD_RETAILER", dto.getId(), dto.getName(),
                "Admin created retailer '" + dto.getName() + "' (shop: " + dto.getShopName() + ").",
                clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Retailer created successfully."));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RetailerDetailDto> getRetailerDetail(@PathVariable Long id) {
        return ResponseEntity.ok(retailerService.getRetailerDetail(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RetailerDetailDto> updateRetailer(@PathVariable Long id,
                                                            @Valid @RequestBody UpdateRetailerRequest request,
                                                            @AuthenticationPrincipal UserDetailsImpl admin,
                                                            HttpServletRequest httpRequest) {
        RetailerDetailDto dto = retailerService.updateRetailer(id, request);
        auditLogService.log(admin.getId(), admin.getFullName(), "UPDATE_RETAILER", id, dto.getName(),
                "Admin updated retailer '" + dto.getName() + "' profile.", clientIp(httpRequest));
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse> deleteRetailer(@PathVariable Long id,
                                                      @AuthenticationPrincipal UserDetailsImpl admin,
                                                      HttpServletRequest httpRequest) {
        RetailerDetailDto dto = retailerService.getRetailerDetail(id);
        retailerService.deleteRetailer(id);
        auditLogService.log(admin.getId(), admin.getFullName(), "DELETE_RETAILER", id, dto.getName(),
                "Admin deleted retailer '" + dto.getName() + "' (soft delete).", clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Retailer deleted successfully."));
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateRetailerStatus(@PathVariable Long id,
                                                            @Valid @RequestBody UpdateUserStatusRequest request,
                                                            @AuthenticationPrincipal UserDetailsImpl admin,
                                                            HttpServletRequest httpRequest) {
        RetailerDetailDto dto = retailerService.getRetailerDetail(id);
        retailerService.updateRetailerStatus(id, request.getIsActive());
        auditLogService.log(admin.getId(), admin.getFullName(), "STATUS_CHANGE", id, dto.getName(),
                "Admin " + (Boolean.TRUE.equals(request.getIsActive()) ? "activated" : "deactivated")
                        + " retailer '" + dto.getName() + "'.", clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Retailer status updated successfully."));
    }

    @PutMapping("/{id}/tier")
    public ResponseEntity<ApiResponse> changeTier(@PathVariable Long id, @Valid @RequestBody UpdateTierRequest request,
                                                  @AuthenticationPrincipal UserDetailsImpl admin,
                                                  HttpServletRequest httpRequest) {
        try {
            Tier tier = Tier.valueOf(request.getTier().toUpperCase());
            Retailer retailer = retailerService.getRetailer(id);
            Tier previous = retailer.getTier();
            rewardService.changeTier(retailer, tier, request.getReason(), retailerService.getTotalPurchase(id));
            auditLogService.log(admin.getId(), admin.getFullName(), "TIER_CHANGE", id, retailer.getUser().getFullName(),
                    "Admin changed tier of '" + retailer.getUser().getFullName() + "' from " + previous.name()
                            + " to " + tier.name() + ".", clientIp(httpRequest));
            return ResponseEntity.ok(new ApiResponse(true, "Tier updated to " + tier.name() + "."));
        } catch (IllegalArgumentException e) {
            throw new CustomException("Invalid tier. Allowed tiers: BRONZE, SILVER, GOLD, PLATINUM, DIAMOND");
        }
    }

    @PostMapping("/{id}/rewards/bonus")
    public ResponseEntity<ApiResponse> addBonusPoints(@PathVariable Long id,
                                                      @Valid @RequestBody RewardAdjustmentRequest request,
                                                      @AuthenticationPrincipal UserDetailsImpl admin,
                                                      HttpServletRequest httpRequest) {
        Retailer retailer = retailerService.getRetailer(id);
        String remarks = request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks() : "Bonus points added by Admin.";
        rewardService.addPoints(retailer, RewardTransactionType.BONUS, request.getPoints(), remarks, admin.getFullName());
        retailerService.recordActivity(retailer.getId(), ActivityType.REWARD_BONUS, remarks);
        auditLogService.log(admin.getId(), admin.getFullName(), "ADD_POINTS", id, retailer.getUser().getFullName(),
                "Admin added " + request.getPoints() + " points to '" + retailer.getUser().getFullName() + "'. "
                        + remarks, clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, request.getPoints() + " bonus points added."));
    }

    @PostMapping("/{id}/rewards/deduct")
    public ResponseEntity<ApiResponse> deductPoints(@PathVariable Long id,
                                                    @Valid @RequestBody RewardAdjustmentRequest request,
                                                    @AuthenticationPrincipal UserDetailsImpl admin,
                                                    HttpServletRequest httpRequest) {
        Retailer retailer = retailerService.getRetailer(id);
        String remarks = request.getRemarks() != null && !request.getRemarks().isBlank()
                ? request.getRemarks() : "Points deducted by Admin.";
        rewardService.deductPoints(retailer, request.getPoints(), remarks, admin.getFullName());
        retailerService.recordActivity(retailer.getId(), ActivityType.REWARD_DEDUCT, remarks);
        auditLogService.log(admin.getId(), admin.getFullName(), "DEDUCT_POINTS", id, retailer.getUser().getFullName(),
                "Admin deducted " + request.getPoints() + " points from '" + retailer.getUser().getFullName() + "'. "
                        + remarks, clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, request.getPoints() + " points deducted."));
    }

    @PostMapping("/{id}/reward-points")
    public ResponseEntity<ApiResponse> adjustRewardPoints(@PathVariable Long id,
                                                          @Valid @RequestBody RewardPointRequest request,
                                                          @AuthenticationPrincipal UserDetailsImpl admin,
                                                          HttpServletRequest httpRequest) {
        Retailer retailer = retailerService.getRetailer(id);
        String reason = request.getReason() != null && !request.getReason().isBlank()
                ? request.getReason() : ("Points " + request.getType() + "ed by Admin.");
        rewardService.adjustPoints(retailer, request.getType(), request.getPoints(), reason, admin.getFullName());
        String action = "ADD".equalsIgnoreCase(request.getType()) ? "ADD_POINTS" : "DEDUCT_POINTS";
        String verb = "ADD".equalsIgnoreCase(request.getType()) ? "added" : "deducted";
        retailerService.recordActivity(retailer.getId(),
                "ADD".equalsIgnoreCase(request.getType()) ? ActivityType.REWARD_BONUS : ActivityType.REWARD_DEDUCT,
                reason);
        auditLogService.log(admin.getId(), admin.getFullName(), action, id, retailer.getUser().getFullName(),
                "Admin " + verb + " " + request.getPoints() + " points to/from '" + retailer.getUser().getFullName()
                        + "'. " + reason, clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, request.getPoints() + " points "
                + ("ADD".equalsIgnoreCase(request.getType()) ? "added" : "deducted") + "."));
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(@PathVariable Long id,
                                                     @Valid @RequestBody ResetPasswordRequest request,
                                                     @AuthenticationPrincipal UserDetailsImpl admin,
                                                     HttpServletRequest httpRequest) {
        Retailer retailer = retailerService.getRetailer(id);
        retailerService.resetPassword(id, request.getNewPassword());
        auditLogService.log(admin.getId(), admin.getFullName(), "RESET_PASSWORD", id, retailer.getUser().getFullName(),
                "Admin reset password of '" + retailer.getUser().getFullName() + "'.", clientIp(httpRequest));
        return ResponseEntity.ok(new ApiResponse(true, "Password reset successfully."));
    }

    @GetMapping("/{id}/orders")
    public ResponseEntity<PageResponse<OrderDto>> getRetailerOrders(
            @PathVariable Long id,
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
        return ResponseEntity.ok(retailerService.getRetailerOrders(id, search, category, orderStatus, paymentStatus,
                fromDate, toDate, page, size, sortBy, sortDir));
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderDetailDto> getOrderDetail(@PathVariable Long orderId) {
        return ResponseEntity.ok(retailerService.getOrderDetail(orderId));
    }

    @GetMapping("/{id}/reward-history")
    public ResponseEntity<List<RewardTransactionDto>> getRewardHistory(@PathVariable Long id) {
        return ResponseEntity.ok(rewardService.getRewardHistory(id));
    }

    @GetMapping("/{id}/tier-history")
    public ResponseEntity<List<TierHistoryDto>> getTierHistory(@PathVariable Long id) {
        return ResponseEntity.ok(rewardService.getTierHistory(id));
    }

    @GetMapping("/{id}/analytics")
    public ResponseEntity<AnalyticsDto> getAnalytics(@PathVariable Long id) {
        return ResponseEntity.ok(retailerService.getAnalytics(id));
    }

    @GetMapping("/{id}/timeline")
    public ResponseEntity<List<TimelineDto>> getTimeline(@PathVariable Long id) {
        return ResponseEntity.ok(retailerService.getTimeline(id));
    }

    @GetMapping("/{id}/login-history")
    public ResponseEntity<List<RetailerLoginDto>> getLoginHistory(@PathVariable Long id) {
        return ResponseEntity.ok(retailerService.getLoginHistory(id));
    }

    @GetMapping(value = "/export/excel", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> exportRetailersExcel() {
        return exportResponse(retailerService.exportRetailersExcel(), "retailers.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping(value = "/export/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportRetailersPdf() {
        return exportResponse(retailerService.exportRetailersPdf(), "retailers.pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    @GetMapping(value = "/{id}/orders/export/excel", produces = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<byte[]> exportOrdersExcel(@PathVariable Long id,
                                                    @RequestParam(required = false) String search,
                                                    @RequestParam(required = false) String category,
                                                    @RequestParam(required = false) String orderStatus,
                                                    @RequestParam(required = false) String paymentStatus,
                                                    @RequestParam(required = false) String fromDate,
                                                    @RequestParam(required = false) String toDate) {
        return exportResponse(retailerService.exportOrdersExcel(id, search, category, orderStatus, paymentStatus, fromDate, toDate),
                "orders.xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    }

    @GetMapping(value = "/{id}/orders/export/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> exportOrdersPdf(@PathVariable Long id,
                                                  @RequestParam(required = false) String search,
                                                  @RequestParam(required = false) String category,
                                                  @RequestParam(required = false) String orderStatus,
                                                  @RequestParam(required = false) String paymentStatus,
                                                  @RequestParam(required = false) String fromDate,
                                                  @RequestParam(required = false) String toDate) {
        return exportResponse(retailerService.exportOrdersPdf(id, search, category, orderStatus, paymentStatus, fromDate, toDate),
                "orders.pdf", MediaType.APPLICATION_PDF_VALUE);
    }

    private ResponseEntity<byte[]> exportResponse(byte[] data, String filename, String contentType) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
                .contentType(MediaType.parseMediaType(contentType))
                .body(data);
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
