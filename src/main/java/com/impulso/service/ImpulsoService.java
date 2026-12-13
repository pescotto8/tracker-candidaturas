package com.impulso.service;

import com.impulso.db.DataAccessException;
import com.impulso.db.Database;
import com.impulso.model.Contacto;
import com.impulso.model.Empresa;
import com.impulso.model.Entrevista;
import com.impulso.model.Estado;
import com.impulso.model.Nota;
import com.impulso.model.Oferta;
import com.impulso.model.OfertaFilter;
import com.impulso.repository.ContactoRepository;
import com.impulso.repository.EmpresaRepository;
import com.impulso.repository.EntrevistaRepository;
import com.impulso.repository.NotaRepository;
import com.impulso.repository.OfertaRepository;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Capa de servicio: valida, define los límites transaccionales y delega la persistencia
 * en los repositorios. Los controladores solo hablan con esta clase.
 */
public class ImpulsoService {

    private static ImpulsoService instance;

    private final Database db;
    private final EmpresaRepository empresas;
    private final OfertaRepository ofertas;
    private final EntrevistaRepository entrevistas;
    private final ContactoRepository contactos;
    private final NotaRepository notas;

    public ImpulsoService(Database db, EmpresaRepository empresas, OfertaRepository ofertas,
                          EntrevistaRepository entrevistas, ContactoRepository contactos, NotaRepository notas) {
        this.db = db;
        this.empresas = empresas;
        this.ofertas = ofertas;
        this.entrevistas = entrevistas;
        this.contactos = contactos;
        this.notas = notas;
    }

    /** Instancia compartida de la aplicación. */
    public static synchronized ImpulsoService get() {
        if (instance == null) {
            instance = new ImpulsoService(Database.get(), new EmpresaRepository(), new OfertaRepository(),
                    new EntrevistaRepository(), new ContactoRepository(), new NotaRepository());
        }
        return instance;
    }

    private static void exigir(List<String> errores) {
        if (!errores.isEmpty()) {
            throw new DataAccessException(String.join("\n", errores));
        }
    }

    // ---------------- Empresas ----------------

    public List<Empresa> listarEmpresas(String texto) {
        return db.query(em -> empresas.buscar(em, texto));
    }

    public Optional<Empresa> empresa(int id) {
        return db.query(em -> empresas.buscarPorId(em, id));
    }

    public void guardarEmpresa(Empresa e) {
        exigir(Validador.validar(e));
        db.transactionVoid(em -> {
            if (empresas.existeNombre(em, e.getNombre(), e.getId())) {
                throw new DataAccessException("Ya existe una empresa con el nombre «" + e.getNombre().trim() + "».");
            }
            empresas.guardar(em, e);
        });
    }

    /** Transacción: la cascada borra ofertas (con entrevistas y notas), contactos y la empresa; todo o nada. */
    public void eliminarEmpresa(int id) {
        db.transactionVoid(em -> empresas.eliminar(em, id));
    }

    public List<Oferta> candidaturasDeEmpresa(int idEmpresa) {
        return db.query(em -> ofertas.buscarPorEmpresa(em, idEmpresa));
    }

    // ---------------- Ofertas ----------------

    public int contarOfertas(OfertaFilter f) {
        return db.query(em -> ofertas.contar(em, f));
    }

    public List<Oferta> buscarOfertas(OfertaFilter f, int limit, int offset) {
        return db.query(em -> ofertas.buscar(em, f, limit, offset));
    }

    public int totalOfertas() {
        return db.query(ofertas::total);
    }

    public Optional<Oferta> oferta(int id) {
        return db.query(em -> ofertas.buscarPorId(em, id));
    }

    public void guardarOferta(Oferta o) {
        guardarOferta(o, null);
    }

    /** Guarda la oferta y, si se indica, crea con ella una primera nota fechada hoy. */
    public void guardarOferta(Oferta o, String notaInicial) {
        exigir(Validador.validar(o));
        db.transactionVoid(em -> {
            Oferta guardada = ofertas.guardar(em, o);
            if (notaInicial != null && !notaInicial.isBlank()) {
                notas.guardar(em, new Nota(notaInicial, LocalDate.now()), guardada.getId());
            }
        });
    }

    public void cambiarEstado(int idOferta, Estado estado) {
        db.transactionVoid(em -> ofertas.cambiarEstado(em, idOferta, estado));
    }

    /** Transacción: la cascada borra sus entrevistas y notas junto con la oferta. */
    public void eliminarOferta(int id) {
        db.transactionVoid(em -> ofertas.eliminar(em, id));
    }

    // ---------------- Entrevistas ----------------

    public List<Entrevista> entrevistasDe(int idOferta) {
        return db.query(em -> entrevistas.buscarPorOferta(em, idOferta));
    }

    public Optional<Entrevista> entrevista(int id) {
        return db.query(em -> entrevistas.buscarPorId(em, id));
    }

    public void guardarEntrevista(Entrevista e) {
        exigir(Validador.validar(e));
        db.transactionVoid(em -> entrevistas.guardar(em, e));
    }

    /**
     * Guarda la entrevista y, si la candidatura seguía "Pendiente", la pasa a "Entrevista":
     * dos tablas, una transacción.
     */
    public void guardarEntrevistaYAvanzarEstado(Entrevista e) {
        exigir(Validador.validar(e));
        db.transactionVoid(em -> {
            Entrevista guardada = entrevistas.guardar(em, e);
            Oferta oferta = guardada.getOferta();
            if (oferta.getEstado() == Estado.PENDIENTE) {
                ofertas.cambiarEstado(em, oferta.getId(), Estado.ENTREVISTA);
            }
        });
    }

    public void eliminarEntrevista(int id) {
        db.transactionVoid(em -> entrevistas.eliminar(em, id));
    }

    // ---------------- Contactos ----------------

    public List<Contacto> listarContactos(String texto, Integer idEmpresa) {
        return db.query(em -> contactos.buscar(em, texto, idEmpresa));
    }

    public Optional<Contacto> contacto(int id) {
        return db.query(em -> contactos.buscarPorId(em, id));
    }

    public void guardarContacto(Contacto c) {
        exigir(Validador.validar(c));
        db.transactionVoid(em -> contactos.guardar(em, c, c.getEmpresaActual().getId()));
    }

    public void eliminarContacto(int id) {
        db.transactionVoid(em -> contactos.eliminar(em, id));
    }

    // ---------------- Notas ----------------

    public List<Nota> notasDe(int idOferta) {
        return db.query(em -> notas.buscarPorOferta(em, idOferta));
    }

    public Optional<Nota> nota(int id) {
        return db.query(em -> notas.buscarPorId(em, id));
    }

    public void guardarNota(int idOferta, Nota n) {
        exigir(Validador.validar(n));
        db.transactionVoid(em -> notas.guardar(em, n, idOferta));
    }

    public void eliminarNota(int id) {
        db.transactionVoid(em -> notas.eliminar(em, id));
    }

    // ---------------- Estadísticas ----------------

    public Map<String, Integer> porEmpresa(OfertaFilter f) {
        return db.query(em -> ofertas.contarPorEmpresa(em, f));
    }

    public Map<String, Integer> porMes(OfertaFilter f) {
        return db.query(em -> ofertas.contarPorMes(em, f));
    }

    public Map<String, Integer> porEstado(OfertaFilter f) {
        return db.query(em -> ofertas.contarPorEstado(em, f));
    }

    /** Fracción (0 a 1) de candidaturas aceptadas sobre el total del conjunto filtrado. */
    public double tasaExito(OfertaFilter f) {
        return tasaExito(porEstado(f));
    }

    /** Fracción (0 a 1) de cada estado sobre el total, con todos los estados presentes. */
    public Map<Estado, Double> porcentajePorEstado(OfertaFilter f) {
        return porcentajes(porEstado(f));
    }

    /** Fracción (0 a 1) de aceptadas sobre el total de un reparto por estado. */
    public static double tasaExito(Map<String, Integer> porEstado) {
        int total = porEstado.values().stream().mapToInt(Integer::intValue).sum();
        return total == 0 ? 0 : porEstado.getOrDefault(Estado.ACEPTADO.name(), 0) / (double) total;
    }

    /** Fracción (0 a 1) de cada estado sobre el total de un reparto por estado. */
    public static Map<Estado, Double> porcentajes(Map<String, Integer> porEstado) {
        int total = porEstado.values().stream().mapToInt(Integer::intValue).sum();
        Map<Estado, Double> out = new EnumMap<>(Estado.class);
        for (Estado e : Estado.values()) {
            out.put(e, total == 0 ? 0 : porEstado.getOrDefault(e.name(), 0) / (double) total);
        }
        return out;
    }
}
