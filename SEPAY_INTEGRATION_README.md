# SePay Sandbox Integration cho Smart Restaurant

## Tổng Quan Thay Đổi

Triển khai thanh toán SePay Sandbox thay thế luồng chuyển khoản thủ công VietQR. Hệ thống sử dụng:

1. **Java WAR** (`Smart-Restaurant`): tạo payment intent ở trạng thái `PENDING`, gọi sidecar Node, xác nhận finalize qua webhook
2. **Node.js Sidecar** (`payment-sidecar`): xử lý request SePay sandbox, forward webhook về Java với chữ ký HMAC
3. **Webhooks**: Java endpoint `/api/payments/sepay/webhook` với xác thực HMAC + idempotency

## Kiến Trúc

```
Khách hàng (Browser)
  ↓
Java CheckoutController
  ├→ tạo Reservation/Order/Payment (PENDING)
  └→ gọi SidecarService → Node /api/sepay/checkout-session
       ↓
Node Sidecar
  ├→ tạo form fields SePay sandbox
  └→ trả về checkoutUrl + formFields
       ↓
Java renderAutoPostForm
  └→ auto-submit form → SePay Sandbox
       ↓
SePay Sandbox
  └→ người dùng thanh toán → callback webhook
       ↓
SePay Webhook → Node /api/sepay/webhook
  └→ sign request + forward → Java /api/payments/sepay/webhook
       ↓
Java SePayWebhookController
  ├→ verify HMAC signature + timestamp + idempotency
  ├→ update Payment status (PENDING → PARTIAL/COMPLETED)
  ├→ finalize Reservation/Order/Table state
  └→ broadcast realtime events
       ↓
User redirected → Invoice page (trạng thái thanh toán PARTIAL/COMPLETED)
```

## Cài Đặt

### Backend Java (WAR)

Các file đã sửa/tạo mới:
- `src/main/java/service/BookingService.java`: tách `createPaymentIntent()` + `finalizePaymentByTransferReference()` + expire logic
- `src/main/java/service/SePaySidecarService.java`: client gọi sidecar checkout session
- `src/main/java/dao/PaymentDAO.java`: thêm query + update methods cho webhook flow
- `src/main/java/controller/checkout/CheckoutController.java`: redirect sang sidecar thay vì finalize ngay
- `src/main/java/controller/checkout/SePayWebhookController.java`: webhook endpoint với HMAC + idempotency
- `src/main/webapp/views/custumer/checkout/checkout.jsp`: bỏ VietQR UI, thêm chọn chế độ thanh toán (full/deposit), nút "Tiếp Tục Thanh Toán SePay"

**Config Environment Java:**
```bash
# Sidecar connection
SEPAY_SIDECAR_BASE_URL=http://localhost:3001

# Webhook shared secret (phải trùng với Node sidecar)
SEPAY_WEBHOOK_SHARED_SECRET=CHANGE_ME_SHARED_SECRET
```

### Node Sidecar

**Setup:**
```bash
cd payment-sidecar
npm install
```

**Config Environment (`payment-sidecar/.env` hoặc env vars hệ thống):**
```bash
PORT=3001
SEPAY_MERCHANT_ID=YOUR_MERCHANT_ID
SEPAY_SECRET_KEY=YOUR_MERCHANT_SECRET_KEY
SEPAY_WEBHOOK_SHARED_SECRET=CHANGE_ME_SHARED_SECRET
JAVA_WEBHOOK_URL=http://localhost:9999/Smart-Restaurant/api/payments/sepay/webhook
```

**Chạy sidecar:**
```bash
npm start
# hoặc
node server.js
```

## Luồng Hoạt Động

### 1. Checkout (GET)
- Người dùng chọn bàn → chọn món → truy cập `/checkout`
- JSP hiển thị 3 mức cọc (30%, 50%, 100%) + radio chọn "Deposit" hoặc "Full"
- Tính tiền sẽ gửi = toàn bộ nếu "Full", hoặc % deposit nếu "Deposit"

### 2. POST Checkout
```
CheckoutController.doPost()
  1. Parse cart + deposit/amount mode
  2. Tạo Reservation (CONFIRMED) + Order (PENDING) + Payment (PENDING)
  3. Gọi SidecarService.createCheckoutSession(merc_id, amount, reference, urls)
    → Node Node /api/sepay/checkout-session trả checkoutUrl + formFields
  4. Render form HTML auto-submit → SePay Sandbox URL
  5. Redirect sang Invoice page (payment_status = PENDING)
```

### 3. SePay Sandbox User Flow
- Form POST → SePay Sandbox
- Người dùng quét QR / nhập card / chọn bank
- SePay xử lý → callback webhook Node → forward Java webhook

### 4. SePay Webhook → Node → Java
```
SePay Webhook Callback
  ↓
Node /api/sepay/webhook
  1. Nhận payload {status, transferReference, paidAmount, ...}
  2. Tạo signature HMAC (timestamp.body)
  3. Forward POST đến Java /api/payments/sepay/webhook
     Headers: X-Timestamp, X-Signature, X-Idempotency-Key
  ↓
Java SePayWebhookController
  1. Verify HMAC signature + timestamp (skew ≤ 300s)
  2. Kiểm tra idempotency (event cache 20 min)
  3. Parse status + transfer reference + paid amount
  4. Update Payment: PENDING → PARTIAL/COMPLETED based on remaining balance
  5. Finalize: Reservation → CONFIRMED, Table → OCCUPIED, Order → PAID/OPEN
  6. Broadcast realtime events
  ↓
Response: 200 OK {success: true}
```

### 5. Invoice Page
```
GET /invoice?orderId=123&payment=success
  ← Payment.status = PARTIAL/COMPLETED
  ← Reservation.status = CONFIRMED
  ← Table.status = OCCUPIED
  ← Hiển thị "Thanh toán thành công" + chi tiết hóa đơn
```

## Payment Status Transitions

| Status | Meaning |
|--------|---------|
| **PENDING** | Order/Payment vừa tạo, chưa verify từ provider |
| **PARTIAL** | Webhook nhận được trạng thái PAID với amount < full, sẽ hỏi thanh toán còn lại |
| **COMPLETED** | Webhook nhận được amount = full, order hoàn tất |
| **FAILED** | Webhook nhận status FAILED/ERROR từ SePay |
| **EXPIRED** | Quá 15 phút không thanh toán → auto-expire, bàn trở về AVAILABLE |

## Key Features

✅ **Async Payment Finalization**: Order PENDING → chỉ chốt khi webhook hợp lệ, tránh race condition  
✅ **Webhook Verification**: HMAC SHA256 + timestamp skew + idempotency key (event cache)  
✅ **Idempotent**: Webhook lặp lại → cached event không xử lý 2 lần  
✅ **Timeout Handling**: 15 phút không thanh toán → auto-expire + release bàn  
✅ **2 Payment Modes**: cọc % hoặc 100% toàn bộ  
✅ **Realtime Updates**: broadcast SSE events khi table/booking thay đổi  
✅ **Config Security**: secrets từ env vars, không hardcode

## Testing Sandbox

### 1. Setup Environment
```bash
# Terminal 1: Java WAR
cd d:\__PRJSmart\New_am\Smart-Restaurant\Smart-Restaurant
# Setup env hoặc -D system properties
set SEPAY_SIDECAR_BASE_URL=http://localhost:3001
set SEPAY_WEBHOOK_SHARED_SECRET=test-secret-key
# mkdir .m2 nếu chưa có Maven, hoặc dùng IDE IDE

# Terminal 2: Node Sidecar
cd d:\__PRJSmart\New_am\Smart-Restaurant\Smart-Restaurant\payment-sidecar
set PORT=3001
set SEPAY_MERCHANT_ID=YOUR_MERCHANT_ID
set SEPAY_SECRET_KEY=YOUR_MERCHANT_SECRET_KEY
set SEPAY_WEBHOOK_SHARED_SECRET=test-secret-key
set JAVA_WEBHOOK_URL=http://localhost:9999/Smart-Restaurant/api/payments/sepay/webhook
npm start
```

### 2. Test Checkout
1. Truy cập http://localhost:9999/Smart-Restaurant/booking
2. Chọn bàn → thêm món → checkout
3. Chọn mức cọc (30% hoặc 50%) + nút "Tiếp Tục Thanh Toán SePay"
4. Tự động redirect sang SePay Sandbox form → auto-POST

### 3. Simulate SePay Webhook (Test)
```bash
curl -X POST http://localhost:3001/api/sepay/webhook \
  -H "Content-Type: application/json" \
  -d '{
    "transferReference": "SR15ABC123XY",
    "status": "SUCCESS",
    "paidAmount": 30000
  }'
```
Node sẽ forward → Java webhook với chữ ký HMAC

### 4. Verify Invoice
- Truy cập `/invoice?orderId=X`
- Check Payment.status = PARTIAL/COMPLETED
- Check Reservation.status = CONFIRMED

## Rollback / Fallback

Nếu SePay sidecar gặp lỗi:
- Exception bắt ở `CheckoutController.doPost()` (line gọi `sePaySidecarService.createCheckoutSession()`)
- Fallback có thể redirect lại checkout form với error "Kết nối cổng thanh toán SePay thất bại"
- Nhân viên admin xử lý thủ công order pending

## Migration Notes

- **VietQR QR manual**: hoàn toàn bỏ `generateQRCode()` ở checkout.jsp
- **transferConfirmed checkbox**: xóa, thay bằng redirect sang SePay tự động
- **Realtime**: đã có EVENT_BUS broadcast, không cần thêm
- **Database**: không thay đổi schema, chỉ dùng cột payment_status existing

## Troubleshooting

**"SEPAY_MERCHANT_ID is missing"** → Kiểm tra env var SEPAY_MERCHANT_ID trong sidecar

**"Invalid signature"** → SEPAY_WEBHOOK_SHARED_SECRET Java ≠ Node

**"Event already processed"** → Webhook cache 20 min, idempotent OK

**"Unable to find checkout session"** → POST data format sai, check JSON

---

**Deploy**: Recompile WAR → deploy Tomcat, khởi động sidecar trước
