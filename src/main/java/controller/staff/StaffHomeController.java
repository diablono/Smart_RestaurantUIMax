package controller.staff;

import dao.OrderDAO;
import dao.ReservationDAO;
import dao.TableDAO;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(name = "StaffHomeController", urlPatterns = { "/staff/home" })
public class StaffHomeController extends HttpServlet {

    private final ReservationDAO reservationDAO = new ReservationDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final TableDAO tableDAO = new TableDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        int statBookedReservations = 0;
        int statOpenOrders = 0;
        int statAvailableTables = 0;
        int statOccupiedTables = 0;

        try {
            int bookedCount = reservationDAO.getReservationCountByStatus("BOOKED");
            int confirmedCount = reservationDAO.getReservationCountByStatus("CONFIRMED");
            statBookedReservations = bookedCount + confirmedCount;
        } catch (Exception ignored) {
        }

        try {
            statOpenOrders = orderDAO.findByStatus("OPEN").size();
        } catch (Exception ignored) {
        }

        try {
            statAvailableTables = tableDAO.findByStatus("AVAILABLE").size();
        } catch (Exception ignored) {
        }

        try {
            statOccupiedTables = tableDAO.findByStatus("OCCUPIED").size();
        } catch (Exception ignored) {
        }

        request.setAttribute("statBookedReservations", statBookedReservations);
        request.setAttribute("statOpenOrders", statOpenOrders);
        request.setAttribute("statAvailableTables", statAvailableTables);
        request.setAttribute("statOccupiedTables", statOccupiedTables);

        request.getRequestDispatcher("/views/staff/home.jsp").forward(request, response);
    }
}
