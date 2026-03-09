package controller.checkout;

import dao.OrderDAO;
import dao.PaymentDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.text.SimpleDateFormat;
import model.Orders;
import model.Payments;
import model.Reservations;
import model.Tables;
import org.json.JSONObject;
import service.BookingService;

@WebServlet(name = "InvoiceController", urlPatterns = {"/invoice", "/api/invoice/status"})
public class InvoiceController extends HttpServlet {

    private OrderDAO orderDAO;
    private PaymentDAO paymentDAO;

    @Override
    public void init() throws ServletException {
        orderDAO = new OrderDAO();
        paymentDAO = new PaymentDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String servletPath = request.getServletPath();
        if ("/api/invoice/status".equals(servletPath)) {
            handleInvoiceStatusApi(request, response);
            return;
        }

        HttpSession session = request.getSession();
        BookingService.BookingResult bookingResult =
                (BookingService.BookingResult) session.getAttribute("bookingResult");

        Integer orderId = null;
        String orderIdParam = request.getParameter("orderId");
        if (orderIdParam != null && !orderIdParam.isBlank()) {
            try {
                orderId = Integer.parseInt(orderIdParam);
            } catch (NumberFormatException ignored) {
            }
        }

        if (orderId == null && bookingResult != null && bookingResult.getOrder() != null) {
            orderId = bookingResult.getOrder().getOrderId();
        }

        if (orderId == null) {
            response.sendRedirect(request.getContextPath() + "/booking");
            return;
        }

        Orders order = orderDAO.findWithItems(orderId);
        Payments payment = paymentDAO.findByOrder(orderId);
        payment = autoExpirePendingIfOverdue(orderId, payment);

        if (order == null || payment == null) {
            response.sendRedirect(request.getContextPath() + "/booking");
            return;
        }

        request.setAttribute("order", order);
        request.setAttribute("payment", payment);
        request.setAttribute("reservation", order.getReservationId());

        request.getRequestDispatcher("/views/custumer/checkout/invoice.jsp").forward(request, response);
    }

    private void handleInvoiceStatusApi(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Integer orderId = parseOrderId(request.getParameter("orderId"));
        if (orderId == null) {
            sendJson(response, HttpServletResponse.SC_BAD_REQUEST, new JSONObject()
                    .put("success", false)
                    .put("message", "Missing or invalid orderId"));
            return;
        }

        Orders order = orderDAO.findWithItems(orderId);
        Payments payment = paymentDAO.findByOrder(orderId);
        payment = autoExpirePendingIfOverdue(orderId, payment);
        if (order == null || payment == null) {
            sendJson(response, HttpServletResponse.SC_NOT_FOUND, new JSONObject()
                    .put("success", false)
                    .put("message", "Invoice not found"));
            return;
        }

        JSONObject data = buildInvoiceStatusPayload(order, payment);
        data.put("success", true);
        sendJson(response, HttpServletResponse.SC_OK, data);
    }

    private Integer parseOrderId(String orderIdParam) {
        if (orderIdParam == null || orderIdParam.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(orderIdParam);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private JSONObject buildInvoiceStatusPayload(Orders order, Payments payment) {
        Reservations reservation = order.getReservationId();
        Tables table = reservation != null ? reservation.getTableId() : null;

        String reservationTimeText = null;
        if (reservation != null && reservation.getReservationTime() != null) {
            reservationTimeText = new SimpleDateFormat("dd/MM/yyyy HH:mm").format(reservation.getReservationTime());
        }

        return new JSONObject()
                .put("orderId", order.getOrderId())
                .put("orderCode", "ORD-" + order.getOrderId())
                .put("paymentStatus", payment.getPaymentStatus() == null ? "" : payment.getPaymentStatus())
                .put("tableId", table != null && table.getTableId() != null ? table.getTableId() : JSONObject.NULL)
                .put("tableArea", table != null && table.getArea() != null ? table.getArea() : "Khu vực chưa cập nhật")
                .put("reservationTime", reservationTimeText == null ? JSONObject.NULL : reservationTimeText);
    }

    private void sendJson(HttpServletResponse response, int statusCode, JSONObject payload) throws IOException {
        response.setStatus(statusCode);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(payload.toString());
    }

    private Payments autoExpirePendingIfOverdue(Integer orderId, Payments payment) {
        if (orderId == null || payment == null) {
            return payment;
        }
        if (!"PENDING".equalsIgnoreCase(payment.getPaymentStatus())) {
            return payment;
        }
        if (payment.getPaymentTime() == null) {
            return payment;
        }
        String transferReference = payment.getTransferReference();
        if (transferReference == null || transferReference.isBlank()) {
            return payment;
        }

        long expiredAt = payment.getPaymentTime().getTime() + (15L * 60L * 1000L);
        if (System.currentTimeMillis() <= expiredAt) {
            return payment;
        }

        BookingService bookingService = new BookingService();
        bookingService.expirePendingPayment(transferReference);
        return paymentDAO.findByOrder(orderId);
    }
}
