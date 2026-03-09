package controller.checkout;

import dao.PaymentDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import model.Payments;
import org.json.JSONObject;
import service.BookingService;
import service.RealtimeEventBus;

@WebServlet(name = "SePayWebhookController", urlPatterns = {"/api/payments/sepay/webhook"})
public class SePayWebhookController extends HttpServlet {

    private static final long ALLOWED_SKEW_SECONDS = 300;
    private static final Map<String, Long> EVENT_CACHE = new ConcurrentHashMap<>();

    private BookingService bookingService;
    private PaymentDAO paymentDAO;
    private String webhookSecret;

    @Override
    public void init() throws ServletException {
        this.bookingService = new BookingService();
        this.paymentDAO = new PaymentDAO();
        this.webhookSecret = resolveConfig("SEPAY_WEBHOOK_SHARED_SECRET", "sepay.webhook.sharedSecret", "");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String rawBody = request.getReader().lines().reduce("", (a, b) -> a + b);
        String signature = request.getHeader("X-Signature");
        String timestamp = request.getHeader("X-Timestamp");
        String eventId = request.getHeader("X-Idempotency-Key");

        if (!isValidSignature(rawBody, signature, timestamp)) {
            sendJson(response, HttpServletResponse.SC_UNAUTHORIZED, false, "Invalid signature");
            return;
        }

        if (eventId != null && !eventId.isBlank()) {
            if (isDuplicateEvent(eventId)) {
                sendJson(response, HttpServletResponse.SC_OK, true, "Event already processed");
                return;
            }
            EVENT_CACHE.put(eventId, System.currentTimeMillis());
        }

        JSONObject payload = new JSONObject(rawBody);
        String transferReference = payload.optString("transferReference", "");
        String status = payload.optString("status", "");
        BigDecimal paidAmount = payload.has("paidAmount")
                ? payload.optBigDecimal("paidAmount", null)
                : null;

        if (transferReference.isBlank() || status.isBlank()) {
            sendJson(response, HttpServletResponse.SC_BAD_REQUEST, false, "Missing transferReference or status");
            return;
        }

        boolean updated;
        switch (status.toUpperCase()) {
            case "SUCCESS":
            case "PAID":
                updated = bookingService.finalizePaymentByTransferReference(transferReference, paidAmount);
                break;
            case "FAILED":
            case "ERROR":
            case "CANCELLED":
                updated = bookingService.markPaymentFailedByReference(transferReference);
                break;
            case "EXPIRED":
                updated = bookingService.expirePendingPayment(transferReference);
                break;
            default:
                sendJson(response, HttpServletResponse.SC_BAD_REQUEST, false, "Unsupported status");
                return;
        }

        if (!updated) {
            sendJson(response, HttpServletResponse.SC_BAD_REQUEST, false, "Unable to update payment state");
            return;
        }

        publishInvoiceCompletedEvent(transferReference);

        sendJson(response, HttpServletResponse.SC_OK, true, "Webhook processed");
    }

    private void publishInvoiceCompletedEvent(String transferReference) {
        if (transferReference == null || transferReference.isBlank()) {
            return;
        }

        Payments payment = paymentDAO.findByTransferReference(transferReference);
        if (payment == null || payment.getOrderId() == null || payment.getOrderId().getOrderId() == null) {
            return;
        }

        String paymentStatus = payment.getPaymentStatus();
        if (!"COMPLETED".equalsIgnoreCase(paymentStatus)) {
            return;
        }

        Integer orderId = payment.getOrderId().getOrderId();
        JSONObject payload = new JSONObject()
                .put("orderId", orderId)
                .put("paymentStatus", paymentStatus)
                .put("transferReference", transferReference);

        RealtimeEventBus.broadcast("invoice-" + orderId, "changed", payload.toString());
    }

    private boolean isDuplicateEvent(String eventId) {
        long now = System.currentTimeMillis();
        EVENT_CACHE.entrySet().removeIf(entry -> now - entry.getValue() > 20L * 60L * 1000L);
        return EVENT_CACHE.containsKey(eventId);
    }

    private boolean isValidSignature(String body, String signature, String timestamp) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            return false;
        }
        if (signature == null || signature.isBlank() || timestamp == null || timestamp.isBlank()) {
            return false;
        }

        long epochSeconds;
        try {
            epochSeconds = Long.parseLong(timestamp);
        } catch (NumberFormatException ex) {
            return false;
        }

        long nowSeconds = Instant.now().getEpochSecond();
        if (Math.abs(nowSeconds - epochSeconds) > ALLOWED_SKEW_SECONDS) {
            return false;
        }

        String dataToSign = timestamp + "." + body;
        String expected = hmacSha256Hex(dataToSign, webhookSecret);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    private String hmacSha256Hex(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : digest) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to compute HMAC", ex);
        }
    }

    private void sendJson(HttpServletResponse response, int statusCode, boolean success, String message) throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json;charset=UTF-8");

        JSONObject json = new JSONObject();
        json.put("success", success);
        json.put("message", message);

        response.getWriter().write(json.toString());
    }

    private String resolveConfig(String envKey, String systemPropertyKey, String defaultValue) {
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return envValue;
        }

        String propertyValue = System.getProperty(systemPropertyKey);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue;
        }

        return defaultValue;
    }
}
