package dao;

import configs.JPAConfig;
import jakarta.persistence.EntityManager;
import model.Payments;
import model.Orders;
import java.math.BigDecimal;
import java.util.Date;
import service.BookingService;

public class PaymentDAO extends GenericDAO<Payments> {

    public PaymentDAO() {
        super(Payments.class);
    }

    /**
     * Create payment with deposit
     */
    public Payments createPayment(Orders order, BigDecimal totalAmount, Integer depositPercentage, String paymentMethod, String transferReference) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();
            
            // Calculate deposit and remaining amounts
            BigDecimal depositAmount = totalAmount.multiply(new BigDecimal(depositPercentage))
                                                  .divide(new BigDecimal(100));
            BigDecimal remainingAmount = totalAmount.subtract(depositAmount);
            
            Payments payment = new Payments();
            payment.setOrderId(order);
            payment.setAmount(totalAmount);
            payment.setDepositPercentage(depositPercentage);
            payment.setDepositAmount(depositAmount);
            payment.setRemainingAmount(remainingAmount);
            payment.setPaymentMethod(paymentMethod);
            payment.setPaymentTime(new Date());
            payment.setTransferReference(transferReference);
            payment.setPaymentStatus("PENDING");
            
            em.persist(payment);
            em.getTransaction().commit();
            
            return payment;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            e.printStackTrace();
            return null;
        } finally {
            em.close();
        }
    }

    /**
     * Complete remaining payment
     */
    public boolean completePayment(Integer paymentId) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();
            
            Payments payment = em.find(Payments.class, paymentId);
            if (payment != null && "PARTIAL".equals(payment.getPaymentStatus())) {
                payment.setPaymentStatus("COMPLETED");
                payment.setRemainingAmount(BigDecimal.ZERO);
                em.merge(payment);
                em.getTransaction().commit();
                return true;
            }
            
            em.getTransaction().rollback();
            return false;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            e.printStackTrace();
            return false;
        } finally {
            em.close();
        }
    }

    /**
     * Find payment by order
     */
    public Payments findByOrder(Integer orderId) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT p FROM Payments p WHERE p.orderId.orderId = :orderId",
                Payments.class
            )
            .setParameter("orderId", orderId)
            .getSingleResult();
        } catch (Exception e) {
            return null;
        } finally {
            em.close();
        }
    }

    public Payments findByTransferReference(String transferReference) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT p FROM Payments p WHERE p.transferReference = :transferReference",
                    Payments.class
            )
            .setParameter("transferReference", transferReference)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);
        } finally {
            em.close();
        }
    }

    public boolean markPaymentSuccessByReference(String transferReference, BigDecimal paidAmount) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();
            Payments payment = em.createQuery(
                    "SELECT p FROM Payments p WHERE p.transferReference = :transferReference",
                    Payments.class
            )
            .setParameter("transferReference", transferReference)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);

            if (payment == null) {
                em.getTransaction().rollback();
                return false;
            }

            BigDecimal currentRemaining = payment.getRemainingAmount() == null ? BigDecimal.ZERO : payment.getRemainingAmount();
            BigDecimal nextRemaining = currentRemaining.subtract(paidAmount);
            if (nextRemaining.compareTo(BigDecimal.ZERO) < 0) {
                nextRemaining = BigDecimal.ZERO;
            }

            payment.setRemainingAmount(nextRemaining);
            if (nextRemaining.compareTo(BigDecimal.ZERO) == 0) {
                payment.setPaymentStatus("COMPLETED");
            } else {
                payment.setPaymentStatus("PARTIAL");
            }
            payment.setPaymentTime(new Date());

            em.merge(payment);
            em.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            e.printStackTrace();
            return false;
        } finally {
            em.close();
        }
    }

    public boolean markPaymentFailedByReference(String transferReference) {
        return updatePaymentStatusByReference(transferReference, "FAILED");
    }

    public boolean markPaymentExpiredByReference(String transferReference) {
        return updatePaymentStatusByReference(transferReference, "EXPIRED");
    }

    private boolean updatePaymentStatusByReference(String transferReference, String status) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            em.getTransaction().begin();
            Payments payment = em.createQuery(
                    "SELECT p FROM Payments p WHERE p.transferReference = :transferReference",
                    Payments.class
            )
            .setParameter("transferReference", transferReference)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);

            if (payment == null) {
                em.getTransaction().rollback();
                return false;
            }

            if ("COMPLETED".equalsIgnoreCase(payment.getPaymentStatus())) {
                em.getTransaction().rollback();
                return false;
            }

            payment.setPaymentStatus(status);
            payment.setPaymentTime(new Date());
            em.merge(payment);
            em.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            e.printStackTrace();
            return false;
        } finally {
            em.close();
        }
    }

    public BookingService.PaymentSnapshot getSnapshotByTransferReference(String transferReference) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            Payments payment = em.createQuery(
                    "SELECT p FROM Payments p " +
                    "JOIN FETCH p.orderId o " +
                    "LEFT JOIN FETCH o.reservationId r " +
                    "LEFT JOIN FETCH o.tableId t " +
                    "WHERE p.transferReference = :transferReference",
                    Payments.class
            )
            .setParameter("transferReference", transferReference)
            .setMaxResults(1)
            .getResultStream()
            .findFirst()
            .orElse(null);

            if (payment == null || payment.getOrderId() == null) {
                return null;
            }

            Integer orderId = payment.getOrderId().getOrderId();
            Integer reservationId = payment.getOrderId().getReservationId() != null
                    ? payment.getOrderId().getReservationId().getReservationId()
                    : null;
            Integer tableId = payment.getOrderId().getTableId() != null
                    ? payment.getOrderId().getTableId().getTableId()
                    : null;

            return new BookingService.PaymentSnapshot(orderId, reservationId, tableId, payment.getRemainingAmount());
        } finally {
            em.close();
        }
    }
}
