package com.impulso.repository;

import com.impulso.model.Contacto;
import jakarta.persistence.EntityManager;

import java.util.List;
import java.util.Optional;

/** Consultas JPQL y operaciones de persistencia de contactos. */
public class ContactoRepository {

    /** Contactos filtrados por texto (nombre, email, puesto o empresa) y, opcionalmente, por empresa. */
    public List<Contacto> buscar(EntityManager em, String texto, Integer idEmpresa) {
        boolean hayTexto = texto != null && !texto.isBlank();
        StringBuilder jpql = new StringBuilder("select c from Contacto c join fetch c.empresaActual e where 1 = 1 ");
        if (hayTexto) {
            jpql.append("and (lower(c.nombre) like :t or lower(c.email) like :t or lower(c.puesto) like :t ")
                .append("or lower(e.nombre) like :t) ");
        }
        if (idEmpresa != null) {
            jpql.append("and e.id = :idEmpresa ");
        }
        jpql.append("order by c.fechaContacto desc, c.id desc");
        var query = em.createQuery(jpql.toString(), Contacto.class);
        if (hayTexto) {
            query.setParameter("t", "%" + texto.trim().toLowerCase() + "%");
        }
        if (idEmpresa != null) {
            query.setParameter("idEmpresa", idEmpresa);
        }
        return query.getResultList();
    }

    public Optional<Contacto> buscarPorId(EntityManager em, int id) {
        return Optional.ofNullable(em.find(Contacto.class, id));
    }

    /** Inserta o actualiza; la empresa se resuelve por su identificador. */
    public Contacto guardar(EntityManager em, Contacto c, int idEmpresa) {
        c.setEmpresaActual(Referencias.empresa(em, idEmpresa));
        c.setNombre(c.getNombre().trim());
        c.setEmail(c.getEmail().trim());
        c.setTelefono(EmpresaRepository.vacioANull(c.getTelefono()));
        c.setPuesto(EmpresaRepository.vacioANull(c.getPuesto()));
        c.setNotas(EmpresaRepository.vacioANull(c.getNotas()));
        if (c.getId() == 0) {
            em.persist(c);
            return c;
        }
        return em.merge(c);
    }

    public void eliminar(EntityManager em, int id) {
        Contacto c = em.find(Contacto.class, id);
        if (c != null) {
            c.getEmpresaActual().getContactos().remove(c);
            em.remove(c);
        }
    }
}
