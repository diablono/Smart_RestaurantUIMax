package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import model.MenuItems;
import service.MenuService;

@WebServlet(name = "MenuImageController", urlPatterns = {"/menu-image/*"})
public class MenuImageController extends HttpServlet {

    private MenuService menuService;

    @Override
    public void init() throws ServletException {
        menuService = new MenuService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Thiếu mã món ăn");
            return;
        }

        Integer menuItemId;
        try {
            menuItemId = Integer.parseInt(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Mã món ăn không hợp lệ");
            return;
        }

        MenuItems item = menuService.getMenuItem(menuItemId);
        if (item == null || item.getImageData() == null || item.getImageData().length == 0) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String contentType = item.getImageContentType();
        if (contentType == null || contentType.trim().isEmpty()) {
            contentType = "image/jpeg";
        }

        response.setContentType(contentType);
        response.setHeader("Cache-Control", "public, max-age=3600");
        response.setContentLength(item.getImageData().length);
        response.getOutputStream().write(item.getImageData());
    }
}
