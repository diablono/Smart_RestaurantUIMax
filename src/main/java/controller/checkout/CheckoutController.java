package controller.checkout;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import service.BookingService;
import service.MenuService;
import service.SePaySidecarService;
import dao.CustomerDAO;
import model.Customers;
import model.Users;
import model.Reservations;
import model.OrderItems;
import model.MenuItems;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@WebServlet(name = "CheckoutController", urlPatterns = {"/checkout"})
public class CheckoutController extends HttpServlet {

    private static final String TRANSFER_REF_KEY = "checkoutTransferReference";
    private static final String TRANSFER_REF_CONTEXT_KEY = "checkoutTransferReferenceContext";
    private static final String STORE_NAME_TOKEN = "VESPER";
    private static final int MAX_TRANSFER_REFERENCE_LENGTH = 100;
    private static final int RANDOM_SUFFIX_LENGTH = 8;
    
    private BookingService bookingService;
    private MenuService menuService;
    private CustomerDAO customerDAO;
    private SePaySidecarService sePaySidecarService;
    
    @Override
    public void init() throws ServletException {
        bookingService = new BookingService();
        menuService = new MenuService();
        customerDAO = new CustomerDAO();
        sePaySidecarService = new SePaySidecarService();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        
        // Check if user is logged in - REQUIRED for checkout
        Integer customerId = (Integer) session.getAttribute("customerId");
        if (customerId == null) {
            // Not logged in - redirect to login with return URL
            String returnUrl = request.getContextPath() + "/checkout";
            response.sendRedirect(request.getContextPath() + "/login?returnUrl=" + returnUrl);
            return;
        }
        
        // Check if user has selected table and menu
        Integer tableId = (Integer) session.getAttribute("selectedTableId");
        @SuppressWarnings("unchecked")
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        
        if (tableId == null) {
            response.sendRedirect(request.getContextPath() + "/booking");
            return;
        }
        
        if (cart == null || cart.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/booking?action=menu");
            return;
        }
        
        // Load menu items for display
        List<MenuItems> cartItems = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;
        
        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            MenuItems menuItem = menuService.getMenuItem(entry.getKey());
            if (menuItem != null) {
                cartItems.add(menuItem);
                BigDecimal itemTotal = menuItem.getPrice().multiply(new BigDecimal(entry.getValue()));
                totalAmount = totalAmount.add(itemTotal);
            }
        }
        
        request.setAttribute("cartItems", cartItems);
        request.setAttribute("totalAmount", totalAmount);
        request.setAttribute("cart", cart);
        
        // Get booking details for display
        String bookingDate = (String) session.getAttribute("bookingDate");
        String bookingTime = (String) session.getAttribute("bookingTime");
        Integer guestCount = (Integer) session.getAttribute("guestCount");
        
        request.setAttribute("bookingDate", bookingDate);
        request.setAttribute("bookingTime", bookingTime);
        request.setAttribute("guestCount", guestCount);
        request.setAttribute("tableId", tableId);

        Users loggedInUser = (Users) session.getAttribute("loggedInUser");
        String transferRefContext = buildTransferRefContext(tableId, bookingTime, loggedInUser, session);
        String storedTransferRefContext = (String) session.getAttribute(TRANSFER_REF_CONTEXT_KEY);

        String transferReference = (String) session.getAttribute(TRANSFER_REF_KEY);
        if (transferReference == null || transferReference.isEmpty()
                || !transferRefContext.equals(storedTransferRefContext)) {
            transferReference = generateTransferReference(tableId, bookingTime, loggedInUser, session);
            session.setAttribute(TRANSFER_REF_KEY, transferReference);
            session.setAttribute(TRANSFER_REF_CONTEXT_KEY, transferRefContext);
        }

        request.setAttribute("transferReference", transferReference);

        BigDecimal initialPayableAmount = totalAmount
            .multiply(new BigDecimal(30))
            .divide(new BigDecimal(100));
        String sepayQrImageUrl = sePaySidecarService.buildQrImageUrl(initialPayableAmount, transferReference);

        request.setAttribute("sepayQrImageUrl", sepayQrImageUrl);
        request.setAttribute("sepayQrAccountNumber", sePaySidecarService.getQrAccountNumber());
        request.setAttribute("sepayQrBankCode", sePaySidecarService.getQrBankCode());
        request.setAttribute("sepayQrTemplate", sePaySidecarService.getQrTemplate());
        request.setAttribute("sepayQrDownload", sePaySidecarService.isQrDownload());
        
        request.getRequestDispatcher("/views/custumer/checkout/checkout.jsp").forward(request, response);
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession();
        
        // Parse cart data from form if present
        String cartDataJson = request.getParameter("cartData");
        if (cartDataJson != null && !cartDataJson.isEmpty()) {
            // Parse JSON cart data and store in session
            // Format: {"1":{"name":"..","price":123,"quantity":2},"2":{...}}
            try {
                Map<Integer, Integer> cart = parseCartData(cartDataJson);
                session.setAttribute("cart", cart);
            } catch (Exception e) {
                e.printStackTrace();
                response.sendRedirect(request.getContextPath() + "/booking?action=menu&error=invalid_cart");
                return;
            }
        }
        
        // Get booking information from session
        Integer tableId = (Integer) session.getAttribute("selectedTableId");
        String bookingDate = (String) session.getAttribute("bookingDate");
        String bookingTime = (String) session.getAttribute("bookingTime");
        Integer guestCount = (Integer) session.getAttribute("guestCount");
        @SuppressWarnings("unchecked")
        Map<Integer, Integer> cart = (Map<Integer, Integer>) session.getAttribute("cart");
        
        // Get payment information from form
        String depositPercentageStr = request.getParameter("depositPercentage");
        String paymentMethod = request.getParameter("paymentMethod");
        String paymentAmountMode = request.getParameter("paymentAmountMode");
        String transferReference = request.getParameter("transferReference");
        
        if (tableId == null || cart == null || depositPercentageStr == null) {
            response.sendRedirect(request.getContextPath() + "/checkout?error=missing_data");
            return;
        }

        if (transferReference == null || transferReference.isBlank()) {
            transferReference = (String) session.getAttribute(TRANSFER_REF_KEY);
        }
        
        try {
            // Get or create customer
            Customers customer = getOrCreateCustomer(session, request);
            
            if (customer == null) {
                response.sendRedirect(request.getContextPath() + "/login?redirect=checkout");
                return;
            }

            if (transferReference == null || transferReference.isBlank()) {
                Users loggedInUser = (Users) session.getAttribute("loggedInUser");
                transferReference = generateTransferReference(tableId, bookingTime, loggedInUser, session);
                String transferRefContext = buildTransferRefContext(tableId, bookingTime, loggedInUser, session);
                session.setAttribute(TRANSFER_REF_KEY, transferReference);
                session.setAttribute(TRANSFER_REF_CONTEXT_KEY, transferRefContext);
            }
            
            // Parse reservation time
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            Date reservationTime = sdf.parse(bookingDate + " " + bookingTime);
            
            // Create reservation
            Reservations reservation = bookingService.createReservation(
                customer, tableId, reservationTime, guestCount
            );
            
            if (reservation == null) {
                request.setAttribute("error", "Failed to create reservation. Table may not be available.");
                request.getRequestDispatcher("/views/custumer/checkout/checkout.jsp").forward(request, response);
                return;
            }
            
            // Prepare order items
            List<OrderItems> orderItems = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            
            for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
                MenuItems menuItem = menuService.getMenuItem(entry.getKey());
                if (menuItem != null) {
                    OrderItems orderItem = new OrderItems();
                    orderItem.setMenuItemId(menuItem);
                    orderItem.setQuantity(entry.getValue());
                    orderItem.setPrice(menuItem.getPrice());
                    orderItems.add(orderItem);
                    
                    totalAmount = totalAmount.add(
                        menuItem.getPrice().multiply(new BigDecimal(entry.getValue()))
                    );
                }
            }
            
            // Parse deposit percentage
            Integer depositPercentage = Integer.parseInt(depositPercentageStr);

            if (!isValidDepositPercentage(depositPercentage)) {
                request.setAttribute("error", "Mức cọc không hợp lệ.");
                doGet(request, response);
                return;
            }

            if (paymentAmountMode == null || paymentAmountMode.isBlank()) {
                paymentAmountMode = "DEPOSIT";
            }

            BigDecimal payableAmount;
            Integer persistedDepositPercentage = depositPercentage;
            if ("FULL".equalsIgnoreCase(paymentAmountMode)) {
                payableAmount = totalAmount;
                persistedDepositPercentage = 100;
            } else {
                payableAmount = totalAmount
                        .multiply(new BigDecimal(depositPercentage))
                        .divide(new BigDecimal(100));
            }
            
            // Fix payment method: Convert QR_CODE to QR for database compatibility
            String finalPaymentMethod = paymentMethod;
            if ("QR_CODE".equals(paymentMethod)) {
                finalPaymentMethod = "QR";
            }
            if (finalPaymentMethod == null || finalPaymentMethod.isEmpty()) {
                finalPaymentMethod = "QR"; // Default to QR
            }
            
            // Create payment intent with pending status
            BookingService.BookingResult result = bookingService.createPaymentIntent(
                reservation.getReservationId(),
                orderItems,
                totalAmount,
                persistedDepositPercentage,
                finalPaymentMethod,
                transferReference
            );
            
            if (result.isSuccess()) {
                // Store booking result in session
                session.setAttribute("bookingResult", result);
                session.setAttribute("pendingOrderId", result.getOrder().getOrderId());
                
                String orderInvoiceNumber = "ORD" + result.getOrder().getOrderId();
                String baseUrl = getBaseUrl(request);
                String invoiceUrl = baseUrl + request.getContextPath() + "/invoice?orderId=" + result.getOrder().getOrderId();

                SePaySidecarService.CheckoutSessionRequest sidecarRequest = new SePaySidecarService.CheckoutSessionRequest(
                        orderInvoiceNumber,
                        payableAmount,
                        "VND",
                        "Thanh toan don hang " + orderInvoiceNumber,
                        invoiceUrl + "&payment=success",
                        invoiceUrl + "&payment=error",
                        invoiceUrl + "&payment=cancel",
                        transferReference
                );

                SePaySidecarService.SidecarCheckoutResponse sidecarResponse = sePaySidecarService.createCheckoutSession(sidecarRequest);
                renderAutoPostForm(response, sidecarResponse.getCheckoutUrl(), sidecarResponse.getFormFields());
            } else {
                request.setAttribute("error", result.getMessage());
                request.getRequestDispatcher("/views/custumer/checkout/checkout.jsp").forward(request, response);
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            request.setAttribute("error", "An error occurred while processing your booking.");
            request.getRequestDispatcher("/views/custumer/checkout/checkout.jsp").forward(request, response);
        }
    }
    
    /**
     * Get or create customer from session
     */
    private Customers getOrCreateCustomer(HttpSession session, HttpServletRequest request) {
        // Try to get customer from session
        Integer customerId = (Integer) session.getAttribute("customerId");
        
        if (customerId != null) {
            return customerDAO.findById(customerId);
        }
        
        // For guest checkout, you might want to create a temporary customer
        // or require login. This is a simplified version.
        return null;
    }
    
    /**
     * Parse cart data from JSON string
     * Format: {"1":{"name":"Dish","price":100000,"quantity":2},"2":{...}}
     * Returns: Map<menuItemId, quantity>
     */
    private Map<Integer, Integer> parseCartData(String jsonData) {
        Map<Integer, Integer> cart = new java.util.HashMap<>();
        
        // Simple JSON parsing (you can use Gson or Jackson for better parsing)
        jsonData = jsonData.trim();
        if (jsonData.startsWith("{") && jsonData.endsWith("}")) {
            jsonData = jsonData.substring(1, jsonData.length() - 1);
            
            // Split by items
            String[] items = jsonData.split("},");
            for (String item : items) {
                try {
                    // Extract menu item ID (key)
                    int colonIndex = item.indexOf(":");
                    if (colonIndex > 0) {
                        String idStr = item.substring(0, colonIndex).replace("\"", "").trim();
                        Integer menuItemId = Integer.parseInt(idStr);
                        
                        // Extract quantity
                        int quantityIndex = item.indexOf("\"quantity\":");
                        if (quantityIndex > 0) {
                            String quantityPart = item.substring(quantityIndex + 11);
                            quantityPart = quantityPart.split("[,}]")[0].trim();
                            Integer quantity = Integer.parseInt(quantityPart);
                            
                            cart.put(menuItemId, quantity);
                        }
                    }
                } catch (Exception e) {
                    // Skip invalid items
                    e.printStackTrace();
                }
            }
        }
        
        return cart;
    }

    private String generateTransferReference(Integer tableId, String bookingTime, Users loggedInUser, HttpSession session) {
        String tableToken = sanitizeToken(String.valueOf(tableId), 6);
        String timeToken = sanitizeToken(bookingTime, 8);
        String usernameToken = sanitizeToken(resolveUsername(loggedInUser, session), 20);
        String storeToken = sanitizeToken(STORE_NAME_TOKEN, 20);
        String randomSuffix = UUID.randomUUID().toString().replace("-", "")
                .substring(0, RANDOM_SUFFIX_LENGTH).toUpperCase();

        String baseReference = "BAN" + tableToken
                + "_GIO" + timeToken
                + "_USER" + usernameToken
                + "_CUAHANG" + storeToken;
        String suffix = "_R" + randomSuffix;

        int allowedBaseLength = MAX_TRANSFER_REFERENCE_LENGTH - suffix.length();
        if (baseReference.length() > allowedBaseLength) {
            baseReference = baseReference.substring(0, allowedBaseLength);
        }
        return baseReference + suffix;
    }

    private String buildTransferRefContext(Integer tableId, String bookingTime, Users loggedInUser, HttpSession session) {
        String tableToken = sanitizeToken(String.valueOf(tableId), 10);
        String timeToken = sanitizeToken(bookingTime, 12);
        String usernameToken = sanitizeToken(resolveUsername(loggedInUser, session), 30);
        return tableToken + "|" + timeToken + "|" + usernameToken + "|" + STORE_NAME_TOKEN;
    }

    private String resolveUsername(Users loggedInUser, HttpSession session) {
        if (loggedInUser != null && loggedInUser.getUsername() != null && !loggedInUser.getUsername().isBlank()) {
            return loggedInUser.getUsername();
        }

        Integer customerId = (Integer) session.getAttribute("customerId");
        if (customerId != null) {
            Customers customer = customerDAO.findById(customerId);
            if (customer != null && customer.getUserId() != null
                    && customer.getUserId().getUsername() != null
                    && !customer.getUserId().getUsername().isBlank()) {
                return customer.getUserId().getUsername();
            }
        }

        return "GUEST";
    }

    private String sanitizeToken(String value, int maxLength) {
        if (value == null) {
            return "NA";
        }

        String cleaned = value.replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        if (cleaned.isEmpty()) {
            return "NA";
        }
        return cleaned.substring(0, Math.min(maxLength, cleaned.length()));
    }

    private boolean isValidDepositPercentage(Integer depositPercentage) {
        return depositPercentage != null
                && (depositPercentage == 30 || depositPercentage == 50 || depositPercentage == 100);
    }

    private String getBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        boolean isDefaultPort = ("http".equalsIgnoreCase(scheme) && serverPort == 80)
                || ("https".equalsIgnoreCase(scheme) && serverPort == 443);
        if (isDefaultPort) {
            return scheme + "://" + serverName;
        }
        return scheme + "://" + serverName + ":" + serverPort;
    }

    private void renderAutoPostForm(HttpServletResponse response, String actionUrl, Map<String, String> fields) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            writer.append("<!DOCTYPE html><html lang=\"vi\"><head><meta charset=\"UTF-8\">")
                    .append("<meta http-equiv=\"refresh\" content=\"0\">")
                    .append("<title>Đang chuyển hướng thanh toán</title></head><body>")
                    .append("<p>Đang chuyển hướng đến cổng thanh toán SePay...</p>")
                    .append("<form id=\"sepayForm\" action=\"")
                    .append(escapeHtml(actionUrl))
                    .append("\" method=\"POST\">");

            for (Map.Entry<String, String> entry : fields.entrySet()) {
                writer.append("<input type=\"hidden\" name=\"")
                        .append(escapeHtml(entry.getKey()))
                        .append("\" value=\"")
                        .append(escapeHtml(entry.getValue()))
                        .append("\" />");
            }

            writer.append("</form><script>document.getElementById('sepayForm').submit();</script></body></html>");
        }
    }

    private String escapeHtml(String value) {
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
}
