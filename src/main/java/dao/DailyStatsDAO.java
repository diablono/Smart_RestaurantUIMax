package dao;

import configs.JPAConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import jakarta.persistence.TypedQuery;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import model.DailyStats;

/**
 * Data Access Object for DailyStats entity
 * Handles CRUD operations and custom queries for daily statistics
 */
public class DailyStatsDAO extends GenericDAO<DailyStats> {
    
    public DailyStatsDAO() {
        super(DailyStats.class);
    }
    
    /**
     * Find daily stats by specific date
     */
    public DailyStats findByStatDate(Date statDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<DailyStats> query = em.createNamedQuery("DailyStats.findByStatDate", DailyStats.class);
            query.setParameter("statDate", statDate);
            List<DailyStats> results = query.getResultList();
            return results.isEmpty() ? null : results.get(0);
        } finally {
            em.close();
        }
    }
    
    /**
     * Get all daily statistics
     */
    public List<DailyStats> findAll() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<DailyStats> query = em.createNamedQuery("DailyStats.findAll", DailyStats.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get daily stats for a date range (for forecasting training data)
     * Returns data ordered by date ascending
     */
    public List<DailyStats> findByDateRange(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT d FROM DailyStats d WHERE d.statDate >= :startDate " +
                         "AND d.statDate <= :endDate ORDER BY d.statDate ASC";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get the most recent N days of statistics
     * Used for short-term forecasting (Level 1 & 2)
     */
    public List<DailyStats> findRecentDays(int days) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT d FROM DailyStats d ORDER BY d.statDate DESC LIMIT :days";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("days", days);
            List<DailyStats> results = query.getResultList();
            
            // Reverse to get ascending order
            List<DailyStats> ascending = new ArrayList<>();
            for (int i = results.size() - 1; i >= 0; i--) {
                ascending.add(results.get(i));
            }
            return ascending;
        } finally {
            em.close();
        }
    }
    
    /**
     * Get daily stats by day of week for seasonal analysis
     * Used for Level 2: Seasonal Moving Average
     */
    public List<DailyStats> findByDayOfWeek(int dayOfWeek, Date sinceDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT d FROM DailyStats d WHERE DAYOFWEEK(d.statDate) = :dayOfWeek " +
                         "AND d.statDate >= :sinceDate ORDER BY d.statDate ASC";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("dayOfWeek", dayOfWeek);
            query.setParameter("sinceDate", sinceDate);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Get same-weekday history for target date from previous years.
     * Example: target is Saturday => return historical Saturdays in lookback window.
     */
    public List<DailyStats> findSameWeekdayHistory(Date targetDate, int lookbackYears) {
        if (targetDate == null) {
            return new ArrayList<>();
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            Calendar targetCal = Calendar.getInstance();
            targetCal.setTime(targetDate);
            int targetDow = targetCal.get(Calendar.DAY_OF_WEEK);

            Calendar startCal = (Calendar) targetCal.clone();
            startCal.add(Calendar.YEAR, -Math.max(1, lookbackYears));

            String jpql = "SELECT d FROM DailyStats d " +
                         "WHERE FUNCTION('DAYOFWEEK', d.statDate) = :targetDow " +
                         "AND d.statDate < :targetDate " +
                         "AND d.statDate >= :startDate " +
                         "ORDER BY d.statDate DESC";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("targetDow", targetDow);
            query.setParameter("targetDate", targetDate);
            query.setParameter("startDate", startCal.getTime());
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Get the most recent same-weekday records before the target date.
     */
    public List<DailyStats> findRecentSameWeekday(Date targetDate, int maxRecords) {
        if (targetDate == null) {
            return new ArrayList<>();
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            Calendar targetCal = Calendar.getInstance();
            targetCal.setTime(targetDate);
            int targetDow = targetCal.get(Calendar.DAY_OF_WEEK);

            String jpql = "SELECT d FROM DailyStats d " +
                         "WHERE FUNCTION('DAYOFWEEK', d.statDate) = :targetDow " +
                         "AND d.statDate < :targetDate " +
                         "ORDER BY d.statDate DESC";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("targetDow", targetDow);
            query.setParameter("targetDate", targetDate);
            query.setMaxResults(Math.max(1, maxRecords));
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Get month/year context records around the target month from previous years.
     * This is a tertiary fallback when same-weekday data is sparse.
     */
    public List<DailyStats> findMonthYearContext(Date targetDate, int lookbackYears) {
        if (targetDate == null) {
            return new ArrayList<>();
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            Calendar targetCal = Calendar.getInstance();
            targetCal.setTime(targetDate);
            int targetMonth = targetCal.get(Calendar.MONTH) + 1;

            Calendar startCal = (Calendar) targetCal.clone();
            startCal.add(Calendar.YEAR, -Math.max(1, lookbackYears));

            String jpql = "SELECT d FROM DailyStats d " +
                         "WHERE FUNCTION('MONTH', d.statDate) = :targetMonth " +
                         "AND d.statDate < :targetDate " +
                         "AND d.statDate >= :startDate " +
                         "ORDER BY d.statDate DESC";
            TypedQuery<DailyStats> query = em.createQuery(jpql, DailyStats.class);
            query.setParameter("targetMonth", targetMonth);
            query.setParameter("targetDate", targetDate);
            query.setParameter("startDate", startCal.getTime());
            return query.getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get peak flag statistics for a date range
     * Helps identify high-demand periods
     */
    public List<DailyStats> findPeakDays(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            TypedQuery<DailyStats> query = em.createNamedQuery("DailyStats.findByPeakFlag", DailyStats.class);
            query.setParameter("peakFlag", true);
            List<DailyStats> allResults = query.getResultList();
            
            // Filter by date range in memory
            List<DailyStats> filtered = new ArrayList<>();
            for (DailyStats stat : allResults) {
                if (stat.getStatDate().compareTo(startDate) >= 0 && 
                    stat.getStatDate().compareTo(endDate) <= 0) {
                    filtered.add(stat);
                }
            }
            return filtered;
        } finally {
            em.close();
        }
    }
    
    /**
     * Calculate average guest count for a date range
     */
    public Double getAverageGuestCount(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT AVG(d.guestCount) FROM DailyStats d " +
                         "WHERE d.statDate >= :startDate AND d.statDate <= :endDate";
            Query query = em.createQuery(jpql);
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            Object result = query.getSingleResult();
            return result != null ? ((Number) result).doubleValue() : 0.0;
        } finally {
            em.close();
        }
    }
    
    /**
     * Calculate average revenue for a date range
     */
    public BigDecimal getAverageRevenue(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT AVG(d.totalRevenue) FROM DailyStats d " +
                         "WHERE d.statDate >= :startDate AND d.statDate <= :endDate";
            Query query = em.createQuery(jpql);
            query.setParameter("startDate", startDate);
            query.setParameter("endDate", endDate);
            Object result = query.getSingleResult();
            return result != null ? new BigDecimal(result.toString()) : BigDecimal.ZERO;
        } finally {
            em.close();
        }
    }
    
    /**
     * Get total days with data (for checking data availability)
     */
    public long getTotalDataPoints() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpql = "SELECT COUNT(d) FROM DailyStats d";
            Query query = em.createQuery(jpql);
            return (Long) query.getSingleResult();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get date range of available data
     * Returns array: [earliestDate, latestDate]
     */
    public Date[] getDataDateRange() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            String jpqlMin = "SELECT MIN(d.statDate) FROM DailyStats d";
            String jpqlMax = "SELECT MAX(d.statDate) FROM DailyStats d";
            
            Query queryMin = em.createQuery(jpqlMin);
            Query queryMax = em.createQuery(jpqlMax);
            
            Date minDate = (Date) queryMin.getSingleResult();
            Date maxDate = (Date) queryMax.getSingleResult();
            
            return new Date[] {minDate, maxDate};
        } finally {
            em.close();
        }
    }
    
    /**
     * Calculate standard deviation of guest count (for volatility analysis)
     */
    public Double getGuestCountStdDev(Date startDate, Date endDate) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            List<DailyStats> stats = findByDateRange(startDate, endDate);
            if (stats.isEmpty()) return 0.0;
            
            double avg = getAverageGuestCount(startDate, endDate);
            double sumSquaredDiff = 0;
            
            for (DailyStats stat : stats) {
                if (stat.getGuestCount() != null) {
                    double diff = stat.getGuestCount() - avg;
                    sumSquaredDiff += diff * diff;
                }
            }
            
            return Math.sqrt(sumSquaredDiff / stats.size());
        } finally {
            em.close();
        }
    }
}
