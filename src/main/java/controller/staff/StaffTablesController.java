package controller.staff;

import service.StaffActionLog;
import service.StaffTableService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.Users;
import java.io.IOException;

@WebServlet(name = "StaffTablesController", urlPatterns = { "/staff/tables" })
public class StaffTablesController extends HttpServlet {

    private StaffTableService staffTableService;

    @Override
    public void init() throws ServletException {
        staffTableService = new StaffTableService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String area = request.getParameter("area");
        String status = request.getParameter("status");

        request.setAttribute("availableTables", staffTableService.getTablesByFilter(area, status));
        request.setAttribute("areas", staffTableService.getDistinctAreas());
        request.setAttribute("selectedArea", area);
        request.setAttribute("selectedStatus", status);
        request.getRequestDispatcher("/views/staff/tables.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String tableIdStr = request.getParameter("tableId");

        if (action == null || tableIdStr == null) {
            response.sendRedirect(request.getContextPath() + "/staff/tables?error=missing_params");
            return;
        }

        try {
            Integer tableId = Integer.valueOf(tableIdStr);
            Users staff = (Users) request.getSession().getAttribute("loggedInUser");
            String staffName = staff != null ? staff.getUsername() : "unknown";

            if ("assign".equalsIgnoreCase(action)) {
                boolean ok = staffTableService.assignTable(tableId);
                if (ok) {
                    StaffActionLog.record(staffName, "ĐẶT BÀN CHO KHÁCH", "TABLE", tableId,
                            "Bàn #" + tableId + " → OCCUPIED (walk-in)");
                }
                response.sendRedirect(request.getContextPath() + "/staff/tables"
                        + (ok ? "?success=assigned" : "?error=assign_failed"));
                return;
            }

            if ("release".equalsIgnoreCase(action)) {
                boolean ok = staffTableService.releaseTable(tableId);
                if (ok) {
                    StaffActionLog.record(staffName, "TRẢ BÀN", "TABLE", tableId,
                            "Bàn #" + tableId + " → AVAILABLE");
                }
                response.sendRedirect(request.getContextPath() + "/staff/tables"
                        + (ok ? "?success=released" : "?error=release_failed"));
                return;
            }

            response.sendRedirect(request.getContextPath() + "/staff/tables?error=unknown_action");
        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/staff/tables?error=invalid_id");
        }
    }
}
