<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Hóa Đơn Thanh Toán</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/maison-dor.css">
    <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:wght@400;600;700&display=swap" rel="stylesheet">
</head>
<body>
<jsp:include page="/views/includes/header.jsp"/>

<main class="md-container" style="padding: 40px 20px; max-width: 980px;">
    <c:choose>
        <c:when test="${payment.paymentStatus eq 'COMPLETED'}">
            <div id="invoiceSuccessNotice"
                 class="md-card"
                 style="margin-bottom: 16px; border-color: #28d17c; background: rgba(40, 209, 124, 0.08);">
                <p style="margin: 0 0 6px; color: #28d17c; font-weight: 700;">Thanh toán thành công</p>
                <p style="margin: 0; font-size: 13px; color: #14532d;">
                    Hóa đơn <strong id="noticeOrderCode">ORD-${order.orderId}</strong>
                    | Vị trí bàn: <strong id="noticeTablePosition">Bàn #${reservation.tableId.tableId} - Khu vực ${empty reservation.tableId.area ? 'Khu vực chưa cập nhật' : reservation.tableId.area}</strong>
                    | Khung giờ: <strong id="noticeReservationTime"><fmt:formatDate value="${reservation.reservationTime}" pattern="dd/MM/yyyy HH:mm"/></strong>
                </p>
            </div>

            <div id="invoicePendingNotice"
                 class="md-card"
                 style="margin-bottom: 16px; border-color: #f59e0b; background: rgba(245, 158, 11, 0.1); display:none;">
                <p style="margin: 0; color: #92400e; font-weight: 600;">Hệ thống đang chờ xác nhận chuyển khoản. Trang sẽ tự cập nhật khi thanh toán hoàn tất.</p>
            </div>
        </c:when>
        <c:otherwise>
            <div id="invoiceSuccessNotice"
                 class="md-card"
                 style="margin-bottom: 16px; border-color: #28d17c; background: rgba(40, 209, 124, 0.08); display:none;">
                <p style="margin: 0 0 6px; color: #28d17c; font-weight: 700;">Thanh toán thành công</p>
                <p style="margin: 0; font-size: 13px; color: #14532d;">
                    Hóa đơn <strong id="noticeOrderCode">ORD-${order.orderId}</strong>
                    | Vị trí bàn: <strong id="noticeTablePosition">Bàn #${reservation.tableId.tableId} - Khu vực ${empty reservation.tableId.area ? 'Khu vực chưa cập nhật' : reservation.tableId.area}</strong>
                    | Khung giờ: <strong id="noticeReservationTime"><fmt:formatDate value="${reservation.reservationTime}" pattern="dd/MM/yyyy HH:mm"/></strong>
                </p>
            </div>

            <div id="invoicePendingNotice"
                 class="md-card"
                 style="margin-bottom: 16px; border-color: #f59e0b; background: rgba(245, 158, 11, 0.1);">
                <p style="margin: 0; color: #92400e; font-weight: 600;">Hệ thống đang chờ xác nhận chuyển khoản. Trang sẽ tự cập nhật khi thanh toán hoàn tất.</p>
            </div>
        </c:otherwise>
    </c:choose>

    <c:if test="${param.payment eq 'success'}">
        <div class="md-card" style="margin-bottom: 16px; border-color: #28d17c; background: rgba(40, 209, 124, 0.08);">
            <p style="margin: 0; color: #28d17c; font-weight: 600;">Đã quay về từ SePay. Hệ thống đang xác nhận giao dịch qua webhook.</p>
        </div>
    </c:if>
    <c:if test="${param.payment eq 'cancel'}">
        <div class="md-card" style="margin-bottom: 16px; border-color: #ef4444; background: rgba(239, 68, 68, 0.08);">
            <p style="margin: 0; color: #ef4444; font-weight: 600;">Bạn đã hủy thanh toán trên SePay. Đơn đang ở trạng thái chờ.</p>
        </div>
    </c:if>
    <c:if test="${param.payment eq 'error'}">
        <div class="md-card" style="margin-bottom: 16px; border-color: #ef4444; background: rgba(239, 68, 68, 0.08);">
            <p style="margin: 0; color: #ef4444; font-weight: 600;">Có lỗi khi chuyển sang SePay. Vui lòng thử lại.</p>
        </div>
    </c:if>

    <div class="md-card" style="margin-bottom: 20px;">
        <div class="md-card-header" style="display: flex; justify-content: space-between; align-items: center;">
            <div>
                <h1 class="md-card-title" style="font-size: 26px;">Hóa Đơn Đặt Bàn</h1>
                <p class="md-text-muted" style="margin-top: 6px;">Mã đơn: #ORD-${order.orderId}</p>
            </div>
            <div style="text-align: right;">
                <p class="md-text-muted" style="font-size: 12px;">Ngày tạo</p>
                <p style="font-weight: 700;">
                    <fmt:formatDate value="${payment.paymentTime}" pattern="dd/MM/yyyy HH:mm"/>
                </p>
            </div>
        </div>

        <div style="display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 24px;">
            <div>
                <p class="md-text-muted" style="font-size: 12px;">Thông tin đặt bàn</p>
                <p>Bàn số: <strong>#${reservation.tableId.tableId}</strong></p>
                <p>Thời gian: <fmt:formatDate value="${reservation.reservationTime}" pattern="dd/MM/yyyy HH:mm"/></p>
                <p>Số khách: ${reservation.guestCount}</p>
            </div>
            <div>
                <p class="md-text-muted" style="font-size: 12px;">Thanh toán</p>
                <p>Phương thức: <strong>${payment.paymentMethod}</strong></p>
                <p>Trạng thái: <strong id="paymentStatusText">${payment.paymentStatus}</strong></p>
                <p>Nội dung CK: <strong>${payment.transferReference}</strong></p>
                <c:if test="${payment.paymentStatus eq 'PENDING'}">
                    <p class="md-text-muted" style="margin-top: 8px; font-size: 12px;">Đơn sẽ được xác nhận khi webhook SePay cập nhật thành công.</p>
                </c:if>
            </div>
        </div>

        <table style="width: 100%; border-collapse: collapse; margin-bottom: 24px;">
            <thead>
            <tr style="border-bottom: 1px solid var(--md-border);">
                <th style="text-align: left; padding: 10px 8px;">Món</th>
                <th style="text-align: center; padding: 10px 8px;">SL</th>
                <th style="text-align: right; padding: 10px 8px;">Đơn giá</th>
                <th style="text-align: right; padding: 10px 8px;">Thành tiền</th>
            </tr>
            </thead>
            <tbody>
            <c:forEach var="item" items="${order.orderItemsCollection}">
                <tr style="border-bottom: 1px solid var(--md-border);">
                    <td style="padding: 10px 8px;">${item.menuItemId.name}</td>
                    <td style="padding: 10px 8px; text-align: center;">${item.quantity}</td>
                    <td style="padding: 10px 8px; text-align: right;">
                        <fmt:formatNumber value="${item.price}" type="number" groupingUsed="true"/>₫
                    </td>
                    <td style="padding: 10px 8px; text-align: right; font-weight: 700;">
                        <fmt:formatNumber value="${item.price * item.quantity}" type="number" groupingUsed="true"/>₫
                    </td>
                </tr>
            </c:forEach>
            </tbody>
        </table>

        <div style="display: flex; justify-content: flex-end;">
            <div style="min-width: 320px;">
                <div style="display: flex; justify-content: space-between; padding: 8px 0;">
                    <span>Tổng đơn hàng</span>
                    <strong><fmt:formatNumber value="${order.totalAmount}" type="number" groupingUsed="true"/>₫</strong>
                </div>
                <div style="display: flex; justify-content: space-between; padding: 8px 0;">
                    <span>Đã thanh toán (${payment.depositPercentage}%)</span>
                    <strong><fmt:formatNumber value="${payment.depositAmount}" type="number" groupingUsed="true"/>₫</strong>
                </div>
                <div style="display: flex; justify-content: space-between; padding: 8px 0; border-top: 2px solid var(--md-border-gold); margin-top: 6px;">
                    <span>Còn lại</span>
                    <strong class="md-text-gold"><fmt:formatNumber value="${payment.remainingAmount}" type="number" groupingUsed="true"/>₫</strong>
                </div>
            </div>
        </div>
    </div>

    <div style="display: flex; gap: 10px; justify-content: flex-end;">
        <a href="${pageContext.request.contextPath}/" class="md-btn md-btn-secondary">Về trang chủ</a>
        <button type="button" onclick="window.print()" class="md-btn md-btn-primary">In hóa đơn</button>
    </div>
</main>

<jsp:include page="/views/includes/footer.jsp"/>

<script>
    (function () {
        const orderId = '${order.orderId}';
        const contextPath = '${pageContext.request.contextPath}';

        const successNotice = document.getElementById('invoiceSuccessNotice');
        const pendingNotice = document.getElementById('invoicePendingNotice');
        const paymentStatusText = document.getElementById('paymentStatusText');
        const noticeOrderCode = document.getElementById('noticeOrderCode');
        const noticeTablePosition = document.getElementById('noticeTablePosition');
        const noticeReservationTime = document.getElementById('noticeReservationTime');

        let pollingTimer = null;

        function showCompletedNotice(data) {
            if (!data || data.paymentStatus !== 'COMPLETED') {
                return;
            }

            if (paymentStatusText) {
                paymentStatusText.textContent = data.paymentStatus;
            }
            if (noticeOrderCode && data.orderCode) {
                noticeOrderCode.textContent = data.orderCode;
            }
            if (noticeTablePosition) {
                const tablePart = data.tableId ? ('Bàn #' + data.tableId) : 'Bàn chưa xác định';
                const areaPart = data.tableArea || 'Khu vực chưa cập nhật';
                noticeTablePosition.textContent = tablePart + ' - Khu vực ' + areaPart;
            }
            if (noticeReservationTime && data.reservationTime) {
                noticeReservationTime.textContent = data.reservationTime;
            }

            if (successNotice) {
                successNotice.style.display = '';
            }
            if (pendingNotice) {
                pendingNotice.style.display = 'none';
            }

            if (pollingTimer) {
                clearInterval(pollingTimer);
                pollingTimer = null;
            }
        }

        async function fetchInvoiceStatus() {
            try {
                const response = await fetch(contextPath + '/api/invoice/status?orderId=' + encodeURIComponent(orderId), {
                    headers: {
                        'Accept': 'application/json'
                    }
                });
                if (!response.ok) {
                    return;
                }
                const data = await response.json();
                showCompletedNotice(data);
            } catch (error) {
                // Keep polling/SSE silently; avoid breaking invoice page.
            }
        }

        if (paymentStatusText && paymentStatusText.textContent === 'COMPLETED') {
            fetchInvoiceStatus();
            return;
        }

        fetchInvoiceStatus();

        if (window.EventSource) {
            const source = new EventSource(contextPath + '/events/invoice-' + encodeURIComponent(orderId));
            source.addEventListener('changed', function (event) {
                try {
                    const payload = JSON.parse(event.data || '{}');
                    if (payload.paymentStatus === 'COMPLETED') {
                        fetchInvoiceStatus();
                    }
                } catch (err) {
                    // Ignore malformed event data.
                }
            });

            source.onerror = function () {
                // Fallback polling continues below.
            };
        }

        pollingTimer = setInterval(fetchInvoiceStatus, 5000);
    })();
</script>
</body>
</html>
