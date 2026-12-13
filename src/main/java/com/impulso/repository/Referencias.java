package com.impulso.repository;

import com.impulso.db.DataAccessException;
import com.impulso.model.Empresa;
import com.impulso.model.Oferta;
import jakarta.persistence.EntityManager;

/** Resuelve entidades padre por identificador comprobando que siguen existiendo. */
final class Referencias {

    private Referencias() {
    }

    static Empresa empresa(EntityManager em, int id) {
        Empresa e = em.find(Empresa.class, id);
        if (e == null) {
            throw new DataAccessException("La empresa seleccionada ya no existe.");
        }
        return e;
    }

    static Oferta oferta(EntityManager em, int id) {
        Oferta o = em.find(Oferta.class, id);
        if (o == null) {
            throw new DataAccessException("La candidatura seleccionada ya no existe.");
        }
        return o;
    }
}
