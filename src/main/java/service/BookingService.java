package service;

import dao.TableDAO;
import dao.ReservationDAO;
import dao.OrderDAO;
import dao.PaymentDAO;
import dao.MenuItemDAO;
import configs.JPAConfig;
import jakarta.persistence.EntityManager;
import model.Tables;
import model.Reservations;
import model.Orders;
import model.Payments;
import model.Customers;
import model.OrderItems;
import model.MenuItems;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.logging.Logger;
import jakarta.persistence.TypedQuery;

public class BookingService {

    private static final Logger logger = Logger.getLogger(BookingService.class.getName());
    
    private final TableDAO tableDAO;
    private final ReservationDAO reservationDAO;
    private final OrderDAO orderDAO;
    private final PaymentDAO paymentDAO;
    private final MenuItemDAO menuItemDAO;
    
    public BookingService() {
        this.tableDAO = new TableDAO();
        this.reservationDAO = new ReservationDAO();
        this.orderDAO = new OrderDAO();
        this.paymentDAO = new PaymentDAO();
        this.menuItemDAO = new MenuItemDAO();
    }
    
    /**
     * Get all tables (including occupied and reserved) - for admin
     */
    public List<Tables> getAllTables() {
        return tableDAO.findAll();
    }
    
    /**
     * Update table status - for admin
     */
    public boolean updateTableStatus(Integer tableId, String status) {
        boolean updated = tableDAO.updateStatus(tableId, status);
        if (updated) {
            RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"admin\",\"action\":\"update_table\"}");
            RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"admin\",\"action\":\"update_table\"}");
        }
        return updated;
    }
    
    /**
     * Get all available tables
     */
    public List<Tables> getAvailableTables() {
        return tableDAO.findByStatus("AVAILABLE");
    }
    
    /**
     * Get available tables by area
     */
    public List<Tables> getAvailableTablesByArea(String area) {
        List<Tables> tables = tableDAO.findByArea(area);
        tables.removeIf(t -> !"AVAILABLE".equals(t.getStatus()));
        return tables;
    }
    
    /**
     * Get available tables by capacity
     */
    public List<Tables> getAvailableTablesByCapacity(int minCapacity) {
        return tableDAO.findAvailableByCapacity(minCapacity);
    }

    /**
     * Get available tables by selected reservation date/time and guest count.
     */
    public List<Tables> getAvailableTablesForDateTime(Date reservationTime, int guestCount) {
        List<Tables> availableTables = tableDAO.findAvailableByCapacity(guestCount);
        List<Reservations> reservations = reservationDAO.findByDateTime(reservationTime);

        availableTables.removeIf(table -> reservations.stream().anyMatch(reservation ->
                reservation.getTableId() != null
                        && reservation.getTableId().getTableId() != null
                        && reservation.getTableId().getTableId().equals(table.getTableId())
                        && !"CANCELLED".equalsIgnoreCase(reservation.getStatus())
        ));

        return availableTables;
    }
    
    /**
     * Create reservation with table
     */
    public Reservations createReservation(Customers customer, Integer tableId, Date reservationTime, int guestCount) {
        Tables table = tableDAO.findById(tableId);
        
        if (table == null || !"AVAILABLE".equals(table.getStatus())) {
            return null;
        }
        
        // Create reservation
        Reservations reservation = reservationDAO.createReservation(customer, table, reservationTime, guestCount);
        
        if (reservation != null) {
            // Update table status to RESERVED
            tableDAO.updateStatus(tableId, "RESERVED");
            RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"booking\",\"action\":\"reserve\"}");
            RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"booking\",\"action\":\"reserve\"}");
        }
        
        return reservation;
    }
    
    /**
         * Create payment intent (pending verification)
     */
        public BookingResult createPaymentIntent(
            Integer reservationId,
            List<OrderItems> orderItems,
            BigDecimal totalAmount,
            Integer depositPercentage,
            String paymentMethod,
            String transferReference
    ) {
        Reservations reservation = reservationDAO.findById(reservationId);
        
        if (reservation == null) {
            return new BookingResult(false, "Reservation not found", null, null, null);
        }
        
        // Create order
        Orders order = orderDAO.createOrderFromReservation(reservation, orderItems, totalAmount);
        
        if (order == null) {
            return new BookingResult(false, "Failed to create order", null, null, null);
        }
        
        // Create payment
        Payments payment = paymentDAO.createPayment(order, totalAmount, depositPercentage, paymentMethod, transferReference);
        
        if (payment == null) {
            return new BookingResult(false, "Failed to create payment", null, null, null);
        }
        
        RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"checkout\",\"action\":\"payment_intent_created\"}");
        
        return new BookingResult(true, "Payment intent created successfully", reservation, order, payment);
    }

    /**
     * Finalize payment and booking state after verified provider callback.
     */
    public boolean finalizePaymentByTransferReference(String transferReference, BigDecimal paidAmount) {
        if (transferReference == null || transferReference.isBlank()) {
            return false;
        }

        Payments payment = paymentDAO.findByTransferReference(transferReference);
        if (payment == null) {
            return false;
        }

        if ("COMPLETED".equalsIgnoreCase(payment.getPaymentStatus()) || "PARTIAL".equalsIgnoreCase(payment.getPaymentStatus())) {
            return true;
        }

        if (payment.getPaymentTime() != null) {
            long expiredAt = payment.getPaymentTime().getTime() + (15L * 60L * 1000L);
            if (System.currentTimeMillis() > expiredAt) {
                expirePendingPayment(transferReference);
                return false;
            }
        }

        BigDecimal effectivePaidAmount = paidAmount == null ? payment.getDepositAmount() : paidAmount;
        if (effectivePaidAmount == null || effectivePaidAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return false;
        }

        boolean paymentUpdated = paymentDAO.markPaymentSuccessByReference(transferReference, effectivePaidAmount);
        if (!paymentUpdated) {
            return false;
        }

        PaymentSnapshot snapshot = paymentDAO.getSnapshotByTransferReference(transferReference);
        if (snapshot == null) {
            return false;
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();

            Orders order = em.find(Orders.class, snapshot.orderId);
            Reservations reservation = em.find(Reservations.class, snapshot.reservationId);
            Tables table = em.find(Tables.class, snapshot.tableId);

            if (order == null || reservation == null || table == null) {
                em.getTransaction().rollback();
                return false;
            }

            boolean fullyPaid = snapshot.remainingAmount != null && snapshot.remainingAmount.compareTo(BigDecimal.ZERO) == 0;

            if (fullyPaid) {
                order.setStatus("PAID");
                reservation.setStatus("COMPLETED");
                table.setStatus("AVAILABLE");
            } else {
                order.setStatus("OPEN");
                reservation.setStatus("CONFIRMED");
                table.setStatus("OCCUPIED");
            }

            em.merge(order);
            em.merge(reservation);
            em.merge(table);
            em.getTransaction().commit();

            if (fullyPaid) {
                RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"checkout\",\"action\":\"paid_release\"}");
                RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"checkout\",\"action\":\"paid_release\"}");
            } else {
                RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"checkout\",\"action\":\"occupied\"}");
                RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"checkout\",\"action\":\"confirmed\"}");
            }
            return true;
        } catch (Exception ex) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            ex.printStackTrace();
            return false;
        } finally {
            em.close();
        }
    }

    public boolean markPaymentFailedByReference(String transferReference) {
        if (transferReference == null || transferReference.isBlank()) {
            return false;
        }

        PaymentSnapshot snapshot = paymentDAO.getSnapshotByTransferReference(transferReference);
        if (snapshot == null) {
            return false;
        }

        boolean updated = paymentDAO.markPaymentFailedByReference(transferReference);
        if (!updated) {
            return false;
        }

        if (snapshot.tableId != null) {
            tableDAO.updateStatus(snapshot.tableId, "AVAILABLE");
        }

        if (snapshot.reservationId != null) {
            reservationDAO.updateStatus(snapshot.reservationId, "CANCELLED");
        }

        RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"checkout\",\"action\":\"failed_release\"}");
        RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"checkout\",\"action\":\"failed_release\"}");
        return true;
    }

    /**
     * Complete an occupied dining table after customers finish and leave.
     *
     * Transition rules:
     * - Table: OCCUPIED -> AVAILABLE
     * - Reservation (active): CONFIRMED -> COMPLETED
     * - Order (if still OPEN): OPEN -> PAID
     */
    public boolean completeDiningSessionByTable(Integer tableId) {
        if (tableId == null) {
            return false;
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();

            Tables table = em.find(Tables.class, tableId);
            if (table == null) {
                em.getTransaction().rollback();
                return false;
            }

            TypedQuery<Reservations> reservationQuery = em.createQuery(
                    "SELECT r FROM Reservations r "
                    + "WHERE r.tableId.tableId = :tableId AND r.status = :status "
                    + "ORDER BY r.reservationTime DESC, r.createdAt DESC",
                    Reservations.class
            );
            reservationQuery.setParameter("tableId", tableId);
            reservationQuery.setParameter("status", "CONFIRMED");
            reservationQuery.setMaxResults(1);
            Reservations activeReservation = reservationQuery.getResultStream().findFirst().orElse(null);

            if (activeReservation != null) {
                activeReservation.setStatus("COMPLETED");
                em.merge(activeReservation);

                TypedQuery<Orders> orderQuery = em.createQuery(
                        "SELECT o FROM Orders o "
                        + "WHERE o.reservationId.reservationId = :reservationId "
                        + "ORDER BY o.orderTime DESC",
                        Orders.class
                );
                orderQuery.setParameter("reservationId", activeReservation.getReservationId());
                orderQuery.setMaxResults(1);
                Orders latestOrder = orderQuery.getResultStream().findFirst().orElse(null);

                if (latestOrder != null && "OPEN".equalsIgnoreCase(latestOrder.getStatus())) {
                    latestOrder.setStatus("PAID");
                    em.merge(latestOrder);
                }
            }

            table.setStatus("AVAILABLE");
            em.merge(table);

            em.getTransaction().commit();

            RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"admin\",\"action\":\"complete_dining\"}");
            RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"admin\",\"action\":\"complete_dining\"}");
            return true;
        } catch (Exception ex) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            ex.printStackTrace();
            return false;
        } finally {
            em.close();
        }
    }

    public boolean expirePendingPayment(String transferReference) {
        PaymentSnapshot snapshot = paymentDAO.getSnapshotByTransferReference(transferReference);
        if (snapshot == null) {
            return false;
        }

        boolean updated = paymentDAO.markPaymentExpiredByReference(transferReference);
        if (!updated) {
            return false;
        }

        if (snapshot.tableId != null) {
            tableDAO.updateStatus(snapshot.tableId, "AVAILABLE");
            RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"checkout\",\"action\":\"expired_release\"}");
            RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"checkout\",\"action\":\"expired_release\"}");
        }

        if (snapshot.reservationId != null) {
            reservationDAO.updateStatus(snapshot.reservationId, "CANCELLED");
        }

        return true;
    }
    
    /**
     * Cancel reservation
     */
    public boolean cancelReservation(Integer reservationId) {
        Reservations reservation = reservationDAO.findById(reservationId);
        
        if (reservation == null) {
            return false;
        }
        
        // Update reservation status
        boolean updated = reservationDAO.updateStatus(reservationId, "CANCELLED");
        
        if (updated && reservation.getTableId() != null) {
            // Release table
            tableDAO.updateStatus(reservation.getTableId().getTableId(), "AVAILABLE");
            RealtimeEventBus.broadcast("tables", "changed", "{\"source\":\"booking\",\"action\":\"cancel\"}");
            RealtimeEventBus.broadcast("booking", "changed", "{\"source\":\"booking\",\"action\":\"cancel\"}");
        }
        
        return updated;
    }
    
    /**
     * Get customer reservations
     */
    public List<Reservations> getCustomerReservations(Integer customerId) {
        return reservationDAO.findByCustomer(customerId);
    }
    
    /**
     * Get all available menu items
     */
    public List<MenuItems> getAvailableMenuItems() {
        return menuItemDAO.findAll();
    }

    // =========================================================================
    // Staff-specific methods
    // =========================================================================

    public List<Reservations> getReservationsByStatus(String status) {
        if (status == null || status.isBlank()) {
            status = "BOOKED";
        }
        return reservationDAO.findByStatus(status);
    }

    public boolean confirmReservation(Integer reservationId, Integer staffUserId) {
        boolean ok = reservationDAO.updateStatus(reservationId, "CONFIRMED");
        if (ok) {
            Reservations reservation = reservationDAO.findById(reservationId);
            if (reservation != null && reservation.getTableId() != null) {
                tableDAO.updateStatus(reservation.getTableId().getTableId(), "RESERVED");
            }
        }
        logger.info(String.format("AUDIT staff=%s action=confirm reservation=%d ok=%s", staffUserId, reservationId, ok));
        return ok;
    }

    public boolean cancelReservationWithReason(Integer reservationId, String reason, Integer staffUserId) {
        boolean ok = reservationDAO.updateStatus(reservationId, "CANCELLED");
        Reservations reservation = reservationDAO.findById(reservationId);
        if (ok && reservation != null && reservation.getTableId() != null) {
            tableDAO.updateStatus(reservation.getTableId().getTableId(), "AVAILABLE");
        }
        logger.info(String.format("AUDIT staff=%s action=cancel reservation=%d ok=%s reason=%s", staffUserId, reservationId, ok, reason));
        return ok;
    }

    public boolean markNoShow(Integer reservationId, Integer staffUserId) {
        boolean ok = reservationDAO.updateStatus(reservationId, "CANCELLED");
        Reservations reservation = reservationDAO.findById(reservationId);
        if (ok && reservation != null && reservation.getTableId() != null) {
            tableDAO.updateStatus(reservation.getTableId().getTableId(), "AVAILABLE");
        }
        logger.info(String.format("AUDIT staff=%s action=no_show reservation=%d ok=%s", staffUserId, reservationId, ok));
        return ok;
    }

    public String updateReservation(Integer reservationId, String newTime, String newTableIdStr, Integer staffUserId) {
        if ((newTime == null || newTime.isBlank()) && (newTableIdStr == null || newTableIdStr.isBlank())) {
            return "missing_params";
        }

        Reservations reservation = reservationDAO.findById(reservationId);
        if (reservation == null) {
            return "not_found";
        }

        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm");
        Date targetTime = reservation.getReservationTime();
        if (newTime != null && !newTime.isBlank()) {
            try {
                targetTime = fmt.parse(newTime);
            } catch (Exception ignored) {
            }
        }

        Integer targetTableId = reservation.getTableId() != null ? reservation.getTableId().getTableId() : null;
        if (newTableIdStr != null && !newTableIdStr.isBlank()) {
            try {
                targetTableId = Integer.valueOf(newTableIdStr);
            } catch (NumberFormatException ignored) {
            }
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(targetTime);
        cal.add(Calendar.MINUTE, -60);
        Date start = cal.getTime();
        cal.setTime(targetTime);
        cal.add(Calendar.MINUTE, 60);
        Date end = cal.getTime();

        List<Reservations> conflicts = reservationDAO.findByTableAndTimeRange(targetTableId, start, end);
        conflicts.removeIf(x -> x.getReservationId().equals(reservationId));
        if (!conflicts.isEmpty()) {
            return "conflict";
        }

        if (targetTableId != null
                && (reservation.getTableId() == null || !targetTableId.equals(reservation.getTableId().getTableId()))) {
            Tables table = new Tables();
            table.setTableId(targetTableId);
            reservation.setTableId(table);
        }
        reservation.setReservationTime(targetTime);

        boolean ok = reservationDAO.updateReservation(reservation);
        if (!ok) {
            return "update_failed";
        }

        logger.info(String.format("AUDIT staff=%s action=update reservation=%d time=%s table=%s",
                staffUserId, reservationId, newTime, newTableIdStr));
        return "ok";
    }
    
    /**
     * Result class for booking completion
     */
    public static class BookingResult {
        private final boolean success;
        private final String message;
        private final Reservations reservation;
        private final Orders order;
        private final Payments payment;
        
        public BookingResult(boolean success, String message, Reservations reservation, Orders order, Payments payment) {
            this.success = success;
            this.message = message;
            this.reservation = reservation;
            this.order = order;
            this.payment = payment;
        }
        
        public boolean isSuccess() {
            return success;
        }
        
        public String getMessage() {
            return message;
        }
        
        public Reservations getReservation() {
            return reservation;
        }
        
        public Orders getOrder() {
            return order;
        }
        
        public Payments getPayment() {
            return payment;
        }
    }

    public static class PaymentSnapshot {
        public final Integer orderId;
        public final Integer reservationId;
        public final Integer tableId;
        public final BigDecimal remainingAmount;

        public PaymentSnapshot(Integer orderId, Integer reservationId, Integer tableId, BigDecimal remainingAmount) {
            this.orderId = orderId;
            this.reservationId = reservationId;
            this.tableId = tableId;
            this.remainingAmount = remainingAmount;
        }
    }
}
