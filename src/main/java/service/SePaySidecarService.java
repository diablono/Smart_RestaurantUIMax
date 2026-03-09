package service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.json.JSONObject;

public class SePaySidecarService {

    private static final String QR_IMAGE_BASE_URL = "https://qr.sepay.vn/img";

    private final HttpClient httpClient;
    private final String baseUrl;
    private final String qrAccountNumber;
    private final String qrBankCode;
    private final String qrTemplate;
    private final boolean qrDownload;

    public SePaySidecarService() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();

        this.baseUrl = resolveConfig("SEPAY_SIDECAR_BASE_URL", "sepay.sidecar.baseUrl", "http://localhost:3001");
        // Fallback defaults keep QR usable in local dev when Java env vars are not injected.
        this.qrAccountNumber = resolveConfig("SEPAY_QR_ACCOUNT_NUMBER", "sepay.qr.accountNumber", "001801200500");
        this.qrBankCode = resolveConfig("SEPAY_QR_BANK_CODE", "sepay.qr.bankCode", "MBBank");
        this.qrTemplate = resolveConfig("SEPAY_QR_TEMPLATE", "sepay.qr.template", "compact");
        this.qrDownload = Boolean.parseBoolean(resolveConfig("SEPAY_QR_DOWNLOAD", "sepay.qr.download", "false"));
    }

    public SidecarCheckoutResponse createCheckoutSession(CheckoutSessionRequest payload) throws IOException, InterruptedException {
        JSONObject requestJson = new JSONObject();
        requestJson.put("orderInvoiceNumber", payload.orderInvoiceNumber);
        requestJson.put("orderAmount", payload.orderAmount);
        requestJson.put("currency", payload.currency);
        requestJson.put("orderDescription", payload.orderDescription);
        requestJson.put("successUrl", payload.successUrl);
        requestJson.put("errorUrl", payload.errorUrl);
        requestJson.put("cancelUrl", payload.cancelUrl);
        requestJson.put("transferReference", payload.transferReference);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/sepay/checkout-session"))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(20))
                .POST(HttpRequest.BodyPublishers.ofString(requestJson.toString()))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Sidecar request failed with status " + response.statusCode() + ": " + response.body());
        }

        JSONObject responseJson = new JSONObject(response.body());
        boolean success = responseJson.optBoolean("success", false);
        if (!success) {
            throw new IOException("Sidecar returned failure: " + responseJson.optString("message", "Unknown error"));
        }

        String checkoutUrl = responseJson.getString("checkoutUrl");
        JSONObject fieldsJson = responseJson.getJSONObject("formFields");

        Map<String, String> formFields = new HashMap<>();
        for (String key : fieldsJson.keySet()) {
            formFields.put(key, fieldsJson.optString(key, ""));
        }

        return new SidecarCheckoutResponse(checkoutUrl, formFields);
    }

    public String buildQrImageUrl(BigDecimal amount, String transferDescription) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        if (qrAccountNumber == null || qrAccountNumber.isBlank() || qrBankCode == null || qrBankCode.isBlank()) {
            return null;
        }

        long normalizedAmount = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        if (normalizedAmount <= 0) {
            return null;
        }

        String description = transferDescription == null ? "" : transferDescription.trim();

        StringBuilder builder = new StringBuilder(QR_IMAGE_BASE_URL)
                .append("?acc=").append(urlEncode(qrAccountNumber))
                .append("&bank=").append(urlEncode(qrBankCode))
                .append("&amount=").append(normalizedAmount)
                .append("&des=").append(urlEncode(description));

        if (qrTemplate != null && !qrTemplate.isBlank()) {
            builder.append("&template=").append(urlEncode(qrTemplate));
        }
        builder.append("&download=").append(qrDownload);

        return builder.toString();
    }

    public String getQrAccountNumber() {
        return qrAccountNumber;
    }

    public String getQrBankCode() {
        return qrBankCode;
    }

    public String getQrTemplate() {
        return qrTemplate;
    }

    public boolean isQrDownload() {
        return qrDownload;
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

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public static class CheckoutSessionRequest {
        private final String orderInvoiceNumber;
        private final BigDecimal orderAmount;
        private final String currency;
        private final String orderDescription;
        private final String successUrl;
        private final String errorUrl;
        private final String cancelUrl;
        private final String transferReference;

        public CheckoutSessionRequest(
                String orderInvoiceNumber,
                BigDecimal orderAmount,
                String currency,
                String orderDescription,
                String successUrl,
                String errorUrl,
                String cancelUrl,
                String transferReference
        ) {
            this.orderInvoiceNumber = orderInvoiceNumber;
            this.orderAmount = orderAmount;
            this.currency = currency;
            this.orderDescription = orderDescription;
            this.successUrl = successUrl;
            this.errorUrl = errorUrl;
            this.cancelUrl = cancelUrl;
            this.transferReference = transferReference;
        }
    }

    public static class SidecarCheckoutResponse {
        private final String checkoutUrl;
        private final Map<String, String> formFields;

        public SidecarCheckoutResponse(String checkoutUrl, Map<String, String> formFields) {
            this.checkoutUrl = checkoutUrl;
            this.formFields = formFields;
        }

        public String getCheckoutUrl() {
            return checkoutUrl;
        }

        public Map<String, String> getFormFields() {
            return formFields;
        }
    }
}
