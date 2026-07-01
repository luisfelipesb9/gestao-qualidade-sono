package br.com.gestaosono.dao;

import java.util.ArrayList;
import java.util.List;

import br.com.gestaosono.model.QualidadeSono;
import br.com.gestaosono.model.RegistroSono;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

public class RegistroSonoDAO {

    public List<RegistroSono> listarFiltrado(Long tagId, QualidadeSono qualidade) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            List<String> condicoes = new ArrayList<>();
            if (tagId != null) {
                condicoes.add("r.tag.id = :tagId");
            }
            if (qualidade != null) {
                condicoes.add("r.qualidade = :qualidade");
            }

            StringBuilder jpql = new StringBuilder(
                    "SELECT r FROM RegistroSono r LEFT JOIN FETCH r.tag");
            if (!condicoes.isEmpty()) {
                jpql.append(" WHERE ").append(String.join(" AND ", condicoes));
            }
            jpql.append(" ORDER BY r.dataHoraDormir DESC");

            TypedQuery<RegistroSono> query = em.createQuery(jpql.toString(), RegistroSono.class);
            if (tagId != null) {
                query.setParameter("tagId", tagId);
            }
            if (qualidade != null) {
                query.setParameter("qualidade", qualidade);
            }
            return query.getResultList();
        } finally {
            em.close();
        }
    }

    public RegistroSono buscar(Long id) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.find(RegistroSono.class, id);
        } finally {
            em.close();
        }
    }

    /**
     * Verifica se existe ao menos um RegistroSono associado à tag informada.
     */
    public boolean existemPorTag(Long tagId) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Long> query = em.createQuery(
                    "SELECT COUNT(r) FROM RegistroSono r WHERE r.tag.id = :tagId", Long.class);
            query.setParameter("tagId", tagId);
            return query.getSingleResult() > 0;
        } finally {
            em.close();
        }
    }

    public void salvar(RegistroSono r) {
        JPAUtil.inTransaction(em -> {
            if (r.getId() == null) {
                em.persist(r);
            } else {
                em.merge(r);
            }
        });
    }

    public void excluir(Long id) {
        JPAUtil.inTransaction(em -> {
            RegistroSono r = em.find(RegistroSono.class, id);
            if (r != null) {
                em.remove(r);
            }
        });
    }
}
