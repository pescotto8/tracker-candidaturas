package com.impulso.ia;

import com.impulso.model.Empresa;
import com.impulso.model.Nota;
import com.impulso.model.Oferta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AsistenteIATest {

    @Mock ModeloLocal modelo;

    private Oferta oferta;

    @BeforeEach
    void preparar() {
        oferta = new Oferta();
        oferta.setEmpresa(new Empresa(1, "Indra", "Tecnología", null, LocalDate.of(2026, 1, 1)));
        oferta.setTitulo("Desarrollador Java Junior");
        oferta.setDescripcion("Backend con Spring Boot");
    }

    @Test
    void promptIncludesTheApplicationContext() {
        String prompt = AsistenteIA.construirPrompt(oferta,
                List.of(new Nota("Contacto por LinkedIn", LocalDate.of(2026, 3, 1))));

        assertTrue(prompt.contains("Puesto: Desarrollador Java Junior"));
        assertTrue(prompt.contains("Empresa: Indra (sector: Tecnología)"));
        assertTrue(prompt.contains("Backend con Spring Boot"));
        assertTrue(prompt.contains("- Contacto por LinkedIn"));
    }

    @Test
    void promptOmitsEmptySections() {
        oferta.setDescripcion(null);

        String prompt = AsistenteIA.construirPrompt(oferta, List.of());

        assertTrue(!prompt.contains("Descripción de la oferta"));
        assertTrue(!prompt.contains("Notas de seguimiento"));
    }

    @Test
    void veryLongDescriptionIsTruncated() {
        oferta.setDescripcion("x".repeat(5000));

        String prompt = AsistenteIA.construirPrompt(oferta, List.of());

        assertTrue(prompt.length() < 2500);
        assertTrue(prompt.contains("…"));
    }

    @Test
    void coverLetterIsWhatTheModelReturns() {
        when(modelo.generar(org.mockito.ArgumentMatchers.anyString())).thenReturn("Estimados señores…");

        String carta = new AsistenteIA(modelo).generarCartaPresentacion(oferta, List.of());

        assertEquals("Estimados señores…", carta);
        ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
        verify(modelo).generar(prompt.capture());
        assertTrue(prompt.getValue().contains("Indra"));
    }

    @Test
    void modelFailuresReachTheCaller() {
        when(modelo.generar(org.mockito.ArgumentMatchers.anyString()))
                .thenThrow(new AsistenteIAException("sin conexión"));

        AsistenteIAException error = assertThrows(AsistenteIAException.class,
                () -> new AsistenteIA(modelo).generarCartaPresentacion(oferta, List.of()));

        assertEquals("sin conexión", error.getMessage());
    }
}
