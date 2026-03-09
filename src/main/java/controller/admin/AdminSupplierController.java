package controller.admin;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import service.SupplierService;
import model.Suppliers;
import com.google.gson.Gson;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.Map;

/**
 * Controller for Supplier Management
 * Handles CRUD operations and listing for suppliers
 */
@WebServlet("/admin/supplier")
public class AdminSupplierController extends HttpServlet {
    
    private final SupplierService supplierService;
    private final Gson gson;
    
    public AdminSupplierController() {
        this.supplierService = new SupplierService();
        this.gson = new Gson();
    }
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        String action = request.getParameter("action");
        
        // Handle AJAX requests
        if ("list".equals(action)) {
            handleList(request, response);
            return;
        } else if ("get".equals(action)) {
            handleGet(request, response);
            return;
        } else if ("search".equals(action)) {
            handleSearch(request, response);
            return;
        } else if ("stats".equals(action)) {
            handleStats(request, response);
            return;
        }
        
        // Default: Load all suppliers and forward to JSP
        try {
            List<Suppliers> suppliers = supplierService.getAllSuppliers();
            Map<String, Object> stats = supplierService.getSupplierStatistics();
            
            request.setAttribute("suppliers", suppliers);
            request.setAttribute("stats", stats);
            request.getRequestDispatcher("/views/admin/supplier/admin-supplier.jsp").forward(request, response);
        } catch (Exception e) {
            request.setAttribute("error", "Lỗi khi tải danh sách nhà cung cấp: " + e.getMessage());
            request.getRequestDispatcher("/views/admin/supplier/admin-supplier.jsp").forward(request, response);
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        
        String action = request.getParameter("action");
        
        if ("create".equals(action)) {
            handleCreate(request, response);
        } else if ("update".equals(action)) {
            handleUpdate(request, response);
        } else if ("delete".equals(action)) {
            handleDelete(request, response);
        } else {
            sendErrorResponse(response, "Invalid action");
        }
    }
    
    /**
     * Handle list all suppliers (AJAX)
     */
    private void handleList(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            List<Suppliers> suppliers = supplierService.getAllSuppliers();
            sendJsonResponse(response, suppliers);
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi tải danh sách: " + e.getMessage());
        }
    }
    
    /**
     * Handle get single supplier (AJAX)
     */
    private void handleGet(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.trim().isEmpty()) {
                sendErrorResponse(response, "ID không hợp lệ");
                return;
            }
            
            Integer id = Integer.parseInt(idParam);
            Suppliers supplier = supplierService.getSupplierById(id);
            
            if (supplier == null) {
                sendErrorResponse(response, "Không tìm thấy nhà cung cấp");
            } else {
                sendJsonResponse(response, supplier);
            }
        } catch (NumberFormatException e) {
            sendErrorResponse(response, "ID phải là số");
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi: " + e.getMessage());
        }
    }
    
    /**
     * Handle search suppliers (AJAX)
     */
    private void handleSearch(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            String searchTerm = request.getParameter("q");
            List<Suppliers> suppliers = supplierService.searchSuppliers(searchTerm);
            sendJsonResponse(response, suppliers);
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi tìm kiếm: " + e.getMessage());
        }
    }
    
    /**
     * Handle get supplier statistics (AJAX)
     */
    private void handleStats(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        
        try {
            Map<String, Object> stats = supplierService.getSupplierStatistics();
            sendJsonResponse(response, stats);
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi tải thống kê: " + e.getMessage());
        }
    }
    
    /**
     * Handle create supplier
     */
    private void handleCreate(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        try {
            String name = request.getParameter("name");
            String certification = request.getParameter("certification");
            
            Map<String, Object> result = supplierService.createSupplier(name, certification);
            sendJsonResponse(response, result);
            
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi tạo nhà cung cấp: " + e.getMessage());
        }
    }
    
    /**
     * Handle update supplier
     */
    private void handleUpdate(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        try {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.trim().isEmpty()) {
                sendErrorResponse(response, "ID không hợp lệ");
                return;
            }
            
            Integer id = Integer.parseInt(idParam);
            String name = request.getParameter("name");
            String certification = request.getParameter("certification");
            
            Map<String, Object> result = supplierService.updateSupplier(id, name, certification);
            sendJsonResponse(response, result);
            
        } catch (NumberFormatException e) {
            sendErrorResponse(response, "ID phải là số");
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi cập nhật: " + e.getMessage());
        }
    }
    
    /**
     * Handle delete supplier
     */
    private void handleDelete(HttpServletRequest request, HttpServletResponse response) 
            throws IOException {
        
        try {
            String idParam = request.getParameter("id");
            if (idParam == null || idParam.trim().isEmpty()) {
                sendErrorResponse(response, "ID không hợp lệ");
                return;
            }
            
            Integer id = Integer.parseInt(idParam);
            Map<String, Object> result = supplierService.deleteSupplier(id);
            sendJsonResponse(response, result);
            
        } catch (NumberFormatException e) {
            sendErrorResponse(response, "ID phải là số");
        } catch (Exception e) {
            sendErrorResponse(response, "Lỗi khi xóa: " + e.getMessage());
        }
    }
    
    /**
     * Send JSON response
     */
    private void sendJsonResponse(HttpServletResponse response, Object data) throws IOException {
        PrintWriter out = response.getWriter();
        out.print(gson.toJson(data));
        out.flush();
    }
    
    /**
     * Send error response
     */
    private void sendErrorResponse(HttpServletResponse response, String message) throws IOException {
        Map<String, Object> error = Map.of(
            "success", false,
            "message", message
        );
        sendJsonResponse(response, error);
    }
}
