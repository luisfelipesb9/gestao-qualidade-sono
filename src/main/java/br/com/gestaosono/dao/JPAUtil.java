package br.com.gestaosono.dao;

import java.util.function.Consumer;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class JPAUtil {

    private static final EntityManagerFactory emf =
            Persistence.createEntityManagerFactory("gestaosonoPU");

    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    /**
     * Encapsula o boilerplate transacional: abre um EntityManager, inicia a
     * transação, executa a ação informada e faz commit. Em caso de erro,
     * desfaz a transação (rollback) e relança a exceção. O EntityManager é
     * sempre fechado ao final.
     */
    public static void inTransaction(Consumer<EntityManager> acao) {
        EntityManager em = getEntityManager();
        try {
            em.getTransaction().begin();
            acao.accept(em);
            em.getTransaction().commit();
        } catch (RuntimeException e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public static void close() {
        if (emf.isOpen()) {
            emf.close();
        }
    }
}
