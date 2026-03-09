package controller.realtime;

import com.google.gson.Gson;
import dao.MenuItemDAO;
import dao.ReservationDAO;
import dao.TableDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.MenuItems;
import model.Reservations;
import model.Tables;

@WebServlet("/api/realtime/*")
public class RealtimeSnapshotController extends HttpServlet {

    private final Gson gson = new Gson();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();
    private final TableDAO tableDAO = new TableDAO();
    private final ReservationDAO reservationDAO = new ReservationDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.getWriter().write("{\"success\":false,\"error\":\"Missing realtime snapshot type\"}");
            return;
        }

        String type = pathInfo.substring(1);
        switch (type) {
            case "menu":
                writeMenuSnapshot(response);
                break;
            case "tables":
                writeTableSnapshot(response);
                break;
            case "bookings":
                writeBookingSnapshot(response);
                break;
            default:
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                response.getWriter().write("{\"success\":false,\"error\":\"Unsupported snapshot type\"}");
                break;
        }
    }

    private void writeMenuSnapshot(HttpServletResponse response) throws IOException {
        List<MenuItems> menuItems = menuItemDAO.findAvailable();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("menuItems", menuItems);
        result.put("count", menuItems.size());
        response.getWriter().write(gson.toJson(result));
    }

    private void writeTableSnapshot(HttpServletResponse response) throws IOException {
        List<Tables> tables = tableDAO.findAll();
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("tables", tables);
        result.put("count", tables.size());
        response.getWriter().write(gson.toJson(result));
    }

    private void writeBookingSnapshot(HttpServletResponse response) throws IOException {
        List<Reservations> pending = reservationDAO.findByStatus("PENDING");
        List<Reservations> confirmed = reservationDAO.findByStatus("CONFIRMED");

        List<Map<String, Object>> rows = new ArrayList<>();
        appendReservationRows(rows, pending);
        appendReservationRows(rows, confirmed);

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("bookings", rows);
        result.put("pendingCount", pending.size());
        result.put("confirmedCount", confirmed.size());
        response.getWriter().write(gson.toJson(result));
    }

    private void appendReservationRows(List<Map<String, Object>> target, List<Reservations> reservations) {
        for (Reservations reservation : reservations) {
            Map<String, Object> row = new HashMap<>();
            row.put("reservationId", reservation.getReservationId());
            row.put("status", reservation.getStatus());
            row.put("guestCount", reservation.getGuestCount());
            row.put("reservationTime", reservation.getReservationTime());
            row.put("tableId", reservation.getTableId() != null ? reservation.getTableId().getTableId() : null);
            target.add(row);
        }
    }
}
