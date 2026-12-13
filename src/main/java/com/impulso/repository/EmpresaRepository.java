package com.impulso.repository;

import com.impulso.model.Empresa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Consultas JPQL y operaciones de persistencia de empresas. */
public class EmpresaRepository {

    private static final String CON_CONTEO =
            "select e as empresa, count(o) as num from Empresa e left join e.ofertas o ";

    public List<Empresa> buscar(EntityManager em, String texto) {
        boolean hayTexto = texto != null && !texto.isBlank();
        String jpql = CON_CONTEO
                + (hayTexto ? "where lower(e.nombre) like :t or lower(e.sector) like :t or lower(e.web) like :t " : "")
                + "group by e order by e.fechaRegistro, e.id";
        var query = em.createQuery(jpql, Tuple.class);
        if (hayTexto) {
            query.setParameter("t", "%" + texto.trim().toLowerCase() + "%");
        }
        return mapear(query.getResultList());
    }

    public Optional<Empresa> buscarPorId(EntityManager em, int id) {
        var filas = em.createQuery(CON_CONTEO + "where e.id = :id group by e", Tuple.class)
                .setParameter("id", id)
                .getResultList();
        return mapear(filas).stream().findFirst();
    }

    public Optional<Empresa> buscarPorNombre(EntityManager em, String nombre) {
        var filas = em.createQuery(CON_CONTEO + "where lower(e.nombre) = :n group by e", Tuple.class)
                .setParameter("n", nombre.trim().toLowerCase())
                .getResultList();
        return mapear(filas).stream().findFirst();
    }

    /** Indica si otra empresa distinta de {@code idActual} ya usa ese nombre. */
    public boolean existeNombre(EntityManager em, String nombre, int idActual) {
        Long n = em.createQuery("select count(e) from Empresa e where lower(e.nombre) = :n and e.id <> :id", Long.class)
                .setParameter("n", nombre.trim().toLowerCase())
                .setParameter("id", idActual)
                .getSingleResult();
        return n > 0;
    }

    /** Inserta o actualiza según tenga identificador, y devuelve la entidad gestionada. */
    public Empresa guardar(EntityManager em, Empresa e) {
        normalizar(e);
        if (e.getId() == 0) {
            em.persist(e);
            return e;
        }
        return em.merge(e);
    }

    /** Borra la empresa; la cascada elimina sus ofertas (con entrevistas y notas) y sus contactos. */
    public void eliminar(EntityManager em, int id) {
        Empresa e = em.find(Empresa.class, id);
        if (e != null) {
            em.remove(e);
        }
    }

    private static void normalizar(Empresa e) {
        e.setNombre(e.getNombre().trim());
        e.setSector(e.getSector().trim());
        e.setWeb(vacioANull(e.getWeb()));
    }

    static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static List<Empresa> mapear(List<Tuple> filas) {
        List<Empresa> out = new ArrayList<>();
        for (Tuple t : filas) {
            Empresa e = t.get("empresa", Empresa.class);
            e.setNumCandidaturas(t.get("num", Long.class).intValue());
            out.add(e);
        }
        return out;
    }
}
