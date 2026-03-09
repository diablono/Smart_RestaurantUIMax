package controller.admin;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import service.StatisticsService;

@WebServlet("/admin/statistics")
public class AdminStatisticsController extends HttpServlet {

    private StatisticsService statisticsService;
    private Gson gson;

    @Override
    public void init() throws ServletException {
        super.init();
        this.statisticsService = new StatisticsService();
        this.gson = new Gson();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String action = request.getParameter("action");

        if (action == null || action.trim().isEmpty()) {
            request.getRequestDispatcher("/views/admin/statistics/admin-statistics.jsp").forward(request, response);
            return;
        }

        Map<String, Object> result;
        try {
            if ("monthlyData".equals(action)) {
                LocalDate now = LocalDate.now();
                int year = parseIntOrDefault(request.getParameter("year"), now.getYear());
                int month = parseIntOrDefault(request.getParameter("month"), now.getMonthValue());
                result = statisticsService.getMonthlyStatistics(year, month);
            } else {
                result = createErrorResponse("Hành động không được hỗ trợ: " + action);
            }
        } catch (Exception e) {
            result = createErrorResponse("Lỗi xử lý thống kê: " + e.getMessage());
        }

        sendJsonResponse(response, result);
    }

    private int parseIntOrDefault(String value, int defaultValue) {
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private void sendJsonResponse(HttpServletResponse response, Map<String, Object> data)
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(gson.toJson(data));
    }

    private Map<String, Object> createErrorResponse(String message) {
        Map<String, Object> error = new HashMap<>();
        error.put("success", false);
        error.put("error", message);
        return error;
    }
}
