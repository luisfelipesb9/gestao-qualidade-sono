package br.com.gestaosono.dao;

import java.util.List;

import br.com.gestaosono.model.Tag;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

public class TagDAO {

    public List<Tag> listar() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Tag> query =
                    em.createQuery("SELECT t FROM Tag t ORDER BY t.nome", Tag.class);
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public Tag buscar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(Tag.class, id);
        } finally {
            em.close();
        }
    }

    public void salvar(Tag t) {
        JPAUtil.inTransaction(em -> {
            if (t.getId() == null) {
                em.persist(t);
            } else {
                em.merge(t);
            }
        });
    }

    public void excluir(Long id) {
        JPAUtil.inTransaction(em -> {
            Tag t = em.find(Tag.class, id);
            if (t != null) {
                em.remove(t);
            }
        });
    }
}
