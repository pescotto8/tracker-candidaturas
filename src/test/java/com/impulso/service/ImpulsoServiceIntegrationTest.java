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
import com.impulso.support.TestDatabase;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImpulsoServiceIntegrationTest {

    private Database db;
    private ImpulsoService service;

    @BeforeEach
    void abrir() {
        db = TestDatabase.crear();
        service = new ImpulsoService(db, new EmpresaRepository(), new OfertaRepository(),
                new EntrevistaRepository(), new ContactoRepository(), new NotaRepository());
    }

    @AfterEach
    void cerrar() {
        db.close();
    }

    private Empresa empresa(String nombre) {
        service.guardarEmpresa(new Empresa(0, nombre, "Software", "https://" + nombre.toLowerCase() + ".com",
                LocalDate.of(2026, 1, 10)));
        return service.listarEmpresas(nombre).get(0);
    }

    private Oferta oferta(Empresa e, String titulo, Estado estado, LocalDate fecha, Double salario) {
        Oferta o = new Oferta();
        o.setIdEmpresa(e.getId());
        o.setTitulo(titulo);
        o.setEstado(estado);
        o.setFechaPostulacion(fecha);
        o.setSalario(salario);
        service.guardarOferta(o);
        return service.buscarOfertas(OfertaFilter.vacio(), 1, 0).get(0);
    }

    private Contacto contacto(Empresa e, String nombre) {
        Contacto c = new Contacto();
        c.setNombre(nombre);
        c.setEmail(nombre.toLowerCase().replace(' ', '.') + "@" + e.getNombre().toLowerCase() + ".com");
        c.setEmpresaActual(e);
        c.setPuesto("Recruiter");
        c.setFechaContacto(LocalDate.of(2026, 2, 1));
        service.guardarContacto(c);
        return service.listarContactos(nombre, null).get(0);
    }

    @Test
    void companyNamesAreUniqueIgnoringCase() {
        empresa("Indra");

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> service.guardarEmpresa(new Empresa(0, "indra", "Otro", null, LocalDate.of(2026, 1, 1))));

        assertTrue(error.getMessage().contains("Ya existe una empresa"));
    }

    @Test
    void companyListCountsItsApplications() {
        Empresa indra = empresa("Indra");
        empresa("Nttdata");
        oferta(indra, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        oferta(indra, "Backend", Estado.PENDIENTE, LocalDate.of(2026, 3, 2), null);

        List<Empresa> todas = service.listarEmpresas(null);

        assertEquals(2, todas.size());
        assertEquals(2, service.empresa(indra.getId()).orElseThrow().getNumCandidaturas());
        assertEquals(0, todas.stream().filter(e -> e.getNombre().equals("Nttdata")).findFirst().orElseThrow()
                .getNumCandidaturas());
    }

    @Test
    void newApplicationStoresItsInitialNote() {
        Empresa e = empresa("Indra");
        Oferta o = new Oferta();
        o.setIdEmpresa(e.getId());
        o.setTitulo("Java Junior");
        o.setFechaPostulacion(LocalDate.of(2026, 3, 1));

        service.guardarOferta(o, "  Contacto por LinkedIn  ");

        Oferta guardada = service.buscarOfertas(OfertaFilter.vacio(), 10, 0).get(0);
        List<Nota> notas = service.notasDe(guardada.getId());
        assertEquals(1, notas.size());
        assertEquals("Contacto por LinkedIn", notas.get(0).getContenido());
        assertEquals("Indra", guardada.getEmpresaNombre());
    }

    @Test
    void editingAnApplicationKeepsItsNotesAndInterviews() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        Nota nota = new Nota("Primera llamada", LocalDate.of(2026, 3, 2));
        service.guardarNota(o.getId(), nota);
        Entrevista en = new Entrevista();
        en.setIdOferta(o.getId());
        en.setFecha(LocalDate.of(2026, 3, 5));
        service.guardarEntrevista(en);

        Oferta editada = service.oferta(o.getId()).orElseThrow();
        editada.setTitulo("Java Senior");
        service.guardarOferta(editada);

        assertEquals("Java Senior", service.oferta(o.getId()).orElseThrow().getTitulo());
        assertEquals(1, service.notasDe(o.getId()).size());
        assertEquals(1, service.entrevistasDe(o.getId()).size());
    }

    @Test
    void applicationWithUnknownCompanyIsRejected() {
        Oferta o = new Oferta();
        o.setIdEmpresa(999);
        o.setTitulo("Java Junior");
        o.setFechaPostulacion(LocalDate.of(2026, 3, 1));

        DataAccessException error = assertThrows(DataAccessException.class, () -> service.guardarOferta(o));

        assertTrue(error.getMessage().contains("ya no existe"));
        assertEquals(0, service.totalOfertas());
    }

    @Test
    void filtersCombineAndPaginate() {
        Empresa indra = empresa("Indra");
        Empresa ntt = empresa("Nttdata");
        oferta(indra, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 1, 10), 20000.0);
        oferta(indra, "Backend Spring", Estado.ENTREVISTA, LocalDate.of(2026, 2, 10), 30000.0);
        oferta(ntt, "Java Senior", Estado.ACEPTADO, LocalDate.of(2026, 3, 10), 40000.0);
        oferta(ntt, "Frontend", Estado.RECHAZADO, LocalDate.of(2026, 4, 10), null);

        OfertaFilter f = OfertaFilter.vacio();
        f.texto = "java";
        assertEquals(2, service.contarOfertas(f));

        f.idEmpresa = ntt.getId();
        assertEquals(1, service.contarOfertas(f));

        OfertaFilter porFecha = OfertaFilter.vacio();
        porFecha.desde = LocalDate.of(2026, 2, 1);
        porFecha.hasta = LocalDate.of(2026, 3, 31);
        assertEquals(2, service.contarOfertas(porFecha));

        OfertaFilter porSalario = OfertaFilter.vacio();
        porSalario.salarioMin = 25000.0;
        porSalario.salarioMax = 35000.0;
        assertEquals("Backend Spring", service.buscarOfertas(porSalario, 10, 0).get(0).getTitulo());

        List<Oferta> pagina2 = service.buscarOfertas(OfertaFilter.vacio(), 2, 2);
        assertEquals(2, pagina2.size());
        assertEquals("Backend Spring", pagina2.get(0).getTitulo());
        assertEquals(4, service.totalOfertas());
    }

    @Test
    void searchingByNumericIdFindsThatApplication() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);

        OfertaFilter f = OfertaFilter.vacio();
        f.texto = String.valueOf(o.getId());

        assertEquals(1, service.contarOfertas(f));
    }

    @Test
    void statisticsGroupByCompanyStateAndMonth() {
        Empresa indra = empresa("Indra");
        Empresa ntt = empresa("Nttdata");
        oferta(indra, "Oferta A", Estado.PENDIENTE, LocalDate.of(2026, 1, 10), null);
        oferta(indra, "Oferta B", Estado.ACEPTADO, LocalDate.of(2026, 1, 20), null);
        oferta(indra, "Oferta C", Estado.RECHAZADO, LocalDate.of(2026, 3, 5), null);
        oferta(ntt, "Oferta D", Estado.ACEPTADO, LocalDate.of(2026, 3, 6), null);

        OfertaFilter todas = OfertaFilter.vacio();
        Map<String, Integer> porEmpresa = service.porEmpresa(todas);
        assertEquals(List.of("Indra", "Nttdata"), List.copyOf(porEmpresa.keySet()));
        assertEquals(3, porEmpresa.get("Indra"));

        Map<String, Integer> porMes = service.porMes(todas);
        assertEquals(List.of("2026-01", "2026-03"), List.copyOf(porMes.keySet()));
        assertEquals(2, porMes.get("2026-01"));
        assertEquals(2, porMes.get("2026-03"));

        Map<String, Integer> porEstado = service.porEstado(todas);
        assertEquals(2, porEstado.get("ACEPTADO"));
        assertEquals(0.5, service.tasaExito(todas), 1e-9);
        assertEquals(0.25, service.porcentajePorEstado(todas).get(Estado.PENDIENTE), 1e-9);
        assertEquals(0.0, service.porcentajePorEstado(todas).get(Estado.ENTREVISTA), 1e-9);

        OfertaFilter soloNtt = OfertaFilter.vacio();
        soloNtt.idEmpresa = ntt.getId();
        assertEquals(1.0, service.tasaExito(soloNtt), 1e-9);
    }

    @Test
    void firstInterviewMovesAPendingApplicationToInterviewState() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        Entrevista en = new Entrevista();
        en.setIdOferta(o.getId());
        en.setFecha(LocalDate.of(2026, 3, 5));

        service.guardarEntrevistaYAvanzarEstado(en);

        assertEquals(Estado.ENTREVISTA, service.oferta(o.getId()).orElseThrow().getEstado());
        assertEquals(1, service.entrevistasDe(o.getId()).size());
    }

    @Test
    void interviewDoesNotChangeAnAlreadyAcceptedApplication() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.ACEPTADO, LocalDate.of(2026, 3, 1), null);
        Entrevista en = new Entrevista();
        en.setIdOferta(o.getId());
        en.setFecha(LocalDate.of(2026, 3, 5));

        service.guardarEntrevistaYAvanzarEstado(en);

        assertEquals(Estado.ACEPTADO, service.oferta(o.getId()).orElseThrow().getEstado());
    }

    @Test
    void notesComeNewestFirstAndCanBeEditedAndDeleted() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        service.guardarNota(o.getId(), new Nota("antigua", LocalDate.of(2026, 3, 2)));
        service.guardarNota(o.getId(), new Nota("reciente", LocalDate.of(2026, 3, 9)));

        List<Nota> notas = service.notasDe(o.getId());
        assertEquals("reciente", notas.get(0).getContenido());

        Nota editada = notas.get(1);
        editada.setContenido("antigua editada");
        service.guardarNota(o.getId(), editada);
        assertEquals("antigua editada", service.nota(editada.getId()).orElseThrow().getContenido());

        service.eliminarNota(notas.get(0).getId());
        assertEquals(1, service.notasDe(o.getId()).size());
    }

    @Test
    void contactsSupportCrudAndFilterByCompany() {
        Empresa indra = empresa("Indra");
        Empresa ntt = empresa("Nttdata");
        Contacto ana = contacto(indra, "Ana Ruiz");
        contacto(ntt, "Luis Mora");

        assertEquals(2, service.listarContactos(null, null).size());
        assertEquals(List.of("Ana Ruiz"),
                service.listarContactos(null, indra.getId()).stream().map(Contacto::getNombre).toList());
        assertEquals(1, service.listarContactos("recruiter", ntt.getId()).size());

        ana.setPuesto("CTO");
        ana.setTelefono("600 123 456");
        service.guardarContacto(ana);
        Contacto leida = service.contacto(ana.getId()).orElseThrow();
        assertEquals("CTO", leida.getPuesto());
        assertEquals("Indra", leida.getEmpresaNombre());

        service.eliminarContacto(ana.getId());
        assertFalse(service.contacto(ana.getId()).isPresent());
    }

    @Test
    void invalidContactIsNotPersisted() {
        Contacto c = new Contacto();
        c.setNombre("A");
        c.setEmail("sin-arroba");

        DataAccessException error = assertThrows(DataAccessException.class, () -> service.guardarContacto(c));

        assertTrue(error.getMessage().contains("correo"));
        assertTrue(service.listarContactos(null, null).isEmpty());
    }

    @Test
    void deletingACompanyRemovesEverythingBelowIt() {
        Empresa indra = empresa("Indra");
        Empresa ntt = empresa("Nttdata");
        Oferta o = oferta(indra, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        service.guardarNota(o.getId(), new Nota("nota", LocalDate.of(2026, 3, 2)));
        Entrevista en = new Entrevista();
        en.setIdOferta(o.getId());
        en.setFecha(LocalDate.of(2026, 3, 5));
        service.guardarEntrevista(en);
        contacto(indra, "Ana Ruiz");
        oferta(ntt, "Otra", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);

        service.eliminarEmpresa(indra.getId());

        assertFalse(service.empresa(indra.getId()).isPresent());
        assertEquals(1, service.totalOfertas());
        assertTrue(service.notasDe(o.getId()).isEmpty());
        assertTrue(service.entrevistasDe(o.getId()).isEmpty());
        assertTrue(service.listarContactos(null, null).isEmpty());
    }

    @Test
    void deletingAnApplicationRemovesItsInterviewsAndNotes() {
        Empresa e = empresa("Indra");
        Oferta o = oferta(e, "Java Junior", Estado.PENDIENTE, LocalDate.of(2026, 3, 1), null);
        service.guardarNota(o.getId(), new Nota("nota", LocalDate.of(2026, 3, 2)));

        service.eliminarOferta(o.getId());

        assertEquals(0, service.totalOfertas());
        assertTrue(service.notasDe(o.getId()).isEmpty());
        assertEquals(1, service.listarEmpresas(null).size());
    }
}
