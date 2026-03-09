package dao;

import jakarta.persistence.*;
import model.Food;
import java.util.List;
import configs.JPAConfig;

public class FoodDAO {

    public void save(Food food) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.persist(food);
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

    public List<Food> findAll() {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.createQuery("SELECT f FROM Food f ORDER BY f.id DESC", Food.class)
                    .getResultList();
        } finally {
            em.close();
        }
    }

    public Food findById(Long id) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            return em.find(Food.class, id);
        } finally {
            em.close();
        }
    }

    public Food findFirstByName(String name) {
        EntityManager em = JPAConfig.getEntityManager();
        try {
            List<Food> rows = em.createQuery(
                    "SELECT f FROM Food f WHERE LOWER(f.name) = :name ORDER BY f.id DESC",
                    Food.class
            )
            .setParameter("name", name == null ? "" : name.trim().toLowerCase())
            .setMaxResults(1)
            .getResultList();
            return rows.isEmpty() ? null : rows.get(0);
        } finally {
            em.close();
        }
    }

    public void update(Food food) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            em.merge(food);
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

    public void delete(Long id) {
        EntityManager em = JPAConfig.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            Food food = em.find(Food.class, id);
            if (food != null) {
                em.remove(food);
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
}