package com.impulso.service;

import com.impulso.db.DataAccessException;
import com.impulso.db.Database;
import com.impulso.model.Empresa;
import com.impulso.model.Estado;
import com.impulso.model.Nota;
import com.impulso.model.Oferta;
import com.impulso.model.OfertaFilter;
import com.impulso.repository.ContactoRepository;
import com.impulso.repository.EmpresaRepository;
import com.impulso.repository.EntrevistaRepository;
import com.impulso.repository.NotaRepository;
import com.impulso.repository.OfertaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImpulsoServiceTest {

    @Mock Database db;
    @Mock EntityManager em;
    @Mock EmpresaRepository empresas;
    @Mock OfertaRepository ofertas;
    @Mock EntrevistaRepository entrevistas;
    @Mock ContactoRepository contactos;
    @Mock NotaRepository notas;

    private ImpulsoService service;

    @BeforeEach
    void preparar() {
        lenient().when(db.query(any())).thenAnswer(inv -> ((Database.Work<?>) inv.getArgument(0)).run(em));
        lenient().when(db.transaction(any())).thenAnswer(inv -> ((Database.Work<?>) inv.getArgument(0)).run(em));
        lenient().doAnswer(inv -> {
            ((Database.VoidWork) inv.getArgument(0)).run(em);
            return null;
        }).when(db).transactionVoid(any());
        service = new ImpulsoService(db, empresas, ofertas, entrevistas, contactos, notas);
    }

    private static Oferta ofertaValida() {
        Oferta o = new Oferta();
        o.setIdEmpresa(1);
        o.setTitulo("Java Junior");
        o.setFechaPostulacion(LocalDate.of(2026, 3, 1));
        return o;
    }

    @Test
    void invalidCompanyNeverReachesTheRepository() {
        Empresa e = new Empresa(0, "A", "", "ftp://x", null);

        DataAccessException error = assertThrows(DataAccessException.class, () -> service.guardarEmpresa(e));

        assertTrue(error.getMessage().contains("El nombre debe tener"));
        verifyNoInteractions(empresas);
    }

    @Test
    void duplicatedCompanyNameIsRejectedInsideTheTransaction() {
        Empresa e = new Empresa(0, "Indra", "Software", null, LocalDate.of(2026, 1, 1));
        when(empresas.existeNombre(em, "Indra", 0)).thenReturn(true);

        assertThrows(DataAccessException.class, () -> service.guardarEmpresa(e));

        verify(empresas, never()).guardar(any(), any());
    }

    @Test
    void validCompanyIsSaved() {
        Empresa e = new Empresa(0, "Indra", "Software", null, LocalDate.of(2026, 1, 1));

        service.guardarEmpresa(e);

        verify(empresas).guardar(em, e);
    }

    @Test
    void initialNoteIsCreatedWithTheApplication() {
        Oferta o = ofertaValida();
        Oferta guardada = ofertaValida();
        guardada.setId(7);
        when(ofertas.guardar(em, o)).thenReturn(guardada);

        service.guardarOferta(o, "Contacto por LinkedIn");

        verify(notas).guardar(eq(em), any(Nota.class), eq(7));
    }

    @Test
    void blankInitialNoteCreatesNothing() {
        Oferta o = ofertaValida();
        when(ofertas.guardar(em, o)).thenReturn(o);

        service.guardarOferta(o, "   ");

        verifyNoInteractions(notas);
    }

    @Test
    void invalidApplicationIsNotSaved() {
        Oferta o = ofertaValida();
        o.setTitulo("");

        assertThrows(DataAccessException.class, () -> service.guardarOferta(o));

        verifyNoInteractions(ofertas);
    }

    @Test
    void emptyNoteIsRejected() {
        assertThrows(DataAccessException.class, () -> service.guardarNota(1, new Nota("  ", LocalDate.now())));

        verifyNoInteractions(notas);
    }

    @Test
    void deletingACompanyDelegatesInOneTransaction() {
        service.eliminarEmpresa(3);

        verify(db).transactionVoid(any());
        verify(empresas).eliminar(em, 3);
    }

    @Test
    void statusChangeDelegatesToTheRepository() {
        service.cambiarEstado(4, Estado.ACEPTADO);

        verify(ofertas).cambiarEstado(em, 4, Estado.ACEPTADO);
    }

    @Test
    void searchPassesFilterAndPageToTheRepository() {
        OfertaFilter f = OfertaFilter.vacio();

        service.buscarOfertas(f, 7, 14);

        verify(ofertas).buscar(em, f, 7, 14);
    }

    @Test
    void successRateIsAcceptedOverTotal() {
        Map<String, Integer> porEstado = Map.of("ACEPTADO", 1, "PENDIENTE", 2, "RECHAZADO", 1);

        assertEquals(0.25, ImpulsoService.tasaExito(porEstado), 1e-9);
        assertEquals(0.0, ImpulsoService.tasaExito(Map.of()), 1e-9);
    }

    @Test
    void percentagesIncludeEveryState() {
        var porcentajes = ImpulsoService.porcentajes(Map.of("ACEPTADO", 1, "PENDIENTE", 3));

        assertEquals(Estado.values().length, porcentajes.size());
        assertEquals(0.75, porcentajes.get(Estado.PENDIENTE), 1e-9);
        assertEquals(0.0, porcentajes.get(Estado.RECHAZADO), 1e-9);
    }

    @Test
    void serviceStatisticsUseTheRepositoryGroupings() {
        OfertaFilter f = OfertaFilter.vacio();
        when(ofertas.contarPorEstado(em, f)).thenReturn(Map.of("ACEPTADO", 2, "RECHAZADO", 2));

        assertEquals(0.5, service.tasaExito(f), 1e-9);
        verify(ofertas).contarPorEstado(em, f);
        verify(contactos, never()).eliminar(any(), anyInt());
    }
}
