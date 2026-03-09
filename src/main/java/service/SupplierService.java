package service;

import dao.SupplierDAO;
import model.Suppliers;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

/**
 * Service layer for Supplier business logic
 * Handles validation, business rules, and coordinates DAO operations
 */
public class SupplierService {
    
    private final SupplierDAO supplierDAO;
    
    public SupplierService() {
        this.supplierDAO = new SupplierDAO();
    }
    
    /**
     * Get all suppliers
     * @return List of all suppliers ordered by name
     */
    public List<Suppliers> getAllSuppliers() {
        return supplierDAO.findAll();
    }
    
    /**
     * Get supplier by ID
     * @param id Supplier ID
     * @return Supplier entity or null if not found
     */
    public Suppliers getSupplierById(Integer id) {
        return supplierDAO.findById(id);
    }
    
    /**
     * Search suppliers by name
     * @param searchTerm Search term (partial name match)
     * @return List of matching suppliers
     */
    public List<Suppliers> searchSuppliers(String searchTerm) {
        return supplierDAO.searchByName(searchTerm);
    }
    
    /**
     * Get suppliers by certification
     * @param certification Certification type
     * @return List of suppliers with matching certification
     */
    public List<Suppliers> getSuppliersByCertification(String certification) {
        return supplierDAO.findByCertification(certification);
    }
    
    /**
     * Create a new supplier with validation
     * @param name Supplier name (required, max 100 chars)
     * @param certification Supplier certification (optional, max 100 chars)
     * @return Map with success status and message
     */
    public Map<String, Object> createSupplier(String name, String certification) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Validate input
            if (name == null || name.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp không được để trống");
                return result;
            }
            
            name = name.trim();
            
            // Validate name length
            if (name.length() > 100) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp không được vượt quá 100 ký tự");
                return result;
            }
            
            // Validate name format (allow letters, numbers, spaces, and common punctuation)
            if (!name.matches("^[\\p{L}\\p{N}\\s\\.,\\-&()]+$")) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp chứa ký tự không hợp lệ");
                return result;
            }
            
            // Check for duplicate name
            if (supplierDAO.isNameExists(name, null)) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp đã tồn tại");
                return result;
            }
            
            // Validate certification if provided
            if (certification != null && !certification.trim().isEmpty()) {
                certification = certification.trim();
                if (certification.length() > 100) {
                    result.put("success", false);
                    result.put("message", "Chứng nhận không được vượt quá 100 ký tự");
                    return result;
                }
            } else {
                certification = null;
            }
            
            // Create and save supplier
            Suppliers supplier = new Suppliers();
            supplier.setName(name);
            supplier.setCertification(certification);
            
            supplierDAO.save(supplier);
            
            result.put("success", true);
            result.put("message", "Thêm nhà cung cấp thành công");
            result.put("supplier", supplier);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Lỗi khi thêm nhà cung cấp: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Update an existing supplier with validation
     * @param id Supplier ID
     * @param name New supplier name (required, max 100 chars)
     * @param certification New certification (optional, max 100 chars)
     * @return Map with success status and message
     */
    public Map<String, Object> updateSupplier(Integer id, String name, String certification) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Validate ID
            if (id == null || id <= 0) {
                result.put("success", false);
                result.put("message", "ID nhà cung cấp không hợp lệ");
                return result;
            }
            
            // Check if supplier exists
            Suppliers existingSupplier = supplierDAO.findById(id);
            if (existingSupplier == null) {
                result.put("success", false);
                result.put("message", "Không tìm thấy nhà cung cấp");
                return result;
            }
            
            // Validate name
            if (name == null || name.trim().isEmpty()) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp không được để trống");
                return result;
            }
            
            name = name.trim();
            
            // Validate name length
            if (name.length() > 100) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp không được vượt quá 100 ký tự");
                return result;
            }
            
            // Validate name format
            if (!name.matches("^[\\p{L}\\p{N}\\s\\.,\\-&()]+$")) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp chứa ký tự không hợp lệ");
                return result;
            }
            
            // Check for duplicate name (excluding current supplier)
            if (supplierDAO.isNameExists(name, id)) {
                result.put("success", false);
                result.put("message", "Tên nhà cung cấp đã tồn tại");
                return result;
            }
            
            // Validate certification if provided
            if (certification != null && !certification.trim().isEmpty()) {
                certification = certification.trim();
                if (certification.length() > 100) {
                    result.put("success", false);
                    result.put("message", "Chứng nhận không được vượt quá 100 ký tự");
                    return result;
                }
            } else {
                certification = null;
            }
            
            // Update supplier
            existingSupplier.setName(name);
            existingSupplier.setCertification(certification);
            
            supplierDAO.update(existingSupplier);
            
            result.put("success", true);
            result.put("message", "Cập nhật nhà cung cấp thành công");
            result.put("supplier", existingSupplier);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "Lỗi khi cập nhật nhà cung cấp: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Delete a supplier
     * @param id Supplier ID
     * @return Map with success status and message
     */
    public Map<String, Object> deleteSupplier(Integer id) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            if (id == null || id <= 0) {
                result.put("success", false);
                result.put("message", "ID nhà cung cấp không hợp lệ");
                return result;
            }
            
            // Check if supplier exists
            Suppliers supplier = supplierDAO.findById(id);
            if (supplier == null) {
                result.put("success", false);
                result.put("message", "Không tìm thấy nhà cung cấp");
                return result;
            }
            
            supplierDAO.delete(id);
            
            result.put("success", true);
            result.put("message", "Xóa nhà cung cấp thành công");
            
        } catch (Exception e) {
            // Handle foreign key constraint violation
            if (e.getMessage().contains("REFERENCE") || e.getMessage().contains("constraint")) {
                result.put("success", false);
                result.put("message", "Không thể xóa nhà cung cấp vì đang có sản phẩm trong kho liên kết");
            } else {
                result.put("success", false);
                result.put("message", "Lỗi khi xóa nhà cung cấp: " + e.getMessage());
            }
        }
        
        return result;
    }
    
    /**
     * Get suppliers with inventory count
     * @return Map of supplier data with inventory counts
     */
    public List<Object[]> getSuppliersWithInventoryCount() {
        return supplierDAO.getSuppliersWithInventoryCount();
    }
    
    /**
     * Get suppliers with low stock items
     * @return List of suppliers that have low/expired inventory
     */
    public List<Suppliers> getSuppliersWithLowStock() {
        return supplierDAO.getSuppliersWithLowStock();
    }
    
    /**
     * Get supplier statistics
     * @return Map with supplier statistics
     */
    public Map<String, Object> getSupplierStatistics() {
        Map<String, Object> stats = new HashMap<>();
        
        try {
            List<Suppliers> allSuppliers = supplierDAO.findAll();
            List<Suppliers> lowStockSuppliers = supplierDAO.getSuppliersWithLowStock();
            
            stats.put("totalSuppliers", allSuppliers.size());
            stats.put("suppliersWithLowStock", lowStockSuppliers.size());
            
            // Count certified suppliers
            long certifiedCount = allSuppliers.stream()
                    .filter(s -> s.getCertification() != null && !s.getCertification().trim().isEmpty())
                    .count();
            stats.put("certifiedSuppliers", certifiedCount);
            
        } catch (Exception e) {
            stats.put("error", e.getMessage());
        }
        
        return stats;
    }
}
