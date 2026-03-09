package controller.admin;

import com.google.gson.Gson;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import model.MenuItems;
import service.MenuService;

@WebServlet("/api/food/*")
public class AdminFoodApiController extends HttpServlet {

    private MenuService menuService;
    private Gson gson;

    @Override
    public void init() throws ServletException {
        super.init();
        this.menuService = new MenuService();
        this.gson = new Gson();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json; charset=UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"error\":\"ID required\"}");
            return;
        }

        try {
            Integer id = Integer.parseInt(pathInfo.substring(1));
            MenuItems item = menuService.getMenuItem(id);
            if (item == null) {
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("{\"error\":\"Menu item not found\"}");
                return;
            }
            response.getWriter().write(gson.toJson(item));
        } catch (NumberFormatException ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"error\":\"Invalid ID\"}");
        }
    }
}
