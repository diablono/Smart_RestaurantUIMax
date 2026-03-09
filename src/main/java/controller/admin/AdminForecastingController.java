package controller.admin;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import service.ForecastingService;

/**
 * AdminForecastingController - HTTP request handler for forecasting operations
 * URL: /admin/forecasting
 * 
 * Provides AJAX endpoints for:
 * - Guest count forecasts
 * - Revenue forecasts
 * - Latest predictions
 * - Data availability check
 * - Forecast accuracy
 */
@WebServlet("/admin/forecasting")
public class AdminForecastingController extends HttpServlet {
    
    private ForecastingService forecastingService;
    private Gson gson;
    
    @Override
    public void init() throws ServletException {
        super.init();
        this.forecastingService = new ForecastingService();
        this.gson = new Gson();
    }
    
    /**
     * Handle GET requests (AJAX data retrieval)
     * Actions: checkData, guestForecast, revenueForecast, latestPredictions, accuracy
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        // Default: open forecasting page
        if (action == null || action.trim().isEmpty()) {
            request.getRequestDispatcher("/views/admin/forecasting/admin-forecasting.jsp").forward(request, response);
            return;
        }

        Map<String, Object> result;
        try {
            if ("checkData".equals(action)) {
                result = forecastingService.checkDataAvailability();
            } else if ("guestForecast".equals(action)) {
                int days = Integer.parseInt(request.getParameter("days") != null
                        ? request.getParameter("days") : "7");
                result = forecastingService.forecastGuestCount(days);
            } else if ("revenueForecast".equals(action)) {
                int days = Integer.parseInt(request.getParameter("days") != null
                        ? request.getParameter("days") : "7");
                result = forecastingService.forecastRevenue(days);
            } else if ("latestPredictions".equals(action)) {
                int days = Integer.parseInt(request.getParameter("days") != null
                        ? request.getParameter("days") : "7");
                result = forecastingService.getLatestPredictions(days);
            } else if ("accuracy".equals(action)) {
                int daysBack = Integer.parseInt(request.getParameter("daysBack") != null
                        ? request.getParameter("daysBack") : "30");
                result = forecastingService.calculateForecastAccuracy(daysBack);
            } else if ("actualData".equals(action)) {
                int days = Integer.parseInt(request.getParameter("days") != null
                        ? request.getParameter("days") : "7");
                result = forecastingService.getActualData(days);
            } else if ("forecastByDate".equals(action)) {
                String targetDateParam = request.getParameter("targetDate");
                if (targetDateParam == null || targetDateParam.trim().isEmpty()) {
                    result = createErrorResponse("Thiếu tham số targetDate (định dạng yyyy-MM-dd)");
                } else {
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                    sdf.setLenient(false);
                    Date targetDate = sdf.parse(targetDateParam.trim());
                    result = forecastingService.forecastGuestByDate(targetDate);
                }
            } else {
                result = createErrorResponse("Hành động không được hỗ trợ: " + action);
            }
        } catch (NumberFormatException e) {
            result = createErrorResponse("Tham số không hợp lệ: " + e.getMessage());
        } catch (Exception e) {
            result = createErrorResponse("Lỗi xử lý yêu cầu: " + e.getMessage());
        }
        
        sendJsonResponse(response, result);
    }
    
    /**
     * Handle POST requests (operations that modify state)
     * Currently used for cleanup/maintenance operations
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        Map<String, Object> result;
        
        try {
            if (action == null || action.trim().isEmpty()) {
                result = createErrorResponse("Vui lòng chỉ định hành động");
            } else if ("cleanup".equals(action)) {
                int daysThreshold = Integer.parseInt(request.getParameter("daysThreshold") != null ? 
                                                     request.getParameter("daysThreshold") : "90");
                result = forecastingService.cleanupOldPredictions(daysThreshold);
            } else {
                result = createErrorResponse("Hành động không được hỗ trợ: " + action);
            }
        } catch (NumberFormatException e) {
            result = createErrorResponse("Tham số không hợp lệ: " + e.getMessage());
        } catch (Exception e) {
            result = createErrorResponse("Lỗi xử lý yêu cầu: " + e.getMessage());
        }
        
        sendJsonResponse(response, result);
    }
    
    /**
     * Send JSON response to client
     */
    private void sendJsonResponse(HttpServletResponse response, Map<String, Object> data) 
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(data));
    }
    
    /**
     * Create error response map
     */
    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> error = new java.util.HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }
}
