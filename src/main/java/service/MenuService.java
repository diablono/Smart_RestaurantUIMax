package service;

import dao.MenuItemDAO;
import java.math.BigDecimal;
import java.util.List;
import model.MenuItems;

public class MenuService {
    
    private final MenuItemDAO menuItemDAO;
    
    public MenuService() {
        this.menuItemDAO = new MenuItemDAO();
    }
    
    /**
     * Get all menu items
     */
    public List<MenuItems> getAllMenuItems() {
        return menuItemDAO.findAll();
    }
    
    /**
     * Get available menu items
     */
    public List<MenuItems> getAvailableMenuItems() {
        return menuItemDAO.findAvailable();
    }
    
    /**
     * Get menu item by ID
     */
    public MenuItems getMenuItem(Integer menuItemId) {
        return menuItemDAO.findById(menuItemId);
    }

    public List<MenuItems> getMenuItems(String keyword, String status) {
        if ((keyword == null || keyword.trim().isEmpty())
                && (status == null || status.trim().isEmpty() || "ALL".equalsIgnoreCase(status))) {
            return getAllMenuItems();
        }

        String normalizedStatus = normalizeStatus(status);
        return menuItemDAO.findByKeywordAndStatus(keyword, normalizedStatus);
    }

    public MenuItems createMenuItem(String name, String priceText, String status) {
        String normalizedName = validateName(name);
        BigDecimal price = validatePrice(priceText);
        String normalizedStatus = normalizeStatus(status);

        MenuItems menuItem = new MenuItems();
        menuItem.setName(normalizedName);
        menuItem.setPrice(price);
        menuItem.setStatus(normalizedStatus == null ? "AVAILABLE" : normalizedStatus);
        menuItemDAO.save(menuItem);
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"menu\",\"action\":\"create\"}");
        return menuItem;
    }

    public MenuItems updateMenuItem(String idText, String name, String priceText, String status) {
        Integer menuItemId = validateId(idText);
        String normalizedName = validateName(name);
        BigDecimal price = validatePrice(priceText);
        String normalizedStatus = normalizeStatus(status);

        MenuItems existing = menuItemDAO.findById(menuItemId);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần cập nhật.");
        }

        existing.setName(normalizedName);
        existing.setPrice(price);
        existing.setStatus(normalizedStatus == null ? "AVAILABLE" : normalizedStatus);
        menuItemDAO.update(existing);
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"menu\",\"action\":\"update\"}");
        return existing;
    }

    public void updateMenuItemImagePath(Integer menuItemId, String imagePath) {
        if (menuItemId == null) {
            throw new IllegalArgumentException("Thiếu mã món ăn.");
        }
        MenuItems existing = menuItemDAO.findById(menuItemId);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần cập nhật ảnh.");
        }
        existing.setImagePath(imagePath);
        menuItemDAO.update(existing);
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"menu\",\"action\":\"image-update\"}");
    }

    public void updateMenuItemImageData(Integer menuItemId, byte[] imageData, String imageContentType) {
        if (menuItemId == null) {
            throw new IllegalArgumentException("Thiếu mã món ăn.");
        }
        MenuItems existing = menuItemDAO.findById(menuItemId);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần cập nhật ảnh.");
        }
        existing.setImageData(imageData);
        existing.setImageContentType(imageContentType);
        existing.setImagePath(null);
        menuItemDAO.update(existing);
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"menu\",\"action\":\"image-update\"}");
    }

    public void deleteMenuItem(String idText) {
        Integer menuItemId = validateId(idText);
        MenuItems existing = menuItemDAO.findById(menuItemId);
        if (existing == null) {
            throw new IllegalArgumentException("Món ăn không tồn tại hoặc đã bị xóa.");
        }
        menuItemDAO.delete(menuItemId);
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"menu\",\"action\":\"delete\"}");
    }
    
    /**
     * Search menu items by name
     */
    public List<MenuItems> searchMenuItems(String keyword) {
        return menuItemDAO.findByKeywordAndStatus(keyword, "AVAILABLE");
    }

    private Integer validateId(String idText) {
        if (idText == null || idText.trim().isEmpty()) {
            throw new IllegalArgumentException("Thiếu mã món ăn.");
        }
        try {
            return Integer.parseInt(idText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Mã món ăn không hợp lệ.");
        }
    }

    private String validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên món ăn không được để trống.");
        }
        return name.trim();
    }

    private BigDecimal validatePrice(String priceText) {
        if (priceText == null || priceText.trim().isEmpty()) {
            throw new IllegalArgumentException("Giá món ăn không được để trống.");
        }
        try {
            BigDecimal price = new BigDecimal(priceText.trim());
            if (price.compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException("Giá món ăn phải lớn hơn hoặc bằng 0.");
            }
            return price;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Giá món ăn không hợp lệ.");
        }
    }

    private String normalizeStatus(String status) {
        if (status == null || status.trim().isEmpty() || "ALL".equalsIgnoreCase(status)) {
            return null;
        }
        String normalized = status.trim().toUpperCase();
        if (!"AVAILABLE".equals(normalized) && !"UNAVAILABLE".equals(normalized)) {
            throw new IllegalArgumentException("Trạng thái món ăn không hợp lệ.");
        }
        return normalized;
    }
}
