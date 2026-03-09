package dao;

import configs.JPAConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import java.util.Date;
import java.util.List;
import model.Predictions;

/**
 * Data Access Object for Predictions entity
 * Handles CRUD operations and queries for prediction records
 */
public class PredictionsDAO extends GenericDAO<Predictions> {
    
    public PredictionsDAO() {
        super(Predictions.class);
    }
    
    /**
     * Find prediction by ID
     */
    public Predictions findById(Integer predictionId) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<Predictions> query = em.createNamedQuery("Predictions.findByPredictionId", Predictions.class);
            query.setParameter("predictionId", predictionId);
            List<Predictions> results = query.getResultList();
            return results.isEmpty() ? null : results.get(0);
        } finally {
            em.close();
        }
    }
    
    /**
     * Get all predictions
     */
    public List<Predictions> findAll() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<Predictions> query = em.createNamedQuery("Predictions.findAll", Predictions.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Find predictions by prediction date
     */
    public List<Predictions> findByPredictionDate(Date predictionDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<Predictions> query = em.createNamedQuery("Predictions.findByPredictionDate", Predictions.class);
            query.setParameter("predictionDate", predictionDate);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Find predictions by method used
     * Useful for comparing different forecasting algorithms
     */
    public List<Predictions> findByMethod(String method) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<Predictions> query = em.createNamedQuery("Predictions.findByMethod", Predictions.class);
            query.setParameter("method", method);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Find predictions for a date range
     */
    public List<Predictions> findByDateRange(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT p FROM Predictions p WHERE p.predictionDate >= :startDate " +
                         "AND p.predictionDate <= :endDate ORDER BY p.predictionDate ASC";
            TypedQuery<Predictions> query = em.createQuery(jpql, Predictions.class);
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get the most recent N prediction days
     */
    public List<Predictions> findRecentDays(int days) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT p FROM Predictions p ORDER BY p.predictionDate DESC LIMIT :days";
            TypedQuery<Predictions> query = em.createQuery(jpql, Predictions.class);
            query.setParameter("days", days);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get the latest predictions for the next N days
     * Useful for dashboard display
     */
    public List<Predictions> getLatestPredictionsForNextDays(int days) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT p FROM Predictions p WHERE p.predictionDate >= CURDATE() " +
                         "AND p.predictionDate <= DATE_ADD(CURDATE(), INTERVAL :days DAY) " +
                         "ORDER BY p.predictionDate ASC, p.createdAt DESC";
            TypedQuery<Predictions> query = em.createQuery(jpql, Predictions.class);
            query.setParameter("days", days);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Delete predictions older than specified date
     * Cleanup operation to prevent table bloat
     */
    public int deleteOlderThan(Date date) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "DELETE FROM Predictions p WHERE p.predictionDate < :date";
            Query query = em.createQuery(jpql);
            query.setParameter("date", date);
            em.getTransaction().begin();
            int result = query.executeUpdate();
            em.getTransaction().commit();
            return result;
        } catch (Exception e) {
            em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }
    
    /**
     * Get count of predictions for a specific date
     */
    public long countByDate(Date predictionDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT COUNT(p) FROM Predictions p WHERE p.predictionDate = :date";
            Query query = em.createQuery(jpql);
            query.setParameter("date", predictionDate);
            return (Long) query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get predictions for comparison of different methods for same date
     */
    public List<Predictions> findByDateAndMethods(Date predictionDate, List<String> methods) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT p FROM Predictions p WHERE p.predictionDate = :date " +
                         "AND p.method IN :methods ORDER BY p.createdAt DESC";
            TypedQuery<Predictions> query = em.createQuery(jpql, Predictions.class);
            query.setParameter("date", predictionDate);
            query.setParameter("methods", methods);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
}
