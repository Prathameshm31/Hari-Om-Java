package com.hariom.enterprise.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.hariom.enterprise.entity.Order;
import com.hariom.enterprise.entity.OrderItem;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final String BRAND = "Hari Om Enterprises";

    // Brand symbol embedded as a real inline attachment (cid:) in sendHtml so it
    // renders reliably across Gmail, Outlook, mobile and desktop clients. Every
    // other sender strips data:-URI images, which is why the base64 approach was
    // unreliable. Falls back to a text wordmark when the image is unavailable.
    private static final boolean HAS_LOGO = logoExists();

    private static boolean logoExists() {
        try {
            return new ClassPathResource("logo-email.png").exists();
        } catch (Exception e) {
            return false;
        }
    }

    @Autowired
    private JavaMailSender mailSender;

    @Value("${app.admin.email}")
    private String adminEmail;

    // Optional frontend base URL used for CTA buttons in emails. When blank, no
    // CTA button is rendered (keeps links valid and non-broken).
    @Value("${app.frontend.url:}")
    private String frontendUrl;

    // ---------------------------------------------------------------------
    // Internal rendering helpers
    // ---------------------------------------------------------------------

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String renderValue(String label, String value) {
        return "<tr>"
                + "<td style=\"padding:10px 16px;border-bottom:1px solid #eef2f7;\">"
                + "<span style=\"font-size:12px;color:#64748b;letter-spacing:0.02em;text-transform:uppercase;\">"
                + escape(label) + "</span></td>"
                + "<td style=\"padding:10px 16px;border-bottom:1px solid #eef2f7;text-align:right;\">"
                + "<span style=\"font-size:15px;color:#0f172a;font-weight:600;\">" + escape(value) + "</span></td>"
                + "</tr>";
    }

    private String renderInfoCard(String title, String icon, String rowsHtml) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#ffffff;border:1px solid #eef2f7;border-radius:14px;margin:0 0 24px;"
                + "box-shadow:0 1px 2px rgba(15,23,42,0.05);border-collapse:separate;overflow:hidden;\">"
                + "<tr><td style=\"padding:14px 16px;background:#f8fafc;border-bottom:1px solid #eef2f7;\">"
                + "<span style=\"font-size:13px;color:#0f172a;font-weight:700;letter-spacing:0.03em;\">"
                + (icon != null && !icon.isEmpty() ? icon + "&nbsp;&nbsp;" : "")
                + escape(title) + "</span></td></tr>"
                + "<tr><td style=\"padding:4px 16px;\"><table role=\"presentation\" width=\"100%\" "
                + "cellpadding=\"0\" cellspacing=\"0\">" + rowsHtml + "</table></td></tr>"
                + "</table>";
    }

    private String renderCta(String label, String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:0 0 8px;\">"
                + "<tr><td align=\"center\" style=\"padding:8px;\">"
                + "<a href=\"" + escape(url) + "\" target=\"_blank\" "
                + "style=\"display:inline-block;background:#2563eb;color:#ffffff;text-decoration:none;"
                + "font-size:15px;font-weight:700;padding:14px 32px;border-radius:10px;"
                + "border:1px solid #1d4ed8;box-shadow:0 2px 6px rgba(37,99,235,0.3);\">"
                + escape(label) + "</a></td></tr></table>";
    }

    private String money(BigDecimal value) {
        if (value == null) {
            return "₹0.00";
        }
        return "₹" + value.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    private String renderOrderItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#ffffff;border:1px solid #eef2f7;border-radius:14px;margin:0 0 24px;"
                + "box-shadow:0 1px 2px rgba(15,23,42,0.05);border-collapse:separate;overflow:hidden;\">");
        sb.append("<tr><td style=\"padding:14px 16px;background:#f8fafc;border-bottom:1px solid #eef2f7;\">"
                + "<span style=\"font-size:13px;color:#0f172a;font-weight:700;letter-spacing:0.03em;\">"
                + "\uD83D\uDECD\uFE0F&nbsp;&nbsp;Ordered Products</span></td></tr>");
        sb.append("<tr><td style=\"padding:0 16px;\"><table role=\"presentation\" width=\"100%\" "
                + "cellpadding=\"0\" cellspacing=\"0\">");
        sb.append("<tr>");
        sb.append("<td style=\"padding:10px 8px;border-bottom:1px solid #eef2f7;\">"
                + "<span style=\"font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.04em;\">"
                + "Product</span></td>");
        sb.append("<td style=\"padding:10px 8px;border-bottom:1px solid #eef2f7;text-align:center;\">"
                + "<span style=\"font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.04em;\">"
                + "Qty</span></td>");
        sb.append("<td style=\"padding:10px 8px;border-bottom:1px solid #eef2f7;text-align:right;\">"
                + "<span style=\"font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.04em;\">"
                + "Unit Price</span></td>");
        sb.append("<td style=\"padding:10px 8px;border-bottom:1px solid #eef2f7;text-align:right;\">"
                + "<span style=\"font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.04em;\">"
                + "Total</span></td>");
        sb.append("</tr>");
        for (OrderItem item : items) {
            String name = item.getProductName() != null ? item.getProductName() : "Product";
            String unit = item.getUnit() != null ? item.getUnit() : "";
            int qty = item.getQuantity() != null ? item.getQuantity() : 0;
            sb.append("<tr>");
            sb.append("<td style=\"padding:12px 8px;border-bottom:1px solid #f1f5f9;\">"
                    + "<span style=\"font-size:14px;color:#0f172a;font-weight:600;\">")
                    .append(escape(name)).append("</span>");
            if (!unit.isEmpty()) {
                sb.append("<span style=\"display:block;font-size:12px;color:#94a3b8;\">Per ")
                        .append(escape(unit)).append("</span>");
            }
            sb.append("</td>");
            sb.append("<td style=\"padding:12px 8px;border-bottom:1px solid #f1f5f9;text-align:center;\">"
                    + "<span style=\"font-size:14px;color:#475569;\">").append(qty).append("</span></td>");
            sb.append("<td style=\"padding:12px 8px;border-bottom:1px solid #f1f5f9;text-align:right;\">"
                    + "<span style=\"font-size:14px;color:#475569;\">")
                    .append(money(item.getPricePerUnit())).append("</span></td>");
            sb.append("<td style=\"padding:12px 8px;border-bottom:1px solid #f1f5f9;text-align:right;\">"
                    + "<span style=\"font-size:14px;color:#0f172a;font-weight:600;\">")
                    .append(money(item.getTotalAmount())).append("</span></td>");
            sb.append("</tr>");
        }
        sb.append("</table></td></tr></table>");
        return sb.toString();
    }

    private String renderTotals(BigDecimal amount, BigDecimal discount, BigDecimal gst, BigDecimal finalAmount) {
        String rows = renderValue("Subtotal", money(amount))
                + renderValue("GST", money(gst))
                + renderValue("Discount", money(discount))
                + renderValue("Total Amount", money(finalAmount));
        return renderInfoCard("\uD83D\uDCB0 Order Summary", "\uD83D\uDCB0", rows);
    }

    private String formatDateTime(java.time.LocalDateTime value) {
        if (value == null) {
            return "-";
        }
        return value.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
    }

    private String renderShell(
            String title,
            String greetingName,
            String intro,
            String bodyHtml,
            String ctaLabel,
            String ctaUrl,
            String footerNote) {

        String greeting = (greetingName != null && !greetingName.isBlank())
                ? "Hello " + escape(greetingName) + ","
                : "Hello,";

        String cta = renderCta(ctaLabel, ctaUrl);
        String footer = (footerNote != null && !footerNote.isBlank()) ? footerNote
                : "Thank you for choosing " + BRAND + ".";

        return "<!DOCTYPE html>"
                + "<html lang=\"en\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">"
                + "<meta http-equiv=\"X-UA-Compatible\" content=\"IE=edge\">"
                + "<title>" + escape(title) + "</title></head>"
                + "<body style=\"margin:0;padding:0;background-color:#f4f6fb;word-spacing:normal;\">"
                + "<div style=\"display:none;max-height:0;overflow:hidden;opacity:0;\">"
                + escape(escape(intro)) + "&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;"
                + "&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;</div>"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background-color:#f4f6fb;padding:24px 0;\">"
                + "<tr><td align=\"center\">"
                + "<table role=\"presentation\" width=\"600\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"max-width:600px;width:100%;background-color:#ffffff;border-radius:16px;"
                + "box-shadow:0 8px 30px rgba(15,23,42,0.08);overflow:hidden;font-family:-apple-system,"
                + "BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;\">"

                // Header / brand
                + "<tr><td style=\"background:#ffffff;padding:24px 32px 20px;border-bottom:1px solid #eef2f7;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">"
                + "<tr><td align=\"center\">"
                + (HAS_LOGO
                        ? "<img src=\"cid:logo\" alt=\"" + BRAND + "\" width=\"440\" "
                                + "style=\"display:block;max-width:440px;width:100%;height:auto;border:0;\">"
                        : "<span style=\"font-size:20px;font-weight:800;color:#2563eb;\">Hari Om "
                                + "<span style=\"color:#f97316;\">Enterprises</span></span>")
                + "</td></tr></table></td></tr>"
                + "<tr><td style=\"background:linear-gradient(90deg,#2563eb 0%,#f97316 100%);height:5px;"
                + "font-size:0;line-height:0;\">&nbsp;</td></tr>"

                // Body
                + "<tr><td style=\"padding:32px 32px 8px;\">"
                + "<div style=\"font-size:15px;color:#475569;line-height:1.6;margin-bottom:4px;\">" + greeting + "</div>"
                + "<h1 style=\"margin:6px 0 12px;font-size:22px;font-weight:700;color:#0f172a;line-height:1.25;\">"
                + escape(title) + "</h1>"
                + "<p style=\"margin:0 0 22px;font-size:15px;color:#64748b;line-height:1.65;\">" + intro + "</p>"
                + "</td></tr>"

                // Dynamic content
                + "<tr><td style=\"padding:0 32px;\">" + bodyHtml
                + (cta.isEmpty() ? "" : cta)
                + "</td></tr>"

                // Divider + footer
                + "<tr><td style=\"padding:24px 32px 32px;\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">"
                + "<tr><td style=\"border-top:1px solid #eef2f7;padding:20px 0 0;font-size:14px;color:#64748b;"
                + "line-height:1.6;\">" + footer + "</td></tr>"
                + "<tr><td style=\"padding-top:14px;font-size:13px;color:#94a3b8;line-height:1.5;\">"
                + "Need help? Contact our team at <a href=\"mailto:" + escape(adminEmail) + "\" "
                + "style=\"color:#2563eb;text-decoration:none;\">" + escape(adminEmail) + "</a></td></tr>"
                + "<tr><td style=\"padding-top:14px;font-size:12px;color:#94a3b8;\">"
                + "&copy; " + java.time.Year.now().getValue() + " " + BRAND + ". All rights reserved.</td></tr>"
                + "</table></td></tr>"
                + "</table>"
                + "</td></tr></table></body></html>";
    }

    private void sendHtml(String to, String subject, String html) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setTo(to);
            helper.setFrom(adminEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            if (HAS_LOGO) {
                helper.addInline("logo", new ClassPathResource("logo-email.png"));
            }
            mailSender.send(message);
        } catch (Exception e) {
            throw new RuntimeException("Failed to send email to " + to, e);
        }
    }

    // ---------------------------------------------------------------------
    // Public email methods
    // ---------------------------------------------------------------------

    public void sendRegistrationApprovalOtp(String fullName, String email, String mobileNumber, String otp) {
        String subject = "New User Registration Approval Request";

        String rows = renderValue("User Name", fullName)
                + renderValue("Email", email)
                + renderValue("Mobile Number", mobileNumber);

        String bodyHtml = renderInfoCard("\uD83D\uDC64 New Registrant Details", "\uD83D\uDC64", rows)
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#fff7ed;border:2px dashed #f97316;border-radius:14px;padding:0;\">"
                + "<tr><td align=\"center\" style=\"padding:18px;\">"
                + "<div style=\"font-size:12px;color:#c2410c;letter-spacing:0.08em;text-transform:uppercase;"
                + "font-weight:700;margin-bottom:8px;\">\uD83D\uDD12 Approval OTP</div>"
                + "<div style=\"font-size:30px;font-weight:800;color:#c2410c;letter-spacing:0.25em;\">"
                + escape(otp) + "</div>"
                + "<div style=\"margin-top:10px;font-size:12px;color:#9a3412;\">This OTP is valid for <b>5 minutes</b> "
                + "and is for internal admin approval only.</div>"
                + "</td></tr></table>";

        String html = renderShell(
                subject,
                null,
                "A new user has requested to register on " + BRAND + ". Please review the registration "
                        + "and enter the following OTP in the application to approve or reject the request.",
                bodyHtml,
                null,
                null,
                "Please review and approve this registration at your earliest convenience.");

        sendHtml(adminEmail, subject, html);
    }

    public void sendForgotPasswordOtp(String fullName, String email, String otp) {
        String subject = "Reset Your Password";

        String bodyHtml = "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#fff7ed;border:2px dashed #f97316;border-radius:14px;\">"
                + "<tr><td align=\"center\" style=\"padding:18px;\">"
                + "<div style=\"font-size:12px;color:#c2410c;letter-spacing:0.08em;text-transform:uppercase;"
                + "font-weight:700;margin-bottom:8px;\">\uD83D\uDD12 Reset Password OTP</div>"
                + "<div style=\"font-size:30px;font-weight:800;color:#c2410c;letter-spacing:0.25em;\">"
                + escape(otp) + "</div>"
                + "<div style=\"margin-top:10px;font-size:12px;color:#9a3412;\">This OTP is valid for <b>5 minutes</b>. "
                + "Never share this OTP with anyone.</div>"
                + "</td></tr></table>"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#f1f5f9;border:1px solid #e2e8f0;border-radius:14px;\">"
                + "<tr><td style=\"padding:14px 18px;font-size:13px;color:#475569;line-height:1.6;\">"
                + "If you did not request a password reset on " + BRAND + ", you can safely ignore this email. "
                + "Your current password will remain unchanged until you enter the OTP and set a new one."
                + "</td></tr></table>";

        String html = renderShell(
                subject,
                fullName,
                "We received a request to reset the password for your account. Use the OTP below to verify "
                        + "your identity and choose a new password.",
                bodyHtml,
                null,
                null,
                "This OTP is valid for 5 minutes and can only be used once.");

        sendHtml(email, subject, html);
    }

    public void sendOrderApprovedEmail(String retailerName, String email, Order order) {
        String subject = "Your Order Has Been Approved";

        String rows = renderValue("Order Number", order.getOrderNumber())
                + renderValue("Order Date", formatDateTime(order.getOrderDate()))
                + renderValue("Total Quantity",
                        String.valueOf(order.getTotalQuantity() == null ? 0 : order.getTotalQuantity()))
                + renderValue("Status", "\u2705 APPROVED");

        String bodyHtml = renderInfoCard("\uD83D\uDCE6 Order Confirmation", "\uD83D\uDCE6", rows)
                + renderOrderItems(order.getItems())
                + renderTotals(order.getAmount(), order.getDiscount(), order.getGst(), order.getFinalAmount())
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#ecfdf5;border:1px solid #a7f3d0;border-radius:14px;\">"
                + "<tr><td style=\"padding:16px 18px;font-size:14px;color:#065f46;line-height:1.6;\">"
                + "Great news! Your order has been <b>approved</b>. Our team will contact you shortly "
                + "regarding delivery. Thank you for choosing " + BRAND + "."
                + "</td></tr></table>";

        String html = renderShell(
                subject,
                retailerName,
                "Your order has been approved successfully. Here are the details of your order.",
                bodyHtml,
                "View Orders",
                frontendUrl,
                "Thank you for choosing " + BRAND + ". We look forward to serving you.");

        sendHtml(email, subject, html);
    }

    public void sendOrderRejectedEmail(String retailerName, String email, String orderNumber, String reason) {
        String subject = "Your Order Has Been Rejected";

        String rows = renderValue("Order Number", orderNumber)
                + renderValue("Status", "\u274C REJECTED")
                + renderValue("Reason", (reason == null || reason.isBlank()) ? "Not specified" : reason);

        String bodyHtml = renderInfoCard("\uD83D\uDCE6 Order Status", "\uD83D\uDCE6", rows)
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#fef2f2;border:1px solid #fecaca;border-radius:14px;\">"
                + "<tr><td style=\"padding:16px 18px;font-size:14px;color:#991b1b;line-height:1.6;\">"
                + "Unfortunately, your order could not be approved. If you need more information or wish "
                + "to discuss this further, please contact our support team — we are happy to help."
                + "</td></tr></table>";

        String html = renderShell(
                subject,
                retailerName,
                "We are sorry to inform you that your order could not be approved. Please review the "
                        + "details below.",
                bodyHtml,
                "Contact Support",
                null,
                "If you believe this is an error, please reach out to our team.");

        sendHtml(email, subject, html);
    }

    private String number(BigDecimal value) {
        if (value == null) {
            return "-";
        }
        return value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }

    private String percent(BigDecimal value) {
        return number(value) + "%";
    }

    private String renderGrandTotal(String label, String value) {
        return "<tr>"
                + "<td style=\"padding:14px 16px;background:#f1f5f9;\">"
                + "<span style=\"font-size:13px;color:#0f172a;font-weight:700;letter-spacing:0.02em;"
                + "text-transform:uppercase;\">" + escape(label) + "</span></td>"
                + "<td style=\"padding:14px 16px;background:#f1f5f9;text-align:right;\">"
                + "<span style=\"font-size:17px;color:#2563eb;font-weight:800;\">" + escape(value) + "</span></td>"
                + "</tr>";
    }

    private String renderDetailedOrderItems(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:#ffffff;border:1px solid #eef2f7;border-radius:14px;margin:0 0 24px;"
                + "box-shadow:0 1px 2px rgba(15,23,42,0.05);border-collapse:separate;overflow:hidden;\">");
        sb.append("<tr><td style=\"padding:14px 16px;background:#f8fafc;border-bottom:1px solid #eef2f7;\">"
                + "<span style=\"font-size:13px;color:#0f172a;font-weight:700;letter-spacing:0.03em;\">"
                + "Ordered Products</span></td></tr>");
        sb.append("<tr><td style=\"padding:0 16px;\"><table role=\"presentation\" width=\"100%\" "
                + "cellpadding=\"0\" cellspacing=\"0\">");
        String[] headers = {"Product", "Brand", "Category", "Quantity", "Unit", "Unit Price", "GST", "Total"};
        sb.append("<tr>");
        for (String h : headers) {
            String align = "text-align:left;";
            if (h.equals("Quantity") || h.equals("Unit")) {
                align = "text-align:center;";
            } else if (h.equals("Unit Price") || h.equals("GST") || h.equals("Total")) {
                align = "text-align:right;";
            }
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #eef2f7;" + align + "\">"
                    + "<span style=\"font-size:11px;color:#64748b;text-transform:uppercase;letter-spacing:0.04em;\">"
                    + h + "</span></td>");
        }
        sb.append("</tr>");
        for (OrderItem item : items) {
            sb.append("<tr>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;\">"
                    + "<span style=\"font-size:13px;color:#0f172a;font-weight:600;\">"
                    + escape(item.getProductName()) + "</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(escape(item.getBrand())).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(escape(item.getCategory())).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;text-align:center;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(item.getQuantity() == null ? 0 : item.getQuantity()).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;text-align:center;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(escape(item.getUnit())).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;text-align:right;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(money(item.getPricePerUnit())).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;text-align:right;\">"
                    + "<span style=\"font-size:13px;color:#475569;\">")
                    .append(percent(item.getGst())).append("</span></td>");
            sb.append("<td style=\"padding:10px 6px;border-bottom:1px solid #f1f5f9;text-align:right;\">"
                    + "<span style=\"font-size:13px;color:#0f172a;font-weight:700;\">")
                    .append(money(item.getTotalAmount())).append("</span></td>");
            sb.append("</tr>");
        }
        sb.append("</table></td></tr></table>");
        return sb.toString();
    }

    private String buildAppUrl(String path) {
        if (frontendUrl == null || frontendUrl.isBlank()) {
            return "";
        }
        String base = frontendUrl;
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + (path.startsWith("/") ? path : "/" + path);
    }

    public void sendNewOrderAdminEmail(Order order, String customerEmail, String customerMobile) {
        String subject = "New Order Received – " + order.getOrderNumber();

        String orderRows = renderValue("Order ID", order.getOrderNumber())
                + renderValue("Order Date", formatDateTime(order.getOrderDate()))
                + renderValue("Status", order.getStatus())
                + renderValue("Payment Status", order.getPaymentStatus())
                + renderValue("Payment Method", order.getPaymentMethod());

        String customerRows = renderValue("Customer Name", order.getCustomerName())
                + renderValue("Customer Email", customerEmail)
                + renderValue("Customer Mobile", customerMobile);
        if (order.getDeliveryAddress() != null && !order.getDeliveryAddress().isBlank()) {
            customerRows += renderValue("Delivery Address", order.getDeliveryAddress());
        }

        String summaryRows = renderValue("Subtotal", money(order.getAmount()))
                + renderValue("GST / Tax", money(order.getGst()))
                + renderValue("Delivery / Shipping Charges", "N/A");
        if (order.getDiscount() != null && order.getDiscount().compareTo(BigDecimal.ZERO) != 0) {
            summaryRows += renderValue("Discount", money(order.getDiscount()));
        }
        summaryRows += renderGrandTotal("Grand Total", money(order.getFinalAmount()));

        String bodyHtml = renderInfoCard("Order Details", "", orderRows)
                + renderInfoCard("Customer Details", "", customerRows)
                + renderDetailedOrderItems(order.getItems())
                + renderInfoCard("Order Summary", "", summaryRows);

        String html = renderShell(
                subject,
                null,
                "A new order has just been placed on " + BRAND + ". Please review the details below and "
                        + "take the required action.",
                bodyHtml,
                "View Order",
                buildAppUrl("/order-requests/" + order.getId()),
                "Please review and process this order at your earliest convenience.");

        sendHtml(adminEmail, subject, html);
    }
}