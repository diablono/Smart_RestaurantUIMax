package service;

import dao.FoodDAO;
import dao.MenuItemDAO;
import java.math.BigDecimal;
import model.Food;
import java.util.List;
import model.MenuItems;

public class FoodService {

    private final FoodDAO foodDAO = new FoodDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public void create(String name, double price, String imagePath) {
        validateName(name);
        validatePrice(price);
        Food f = new Food();
        f.setName(name.trim());
        f.setPrice(price);
        f.setImage(imagePath);
        foodDAO.save(f);
        syncMenuItemOnUpsert(f.getName(), f.getPrice());
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"food\",\"action\":\"create\"}");
    }

    public void create(String name, String priceText, String imagePath) {
        double price = parsePrice(priceText);
        create(name, price, imagePath);
    }

    public List<Food> getAll() {
        return foodDAO.findAll();
    }

    public List<Food> findAll() {
        return foodDAO.findAll();
    }

    public Food findById(Long id) {
        return foodDAO.findById(id);
    }

    public void update(Food food) {
        if (food == null || food.getId() == null) {
            throw new IllegalArgumentException("Món ăn không hợp lệ.");
        }
        validateName(food.getName());
        validatePrice(food.getPrice());
        foodDAO.update(food);
        syncMenuItemOnUpsert(food.getName(), food.getPrice());
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"food\",\"action\":\"update\"}");
    }

    public void update(String idText, String name, String priceText, String imagePathOrNull) {
        Long id = parseId(idText);
        Food existing = foodDAO.findById(id);
        if (existing == null) {
            throw new IllegalArgumentException("Không tìm thấy món ăn cần cập nhật.");
        }

        String oldName = existing.getName();
        existing.setName(name == null ? "" : name.trim());
        existing.setPrice(parsePrice(priceText));
        if (imagePathOrNull != null && !imagePathOrNull.trim().isEmpty()) {
            existing.setImage(imagePathOrNull);
        }
        update(existing);
        if (oldName != null && !oldName.equalsIgnoreCase(existing.getName())) {
            removeMenuItemByNameIfExists(oldName);
        }
    }

    public void delete(String idText) {
        Long id = parseId(idText);
        delete(id);
    }

    public void delete(Long id) {
        Food existing = foodDAO.findById(id);
        foodDAO.delete(id);
        if (existing != null) {
            removeMenuItemByNameIfExists(existing.getName());
        }
        RealtimeEventBus.broadcast("menu", "changed", "{\"source\":\"food\",\"action\":\"delete\"}");
    }

    private void syncMenuItemOnUpsert(String name, double price) {
        if (name == null || name.trim().isEmpty()) {
            return;
        }

        MenuItems menuItem = menuItemDAO.findFirstByName(name);
        if (menuItem == null) {
            menuItem = new MenuItems();
            menuItem.setName(name.trim());
        }
        menuItem.setPrice(BigDecimal.valueOf(price));
        menuItem.setStatus("AVAILABLE");

        if (menuItem.getMenuItemId() == null) {
            menuItemDAO.save(menuItem);
        } else {
            menuItemDAO.update(menuItem);
        }
    }

    private void removeMenuItemByNameIfExists(String name) {
        MenuItems menuItem = menuItemDAO.findFirstByName(name);
        if (menuItem != null && menuItem.getMenuItemId() != null) {
            menuItemDAO.delete(menuItem.getMenuItemId());
        }
    }

    private void validateName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Tên món ăn không được để trống.");
        }
    }

    private void validatePrice(double price) {
        if (price < 0) {
            throw new IllegalArgumentException("Giá món ăn phải lớn hơn hoặc bằng 0.");
        }
    }

    private double parsePrice(String priceText) {
        if (priceText == null || priceText.trim().isEmpty()) {
            throw new IllegalArgumentException("Giá món ăn không được để trống.");
        }
        try {
            double price = Double.parseDouble(priceText.trim());
            validatePrice(price);
            return price;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Giá món ăn không hợp lệ.");
        }
    }

    private Long parseId(String idText) {
        if (idText == null || idText.trim().isEmpty()) {
            throw new IllegalArgumentException("Thiếu mã món ăn.");
        }
        try {
            return Long.parseLong(idText.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Mã món ăn không hợp lệ.");
        }
    }
}