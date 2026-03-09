package dao;

import jakarta.persistence.*;
import model.Suppliers;
import configs.JPAConfig;
import java.util.List;

/**
 * Data Access Object for Suppliers entity
 * Provides CRUD operations and custom queries for supplier management
 */
public class SupplierDAO {

    /**
     * Save a new supplier to the database
     * @param supplier The supplier entity to persist
     * @throws IllegalArgumentException if supplier name is null or empty
     */
    public void save(Suppliers supplier) {
        // Input validation
        if (supplier == null) {
            throw new IllegalArgumentException("Supplier cannot be null");
        }
        if (supplier.getName() == null || supplier.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier name is required");
        }
        if (supplier.getName().length() > 100) {
            throw new IllegalArgumentException("Supplier name cannot exceed 100 characters");
        }
        if (supplier.getCertification() != null && supplier.getCertification().length() > 100) {
            throw new IllegalArgumentException("Certification cannot exceed 100 characters");
        }

        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();
            em.persist(supplier);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Error saving supplier: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /**
     * Retrieve all suppliers from the database
     * @return List of all suppliers, ordered by name
     */
    public List<Suppliers> findAll() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery("SELECT s FROM Suppliers s ORDER BY s.name", Suppliers.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Find a supplier by ID
     * @param id The supplier ID
     * @return The supplier entity or null if not found
     */
    public Suppliers findById(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid supplier ID");
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.find(Suppliers.class, id);
        } finally {
            em.close();
        }
    }

    /**
     * Update an existing supplier
     * @param supplier The supplier entity with updated values
     * @throws IllegalArgumentException if validation fails
     */
    public void update(Suppliers supplier) {
        // Input validation
        if (supplier == null) {
            throw new IllegalArgumentException("Supplier cannot be null");
        }
        if (supplier.getSupplierId() == null || supplier.getSupplierId() <= 0) {
            throw new IllegalArgumentException("Invalid supplier ID");
        }
        if (supplier.getName() == null || supplier.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Supplier name is required");
        }
        if (supplier.getName().length() > 100) {
            throw new IllegalArgumentException("Supplier name cannot exceed 100 characters");
        }
        if (supplier.getCertification() != null && supplier.getCertification().length() > 100) {
            throw new IllegalArgumentException("Certification cannot exceed 100 characters");
        }

        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();
            em.merge(supplier);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Error updating supplier: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /**
     * Delete a supplier by ID
     * Note: Will fail if supplier has related inventory items
     * @param id The supplier ID to delete
     */
    public void delete(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid supplier ID");
        }

        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();
            Suppliers supplier = em.find(Suppliers.class, id);
            if (supplier != null) {
                em.remove(supplier);
            }
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw new RuntimeException("Error deleting supplier: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    /**
     * Find suppliers by certification
     * @param certification The certification to search for
     * @return List of suppliers with matching certification
     */
    public List<Suppliers> findByCertification(String certification) {
        if (certification == null || certification.trim().isEmpty()) {
            throw new IllegalArgumentException("Certification cannot be empty");
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT s FROM Suppliers s WHERE s.certification = :cert ORDER BY s.name", 
                Suppliers.class
            )
            .setParameter("cert", certification)
            .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Search suppliers by name (case-insensitive partial match)
     * @param name The name to search for
     * @return List of suppliers with matching names
     */
    public List<Suppliers> searchByName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return findAll();
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT s FROM Suppliers s WHERE LOWER(s.name) LIKE LOWER(:name) ORDER BY s.name", 
                Suppliers.class
            )
            .setParameter("name", "%" + name + "%")
            .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Get count of inventory items per supplier
     * @return List of Object arrays containing [supplierId, supplierName, inventoryCount]
     */
    public List<Object[]> getSuppliersWithInventoryCount() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT s.supplierId, s.name, COUNT(i.inventoryId) " +
                "FROM Suppliers s LEFT JOIN s.inventoryCollection i " +
                "GROUP BY s.supplierId, s.name " +
                "ORDER BY s.name",
                Object[].class
            )
            .getResultList();
        } finally {
            em.close();
        }
    }

    /**
     * Check if supplier name already exists (for validation)
     * @param name The supplier name to check
     * @param excludeId Optional ID to exclude from check (for updates)
     * @return true if name exists, false otherwise
     */
    public boolean isNameExists(String name, Integer excludeId) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }

        EntityManager em = JPAConfig.getEntityManager();
        try {
            String query = "SELECT COUNT(s) FROM Suppliers s WHERE LOWER(s.name) = LOWER(:name)";
            if (excludeId != null) {
                query += " AND s.supplierId != :id";
            }

            TypedQuery<Long> tq = em.createQuery(query, Long.class)
                    .setParameter("name", name.trim());
            
            if (excludeId != null) {
                tq.setParameter("id", excludeId);
            }

            return tq.getSingleResult() > 0;
        } finally {
            em.close();
        }
    }

    /**
     * Get suppliers with low stock items
     * @return List of suppliers that have inventory items with LOW or EXPIRED status
     */
    public List<Suppliers> getSuppliersWithLowStock() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT DISTINCT s FROM Suppliers s " +
                "JOIN s.inventoryCollection i " +
                "WHERE i.status IN ('LOW', 'EXPIRED') " +
                "ORDER BY s.name",
                Suppliers.class
            )
            .getResultList();
        } finally {
            em.close();
        }
    }
}
