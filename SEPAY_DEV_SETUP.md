# SePay Integration Setup for Developers

## Quick Start (Local Dev)

### 1. Terminal 1: Start Java WAR (Tomcat)
```bash
cd d:\__PRJSmart\New_am\Smart-Restaurant\Smart-Restaurant

# Set environment variables (Windows PowerShell)
$env:SEPAY_SIDECAR_BASE_URL = "http://localhost:3001"
$env:SEPAY_WEBHOOK_SHARED_SECRET = "test-secret-123"

# Build (requires Maven)
mvn clean package -DskipTests

# Or use IDE to run → Tomcat will start on http://localhost:9999
# Context path: /Smart-Restaurant
```

### 2. Terminal 2: Start Node Sidecar
```bash
cd d:\__PRJSmart\New_am\Smart-Restaurant\Smart-Restaurant\payment-sidecar

# Copy and edit .env
copy .env.example .env
# Edit:
#   - SEPAY_MERCHANT_ID=YOUR_TEST_MERCHANT_ID
#   - SEPAY_SECRET_KEY=YOUR_TEST_SECRET_KEY
#   - SEPAY_QR_ACCOUNT_NUMBER=001801200500
#   - SEPAY_QR_BANK_CODE=MBBank
#   - SEPAY_QR_TEMPLATE=compact
#   - SEPAY_QR_DOWNLOAD=false
#   - SEPAY_WEBHOOK_SHARED_SECRET=test-secret-123 (MATCH Java)

# Start
npm start
# Output: "SePay sidecar is running on http://localhost:3001"
```

### 3. Browser: Test Checkout Flow
```
1. http://localhost:9999/Smart-Restaurant/
2. Select table → select dishes → /checkout
3. Choose deposit level (30/50%) then "Tiếp Tục Thanh Toán SePay"
4. Auto-redirect to SePay Sandbox form
5. After completing/cancelling → back to /invoice with PENDING status
6. Webhook from SePay → Node forwards to Java → Java updates status
```

## Manual Webhook Test

Test webhook verification without SePay:

```bash
# Terminal: send test webhook
curl -X POST http://localhost:3001/api/sepay/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "transferReference": "SR15TESTREF",
    "status": "SUCCESS",
    "paidAmount": 50000,
    "eventId": "evt_test_123"
  }'

# Should get: Java webhook validates signature, updates Payment → PARTIAL/COMPLETED
```

## Key Environment Variables

| Var | Java/Node | Default | Required | Notes |
|-----|-----------|---------|----------|-------|
| `SEPAY_SIDECAR_BASE_URL` | Java | http://localhost:3001 | No | Java calls sidecar |
| `SEPAY_WEBHOOK_SHARED_SECRET` | Both | (empty) | **YES** | Must match! HMAC verification |
| `SEPAY_MERCHANT_ID` | Node | (empty) | For prod | SePay account merchant ID |
| `SEPAY_SECRET_KEY` | Node | (empty) | For prod | SePay account secret |
| `SEPAY_QR_ACCOUNT_NUMBER` | Java/Node | (empty) | **YES** | Số tài khoản nhận tiền để tạo ảnh QR |
| `SEPAY_QR_BANK_CODE` | Java/Node | (empty) | **YES** | Bank code hoặc short name (vd: `MBBank`) |
| `SEPAY_QR_TEMPLATE` | Java/Node | compact | No | Template ảnh QR (`compact`, `qronly`, hoặc rỗng) |
| `SEPAY_QR_DOWNLOAD` | Java/Node | false | No | `true` để tải ảnh QR thay vì hiển thị |
| `JAVA_WEBHOOK_URL` | Node | localhost:9999 | No | Where Node sends webhook |

## Common Issues

**"Invalid signature" in Java logs**
→ SEPAY_WEBHOOK_SHARED_SECRET doesn't match between Java and Node

**Sidecar can't reach Java webhook**
→ Check JAVA_WEBHOOK_URL is correct and Tomcat is running

**Node refuses to start**
→ npm dependencies installed? Run `npm install`

**SePay Sandbox redirect fails**
→ Merchant ID/Secret not set, or sidecar not running

## File Structure

```
Smart-Restaurant/
├── src/main/java/
│   ├── controller/checkout/
│   │   ├── CheckoutController.java (sửa: tạo PENDING + redirect sidecar)
│   │   ├── InvoiceController.java
│   │   └── SePayWebhookController.java (new: webhook handler)
│   ├── service/
│   │   ├── BookingService.java (sửa: split intent/finalize)
│   │   └── SePaySidecarService.java (new: call sidecar HTTP)
│   └── dao/
│       └── PaymentDAO.java (sửa: add webhook helper methods)
│
├── src/main/webapp/views/custumer/checkout/
│   ├── checkout.jsp (sửa: remove VietQR, add SePay UI)
│   └── invoice.jsp (sửa: show PENDING status msg)
│
├── payment-sidecar/ (new)
│   ├── package.json
│   ├── server.js (Express + SePay integration)
│   ├── .env (local config, git-ignored)
│   └── .env.example
│
└── SEPAY_INTEGRATION_README.md
```
