package controller.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.Part;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.MenuItems;
import service.MenuService;

@WebServlet("/admin/menu")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 10 * 1024 * 1024,
    maxRequestSize = 15 * 1024 * 1024
)
public class AdminMenuController extends HttpServlet {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = new HashSet<>(Arrays.asList(
        "jpg", "jpeg", "png", "webp", "gif"
    ));

    private MenuService menuService;

    @Override
    public void init() throws ServletException {
        super.init();
        this.menuService = new MenuService();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        String keyword = request.getParameter("q");
        String status = request.getParameter("status");

        List<MenuItems> menuItems = menuService.getMenuItems(keyword, status);
        request.setAttribute("menuItems", menuItems);
        request.setAttribute("selectedStatus", status == null || status.trim().isEmpty() ? "ALL" : status.toUpperCase());
        request.setAttribute("keyword", keyword == null ? "" : keyword);

        String success = request.getParameter("success");
        String error = request.getParameter("error");
        if (success != null && !success.trim().isEmpty()) {
            request.setAttribute("successMessage", success);
        }
        if (error != null && !error.trim().isEmpty()) {
            request.setAttribute("errorMessage", error);
        }

        request.getRequestDispatcher("/views/admin/menu/admin-menu.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if (action == null || action.trim().isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/admin/menu?error=Thiếu+hành+động");
            return;
        }

        try {
            switch (action) {
                case "create":
                    MenuItems created = menuService.createMenuItem(
                            request.getParameter("name"),
                            request.getParameter("price"),
                            request.getParameter("status")
                    );
                    try {
                        saveImageIfProvided(request, created);
                    } catch (IllegalArgumentException e) {
                        response.sendRedirect(request.getContextPath() + "/admin/menu?error=" + encodeForQuery(e.getMessage()));
                        return;
                    } catch (Exception e) {
                        response.sendRedirect(request.getContextPath() + "/admin/menu?error=Không+thể+lưu+ảnh+món+ăn");
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/admin/menu?ts=" + System.currentTimeMillis());
                    return;
                case "update":
                    MenuItems updated = menuService.updateMenuItem(
                            request.getParameter("id"),
                            request.getParameter("name"),
                            request.getParameter("price"),
                            request.getParameter("status")
                    );
                    try {
                        saveImageIfProvided(request, updated);
                    } catch (IllegalArgumentException e) {
                        response.sendRedirect(request.getContextPath() + "/admin/menu?error=" + encodeForQuery(e.getMessage()));
                        return;
                    } catch (Exception e) {
                        response.sendRedirect(request.getContextPath() + "/admin/menu?error=Không+thể+lưu+ảnh+món+ăn");
                        return;
                    }
                    response.sendRedirect(request.getContextPath() + "/admin/menu?ts=" + System.currentTimeMillis());
                    return;
                case "delete":
                    menuService.deleteMenuItem(request.getParameter("id"));
                    response.sendRedirect(request.getContextPath() + "/admin/menu?ts=" + System.currentTimeMillis());
                    return;
                default:
                    response.sendRedirect(request.getContextPath() + "/admin/menu?error=Hành+động+không+hợp+lệ");
                    return;
            }
        } catch (IllegalArgumentException e) {
            response.sendRedirect(request.getContextPath() + "/admin/menu?error=" + encodeForQuery(e.getMessage()));
        } catch (RuntimeException e) {
            getServletContext().log("AdminMenuController runtime error", e);
            String message = resolveErrorMessage(e);
            response.sendRedirect(request.getContextPath() + "/admin/menu?error=" + encodeForQuery(message));
        }
    }

    private String encodeForQuery(String value) {
        return value == null ? "" : URLEncoder.encode(value.trim(), StandardCharsets.UTF_8);
    }

    private String resolveErrorMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        String message = current.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return "Không thể xử lý yêu cầu";
        }
        return message;
    }

    private void saveImageIfProvided(HttpServletRequest request, MenuItems menuItem) throws IOException, ServletException {
        if (menuItem == null || menuItem.getMenuItemId() == null || !isMultipartRequest(request)) {
            return;
        }

        Part imagePart = request.getPart("imageFile");
        if (imagePart == null || imagePart.getSize() <= 0) {
            return;
        }

        String submittedFileName = imagePart.getSubmittedFileName();
        String extension = extractExtension(submittedFileName);
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("Định dạng ảnh không hợp lệ. Chỉ hỗ trợ JPG, PNG, WEBP, GIF.");
        }

        try (InputStream inputStream = imagePart.getInputStream()) {
            byte[] imageBytes = inputStream.readAllBytes();
            if (imageBytes.length == 0) {
                return;
            }
            menuService.updateMenuItemImageData(
                    menuItem.getMenuItemId(),
                    imageBytes,
                    normalizeContentType(imagePart.getContentType(), extension)
            );
        }
    }

    private boolean isMultipartRequest(HttpServletRequest request) {
        String contentType = request.getContentType();
        return contentType != null && contentType.toLowerCase().startsWith("multipart/");
    }

    private String extractExtension(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên file ảnh không hợp lệ.");
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            throw new IllegalArgumentException("Ảnh tải lên phải có phần mở rộng hợp lệ.");
        }
        return fileName.substring(dotIndex + 1).trim().toLowerCase();
    }

    private String normalizeContentType(String contentType, String extension) {
        if (contentType != null && contentType.toLowerCase().startsWith("image/")) {
            return contentType;
        }
        switch (extension) {
            case "jpg":
            case "jpeg":
                return "image/jpeg";
            case "png":
                return "image/png";
            case "webp":
                return "image/webp";
            case "gif":
                return "image/gif";
            default:
                return "application/octet-stream";
        }
    }
}
