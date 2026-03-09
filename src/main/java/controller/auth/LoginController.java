package controller.auth;

import configs.GoogleConfig;
import service.UserService;
import model.Users;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

@WebServlet(name = "LoginController", urlPatterns = {"/login"})
public class LoginController extends HttpServlet {

    private final UserService userService = new UserService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // Truyền returnUrl (nếu có) để sau đăng nhập quay lại đúng trang (ví dụ: /checkout)
        String returnUrl = request.getParameter("returnUrl");
        if (returnUrl != null && !returnUrl.isBlank()) {
            request.setAttribute("returnUrl", returnUrl);
        }

        request.setAttribute("googleLoginUrl", buildGoogleLoginUrl(request, returnUrl));

        String errorCode = request.getParameter("error");
        if ("google_login_failed".equals(errorCode)) {
            request.setAttribute("error", "Đăng nhập Google thất bại. Vui lòng thử lại.");
        } else if ("google_missing_email".equals(errorCode)) {
            request.setAttribute("error", "Không lấy được email từ tài khoản Google.");
        }

        request.getRequestDispatcher("/views/custumer/auth/login.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");
        String returnUrl = request.getParameter("returnUrl");

        try {
            Users user = userService.login(username, password);

            HttpSession session = request.getSession();
            session.setAttribute("loggedInUser", user);
            
            // Store customerId and customer info for booking system
            if ("CUSTOMER".equalsIgnoreCase(user.getRole())) {
                dao.CustomerDAO customerDAO = new dao.CustomerDAO();
                model.Customers customer = customerDAO.findByUserId(user.getUserId());
                if (customer != null) {
                    session.setAttribute("customerId", customer.getCustomerId());
                    session.setAttribute("customerPoints", customer.getTotalPoints() != null ? customer.getTotalPoints() : 0);
                    session.setAttribute("customerMembershipLevel", customer.getMembershipLevel() != null ? customer.getMembershipLevel() : "Thành viên");
                }
            }

            if (isAllowedReturnUrlByRole(request, user, returnUrl)) {
                response.sendRedirect(returnUrl);
                return;
            }

            if ("ADMIN".equalsIgnoreCase(user.getRole())) {
                response.sendRedirect(request.getContextPath() + "/views/admin/home-admin/home-admin.jsp");
            } else if ("STAFF".equalsIgnoreCase(user.getRole())) {
                response.sendRedirect(request.getContextPath() + "/staff/home");
            } else {
                response.sendRedirect(request.getContextPath() + "/");
            }
        } catch (IllegalArgumentException e) {
            request.setAttribute("error", e.getMessage());
            request.getRequestDispatcher("/views/custumer/auth/login.jsp").forward(request, response);
        }
    }

    private String buildGoogleLoginUrl(HttpServletRequest request, String returnUrl) {
        String safeReturnUrl = sanitizeReturnUrl(request, returnUrl);
        return GoogleConfig.buildGoogleAuthUrl(request, safeReturnUrl);
    }

    private String sanitizeReturnUrl(HttpServletRequest request, String returnUrl) {
        if (returnUrl == null || returnUrl.isBlank()) {
            return null;
        }
        String contextPath = request.getContextPath();
        if (returnUrl.startsWith(contextPath + "/") || returnUrl.startsWith("/")) {
            return returnUrl;
        }
        return null;
    }

    private boolean isAllowedReturnUrlByRole(HttpServletRequest request, Users user, String returnUrl) {
        String safeReturnUrl = sanitizeReturnUrl(request, returnUrl);
        if (safeReturnUrl == null || safeReturnUrl.isBlank() || user == null || user.getRole() == null) {
            return false;
        }

        String contextPath = request.getContextPath();
        String path = safeReturnUrl;
        if (path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }

        String role = user.getRole().toUpperCase();
        if ("ADMIN".equals(role)) {
            return false;
        }
        if ("STAFF".equals(role)) {
            return path.startsWith("/staff/") || path.startsWith("/views/staff/");
        }
        return !(path.startsWith("/admin/")
                || path.startsWith("/views/admin/")
                || path.startsWith("/staff/")
                || path.startsWith("/views/staff/"));
    }
}
