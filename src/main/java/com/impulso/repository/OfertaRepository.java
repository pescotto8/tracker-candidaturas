package com.impulso.repository;

import com.impulso.db.DataAccessException;
import com.impulso.model.Empresa;
import com.impulso.model.Estado;
import com.impulso.model.Oferta;
import com.impulso.model.OfertaFilter;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Persistencia de ofertas. Los filtros combinables se construyen con la Criteria API;
 * el resto de consultas usan JPQL.
 */
public class OfertaRepository {

    /** Predicados dinámicos: cualquier campo del filtro a null se ignora. */
    private List<Predicate> predicados(CriteriaBuilder cb, Root<Oferta> o, Join<Oferta, Empresa> e, OfertaFilter f) {
        List<Predicate> out = new ArrayList<>();
        if (f.texto != null && !f.texto.isBlank()) {
            String t = f.texto.trim();
            String like = "%" + t.toLowerCase() + "%";
            Predicate porTexto = cb.or(
                    cb.like(cb.lower(o.get("titulo")), like),
                    cb.like(cb.lower(e.get("nombre")), like));
            if (t.matches("\\d{1,9}")) {
                porTexto = cb.or(porTexto, cb.equal(o.get("id"), Integer.valueOf(t)));
            }
            out.add(porTexto);
        }
        if (f.idEmpresa != null) {
            out.add(cb.equal(e.get("id"), f.idEmpresa));
        }
        if (f.estado != null) {
            out.add(cb.equal(o.get("estado"), f.estado));
        }
        if (f.desde != null) {
            out.add(cb.greaterThanOrEqualTo(o.<LocalDate>get("fechaPostulacion"), f.desde));
        }
        if (f.hasta != null) {
            out.add(cb.lessThanOrEqualTo(o.<LocalDate>get("fechaPostulacion"), f.hasta));
        }
        if (f.salarioMin != null) {
            out.add(cb.greaterThanOrEqualTo(o.<Double>get("salario"), f.salarioMin));
        }
        if (f.salarioMax != null) {
            out.add(cb.lessThanOrEqualTo(o.<Double>get("salario"), f.salarioMax));
        }
        return out;
    }

    public int contar(EntityManager em, OfertaFilter f) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> cq = cb.createQuery(Long.class);
        Root<Oferta> o = cq.from(Oferta.class);
        Join<Oferta, Empresa> e = o.join("empresa");
        cq.select(cb.count(o)).where(predicados(cb, o, e, f).toArray(new Predicate[0]));
        return em.createQuery(cq).getSingleResult().intValue();
    }

    /** Página de resultados, más recientes primero. */
    public List<Oferta> buscar(EntityManager em, OfertaFilter f, int limit, int offset) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Oferta> cq = cb.createQuery(Oferta.class);
        Root<Oferta> o = cq.from(Oferta.class);
        Join<Oferta, Empresa> e = o.join("empresa");
        cq.select(o)
          .where(predicados(cb, o, e, f).toArray(new Predicate[0]))
          .orderBy(cb.desc(o.get("fechaPostulacion")), cb.desc(o.get("id")));
        return em.createQuery(cq).setFirstResult(offset).setMaxResults(limit).getResultList();
    }

    public int total(EntityManager em) {
        return em.createQuery("select count(o) from Oferta o", Long.class).getSingleResult().intValue();
    }

    /** Indica si la empresa ya tiene una candidatura con ese título y esa fecha de postulación. */
    public boolean existe(EntityManager em, int idEmpresa, String titulo, LocalDate fechaPostulacion) {
        Long n = em.createQuery("select count(o) from Oferta o where o.empresa.id = :emp "
                        + "and lower(o.titulo) = :titulo and o.fechaPostulacion = :fecha", Long.class)
                .setParameter("emp", idEmpresa)
                .setParameter("titulo", titulo.trim().toLowerCase())
                .setParameter("fecha", fechaPostulacion)
                .getSingleResult();
        return n > 0;
    }

    public Optional<Oferta> buscarPorId(EntityManager em, int id) {
        return Optional.ofNullable(em.find(Oferta.class, id));
    }

    public List<Oferta> buscarPorEmpresa(EntityManager em, int idEmpresa) {
        return em.createQuery("select o from Oferta o join fetch o.empresa where o.empresa.id = :id order by o.id desc",
                        Oferta.class)
                .setParameter("id", idEmpresa)
                .getResultList();
    }

    /** Inserta o actualiza; la empresa se resuelve por su identificador. */
    public Oferta guardar(EntityManager em, Oferta o) {
        o.setEmpresa(Referencias.empresa(em, o.getIdEmpresa()));
        o.setTitulo(o.getTitulo().trim());
        o.setDescripcion(EmpresaRepository.vacioANull(o.getDescripcion()));
        o.setEnlace(EmpresaRepository.vacioANull(o.getEnlace()));
        if (o.getId() == 0) {
            em.persist(o);
            return o;
        }
        Oferta actual = em.find(Oferta.class, o.getId());
        if (actual == null) {
            throw new DataAccessException("La candidatura ya no existe.");
        }
        actual.setEmpresa(o.getEmpresa());
        actual.setTitulo(o.getTitulo());
        actual.setDescripcion(o.getDescripcion());
        actual.setEstado(o.getEstado());
        actual.setFechaPostulacion(o.getFechaPostulacion());
        actual.setEnlace(o.getEnlace());
        actual.setSalario(o.getSalario());
        return actual;
    }

    public void cambiarEstado(EntityManager em, int idOferta, Estado estado) {
        Oferta o = Referencias.oferta(em, idOferta);
        o.setEstado(estado);
    }

    public void eliminar(EntityManager em, int id) {
        Oferta o = em.find(Oferta.class, id);
        if (o != null) {
            o.getEmpresa().getOfertas().remove(o);
            em.remove(o);
        }
    }

    // ---------- Estadísticas (agrupaciones sobre el mismo filtro que el listado) ----------

    /** Candidaturas por empresa, de más a menos. */
    public Map<String, Integer> contarPorEmpresa(EntityManager em, OfertaFilter f) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> cq = cb.createTupleQuery();
        Root<Oferta> o = cq.from(Oferta.class);
        Join<Oferta, Empresa> e = o.join("empresa");
        Expression<Long> n = cb.count(o);
        cq.multiselect(e.<String>get("nombre").alias("k"), n.alias("n"))
          .where(predicados(cb, o, e, f).toArray(new Predicate[0]))
          .groupBy(e.get("id"), e.get("nombre"))
          .orderBy(cb.desc(n), cb.asc(e.get("nombre")));
        return mapa(em.createQuery(cq).getResultList());
    }

    /** Candidaturas por mes de postulación, con clave «yyyy-MM» y orden cronológico. */
    public Map<String, Integer> contarPorMes(EntityManager em, OfertaFilter f) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> cq = cb.createTupleQuery();
        Root<Oferta> o = cq.from(Oferta.class);
        Join<Oferta, Empresa> e = o.join("empresa");
        Expression<Integer> anio = cb.function("year", Integer.class, o.get("fechaPostulacion"));
        Expression<Integer> mes = cb.function("month", Integer.class, o.get("fechaPostulacion"));
        cq.multiselect(anio.alias("anio"), mes.alias("mes"), cb.count(o).alias("n"))
          .where(predicados(cb, o, e, f).toArray(new Predicate[0]))
          .groupBy(anio, mes)
          .orderBy(cb.asc(anio), cb.asc(mes));
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Tuple t : em.createQuery(cq).getResultList()) {
            out.put(String.format("%04d-%02d", t.get("anio", Integer.class), t.get("mes", Integer.class)),
                    t.get("n", Long.class).intValue());
        }
        return out;
    }

    /** Candidaturas por estado; la clave es el nombre del enum. */
    public Map<String, Integer> contarPorEstado(EntityManager em, OfertaFilter f) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Tuple> cq = cb.createTupleQuery();
        Root<Oferta> o = cq.from(Oferta.class);
        Join<Oferta, Empresa> e = o.join("empresa");
        cq.multiselect(o.<Estado>get("estado").alias("k"), cb.count(o).alias("n"))
          .where(predicados(cb, o, e, f).toArray(new Predicate[0]))
          .groupBy(o.get("estado"));
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Tuple t : em.createQuery(cq).getResultList()) {
            out.put(t.get("k", Estado.class).name(), t.get("n", Long.class).intValue());
        }
        return out;
    }

    private static Map<String, Integer> mapa(List<Tuple> filas) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Tuple t : filas) {
            out.put(t.get("k", String.class), t.get("n", Long.class).intValue());
        }
        return out;
    }
}
