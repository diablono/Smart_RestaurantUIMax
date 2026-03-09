package dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import configs.JPAConfig;
import model.MenuItems;

public class MenuItemDAO {

    public void save(MenuItems menuItem) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(menuItem);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public List<MenuItems> findAll() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery("SELECT m FROM MenuItems m ORDER BY m.menuItemId DESC", MenuItems.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public MenuItems findById(Integer id) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.find(MenuItems.class, id);
        } finally {
            em.close();
        }
    }

    public MenuItems findFirstByName(String name) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            List<MenuItems> rows = em.createQuery(
                    "SELECT m FROM MenuItems m WHERE LOWER(m.name) = :name ORDER BY m.menuItemId DESC",
                    MenuItems.class
            )
            .setParameter("name", name == null ? "" : name.trim().toLowerCase())
            .setMaxResults(1)
            .getResultList();

            return rows.isEmpty() ? null : rows.get(0);
        } finally {
            em.close();
        }
    }

    public void update(MenuItems menuItem) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(menuItem);
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public void delete(Integer id) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            MenuItems menuItem = em.find(MenuItems.class, id);
            if (menuItem != null) {
                em.remove(menuItem);
            }
            tx.commit();
        } catch (RuntimeException e) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public List<MenuItems> findByKeywordAndStatus(String keyword, String status) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder("SELECT m FROM MenuItems m WHERE 1=1");
            if (keyword != null && !keyword.trim().isEmpty()) {
                jpql.append(" AND LOWER(m.name) LIKE :keyword");
            }
            if (status != null && !status.trim().isEmpty()) {
                jpql.append(" AND m.status = :status");
            }
            jpql.append(" ORDER BY m.menuItemId DESC");

            TypedQuery<MenuItems> query = em.createQuery(jpql.toString(), MenuItems.class);
            if (keyword != null && !keyword.trim().isEmpty()) {
                query.setParameter("keyword", "%" + keyword.trim().toLowerCase() + "%");
            }
            if (status != null && !status.trim().isEmpty()) {
                query.setParameter("status", status.trim().toUpperCase());
            }

            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public List<MenuItems> findAvailable() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT m FROM MenuItems m WHERE m.status = :status ORDER BY m.menuItemId DESC",
                MenuItems.class
            )
            .setParameter("status", "AVAILABLE")
            .getResultList();
        } finally {
            em.close();
        }
    }
    
    /**
     * Get top selling items with order count
     */
    public List<java.util.Map<String, Object>> getTopSellingItems(int limit) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            List<Object[]> results = em.createQuery(
                "SELECT m.name, m.menuItemId, COUNT(oi.orderItemId) as orderCount " +
                "FROM MenuItems m JOIN m.orderItemsCollection oi " +
                "GROUP BY m.menuItemId, m.name " +
                "ORDER BY orderCount DESC",
                Object[].class
            )
            .setMaxResults(limit)
            .getResultList();
            
            List<Map<String, Object>> topItems = new ArrayList<>();
            for (Object[] row : results) {
                Map<String, Object> item = new HashMap<>();
                item.put("itemName", row[0]);
                item.put("itemId", row[1]);
                item.put("orderCount", row[2]);
                topItems.add(item);
            }
            return topItems;
        } finally {
            em.close();
        }
    }
    
    /**
     * Get low stock items (mock - can be enhanced with inventory)
     */
    public List<MenuItems> getLowStockItems(int limit) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery(
                "SELECT m FROM MenuItems m WHERE m.status = 'AVAILABLE' ORDER BY m.menuItemId DESC",
                MenuItems.class
            )
            .setMaxResults(limit)
            .getResultList();
        } finally {
            em.close();
        }
    }
}

