package com.impulso.repository;

import com.impulso.model.Entrevista;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Consultas JPQL y operaciones de persistencia de entrevistas. */
public class EntrevistaRepository {

    public List<Entrevista> buscarPorOferta(EntityManager em, int idOferta) {
        return em.createQuery("select en from Entrevista en where en.oferta.id = :id order by en.fecha, en.hora",
                        Entrevista.class)
                .setParameter("id", idOferta)
                .getResultList();
    }

    public Optional<Entrevista> buscarPorId(EntityManager em, int id) {
        return Optional.ofNullable(em.find(Entrevista.class, id));
    }

    /** Inserta o actualiza; la oferta se resuelve por su identificador. */
    public Entrevista guardar(EntityManager em, Entrevista e) {
        e.setOferta(Referencias.oferta(em, e.getIdOferta()));
        e.setNotas(EmpresaRepository.vacioANull(e.getNotas()));
        if (e.getId() == 0) {
            em.persist(e);
            return e;
        }
        return em.merge(e);
    }

    public void eliminar(EntityManager em, int id) {
        Entrevista e = em.find(Entrevista.class, id);
        if (e != null) {
            e.getOferta().getEntrevistas().remove(e);
            em.remove(e);
        }
    }
}
