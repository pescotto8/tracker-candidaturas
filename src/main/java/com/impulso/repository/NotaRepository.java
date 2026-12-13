package com.impulso.repository;

import com.impulso.model.Nota;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Consultas JPQL y operaciones de persistencia de notas. */
public class NotaRepository {

    /** Notas de una oferta, de la más reciente a la más antigua. */
    public List<Nota> buscarPorOferta(EntityManager em, int idOferta) {
        return em.createQuery("select n from Nota n where n.oferta.id = :id order by n.fecha desc, n.id desc", Nota.class)
                .setParameter("id", idOferta)
                .getResultList();
    }

    public Optional<Nota> buscarPorId(EntityManager em, int id) {
        return Optional.ofNullable(em.find(Nota.class, id));
    }

    /** Inserta o actualiza; la oferta se resuelve por su identificador. */
    public Nota guardar(EntityManager em, Nota n, int idOferta) {
        n.setOferta(Referencias.oferta(em, idOferta));
        n.setContenido(n.getContenido().trim());
        if (n.getId() == 0) {
            em.persist(n);
            return n;
        }
        return em.merge(n);
    }

    public void eliminar(EntityManager em, int id) {
        Nota n = em.find(Nota.class, id);
        if (n != null) {
            n.getOferta().getNotas().remove(n);
            em.remove(n);
        }
    }
}
