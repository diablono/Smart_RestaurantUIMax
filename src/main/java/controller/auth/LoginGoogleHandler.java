package controller.auth;

import configs.GoogleConfig;
import dao.CustomerDAO;
import model.Customers;
import model.Users;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import service.CustomerService;
import service.UserService;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.json.JSONObject;

@WebServlet("/login-google")
public class LoginGoogleHandler extends HttpServlet {

    private final UserService userService = new UserService();
    private final CustomerService customerService = new CustomerService();
    private final CustomerDAO customerDAO = new CustomerDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String code = request.getParameter("code");

        if (code == null || code.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        try {
            String accessToken = getAccessToken(request, code);
            JSONObject userInfo = getUserInfo(accessToken);

            String email = userInfo.optString("email");
            String name = userInfo.optString("name");
            String state = request.getParameter("state");

            if (email == null || email.isBlank()) {
                response.sendRedirect(request.getContextPath() + "/login?error=google_missing_email");
                return;
            }

            Users user = userService.findByEmail(email);
            if (user == null) {
                String generatedUsername = generateUniqueGoogleUsername(email);
                String randomPassword = UUID.randomUUID().toString();
                user = userService.register(generatedUsername, email, randomPassword, "CUSTOMER");
                customerService.createCustomer(
                        (name == null || name.isBlank()) ? generatedUsername : name,
                        null,
                        user
                );
            }

            HttpSession session = request.getSession();
            session.setAttribute("loggedInUser", user);

            if ("CUSTOMER".equalsIgnoreCase(user.getRole())) {
                Customers customer = customerDAO.findByUserId(user.getUserId());
                if (customer != null) {
                    session.setAttribute("customerId", customer.getCustomerId());
                    session.setAttribute("customerPoints", customer.getTotalPoints() != null ? customer.getTotalPoints() : 0);
                    session.setAttribute("customerMembershipLevel", customer.getMembershipLevel() != null ? customer.getMembershipLevel() : "Thành viên");
                }
            }

            session.setAttribute("email", email);
            session.setAttribute("name", name);
            session.setAttribute("loginType", "GOOGLE");

            String returnUrl = sanitizeReturnUrl(request, decodeState(state));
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

        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect(request.getContextPath() + "/login?error=google_login_failed");
        }
    }

    private String getAccessToken(HttpServletRequest request, String code) throws IOException {

        URL url = URI.create(GoogleConfig.GOOGLE_LINK_GET_TOKEN).toURL();
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");

        String redirectUri = GoogleConfig.buildRedirectUri(request);

        String params =
                "code=" + URLEncoder.encode(code, "UTF-8") +
                "&client_id=" + URLEncoder.encode(GoogleConfig.GOOGLE_CLIENT_ID, "UTF-8") +
                "&client_secret=" + URLEncoder.encode(GoogleConfig.GOOGLE_CLIENT_SECRET, "UTF-8") +
            "&redirect_uri=" + URLEncoder.encode(redirectUri, "UTF-8") +
                "&grant_type=authorization_code";

        OutputStream os = conn.getOutputStream();
        os.write(params.getBytes());
        os.flush();
        os.close();

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("Failed to get access token");
        }

        BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream())
        );

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = br.readLine()) != null) {
            response.append(line);
        }

        JSONObject json = new JSONObject(response.toString());
        return json.getString("access_token");
    }

    private JSONObject getUserInfo(String accessToken) throws IOException {

        URL url = URI.create(
            GoogleConfig.GOOGLE_LINK_GET_USER_INFO +
                URLEncoder.encode(accessToken, "UTF-8")
        ).toURL();

        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");

        if (conn.getResponseCode() != 200) {
            throw new RuntimeException("Failed to get user info");
        }

        BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream())
        );

        StringBuilder response = new StringBuilder();
        String line;

        while ((line = br.readLine()) != null) {
            response.append(line);
        }

        return new JSONObject(response.toString());
    }

    private String decodeState(String state) {
        if (state == null || state.isBlank()) {
            return null;
        }
        return URLDecoder.decode(state, StandardCharsets.UTF_8);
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

    private String generateUniqueGoogleUsername(String email) {
        String base = "google_user";
        if (email != null && email.contains("@")) {
            base = email.substring(0, email.indexOf('@')).toLowerCase().replaceAll("[^a-z0-9_]", "_");
            if (base.isBlank()) {
                base = "google_user";
            }
        }

        String candidate = base;
        int attempts = 0;
        while (userService.findByUsername(candidate) != null && attempts < 20) {
            candidate = base + "_" + UUID.randomUUID().toString().replace("-", "").substring(0, 6);
            attempts++;
        }
        return candidate;
    }
}