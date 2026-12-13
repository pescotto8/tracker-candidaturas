package com.impulso.service;

import com.impulso.db.DataAccessException;
import com.impulso.db.Database;
import com.impulso.model.Estado;
import com.impulso.model.OfertaFilter;
import com.impulso.repository.ContactoRepository;
import com.impulso.repository.EmpresaRepository;
import com.impulso.repository.EntrevistaRepository;
import com.impulso.repository.NotaRepository;
import com.impulso.repository.OfertaRepository;
import com.impulso.support.TestDatabase;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvImporterTest {

    @Test
    void splitsBySemicolonKeepingEmptyFields() {
        assertArrayEquals(new String[]{"1", "a", "", "d"}, CsvImporter.partir("1;a;;d"));
    }

    @Test
    void quotedFieldsKeepSemicolonsAndEscapedQuotes() {
        assertArrayEquals(new String[]{"1", "uno; dos", "di \"hola\""},
                CsvImporter.partir("1;\"uno; dos\";\"di \"\"hola\"\"\""));
    }

    @Test
    void parsesAV1Row() {
        String[] campos = CsvImporter.partir(
                "1;Desarrollador Java Junior;Indra;pendiente;20/10/2026;https://www.indracompany.com/empleo;Contacto por LinkedIn");

        CsvImporter.Fila fila = CsvImporter.parsear(2, campos);

        assertEquals(2, fila.linea());
        assertEquals("Indra", fila.empresa());
        assertEquals("Desarrollador Java Junior", fila.oferta().getTitulo());
        assertEquals(Estado.PENDIENTE, fila.oferta().getEstado());
        assertEquals(LocalDate.of(2026, 10, 20), fila.oferta().getFechaPostulacion());
        assertEquals("https://www.indracompany.com/empleo", fila.oferta().getEnlace());
        assertEquals("Contacto por LinkedIn", fila.nota());
    }

    @Test
    void emptyLinkAndNotesBecomeNull() {
        CsvImporter.Fila fila = CsvImporter.parsear(2, CsvImporter.partir("5;Titulo;Acme;ACEPTADO;01/02/2026;;"));

        assertNull(fila.oferta().getEnlace());
        assertNull(fila.nota());
        assertEquals(Estado.ACEPTADO, fila.oferta().getEstado());
    }

    @Test
    void wrongNumberOfFieldsFails() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parsear(3, CsvImporter.partir("1;Titulo;Acme")));

        assertEquals("se esperaban 7 campos y hay 3.", error.getMessage());
    }

    @Test
    void invalidStateListsValidOnes() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parsear(3, CsvImporter.partir("1;Titulo;Acme;raro;01/02/2026;;")));

        assertTrue(error.getMessage().startsWith("estado no válido: 'raro'"));
    }

    @Test
    void impossibleDateFails() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parsear(3, CsvImporter.partir("1;Titulo;Acme;pendiente;31/02/2026;;")));

        assertEquals("fecha no válida: '31/02/2026'. Formato esperado: dd/MM/yyyy.", error.getMessage());
    }

    @Test
    void isoDateIsNotAcceptedInV1Format() {
        assertThrows(IllegalArgumentException.class,
                () -> CsvImporter.parsear(3, CsvImporter.partir("1;Titulo;Acme;pendiente;2026-02-01;;")));
    }

    private static final String CABECERA = "id;titulo;empresa;estado;fechaPostulacion;enlace;notas\n";

    @Test
    void importsIntoTheDatabaseWithNotesAndSkipsDuplicates(@TempDir Path dir) throws IOException {
        Database db = TestDatabase.crear();
        try {
            ImpulsoService service = new ImpulsoService(db, new EmpresaRepository(), new OfertaRepository(),
                    new EntrevistaRepository(), new ContactoRepository(), new NotaRepository());
            Path csv = dir.resolve("datos.csv");
            Files.writeString(csv, CABECERA
                    + "1;Java Junior;Indra;pendiente;20/10/2026;;Contacto por LinkedIn\n"
                    + "2;Backend;Indra;aceptado;21/10/2026;;\n"
                    + "3;Frontend;Nttdata;rechazado;22/10/2026;;\n");
            CsvImporter importador = new CsvImporter(db);

            CsvImporter.Resultado primera = importador.importar(csv);
            CsvImporter.Resultado segunda = importador.importar(csv);

            assertEquals(2, primera.empresasNuevas());
            assertEquals(3, primera.ofertas());
            assertEquals(0, segunda.ofertas());
            assertEquals(3, segunda.omitidas());
            assertEquals(3, service.totalOfertas());
            var java = service.buscarOfertas(OfertaFilter.vacio(), 10, 0).stream()
                    .filter(o -> o.getTitulo().equals("Java Junior")).findFirst().orElseThrow();
            assertEquals("Contacto por LinkedIn", service.notasDe(java.getId()).get(0).getContenido());
        } finally {
            db.close();
        }
    }

    @Test
    void badRowRollsBackTheWholeImport(@TempDir Path dir) throws IOException {
        Database db = TestDatabase.crear();
        try {
            ImpulsoService service = new ImpulsoService(db, new EmpresaRepository(), new OfertaRepository(),
                    new EntrevistaRepository(), new ContactoRepository(), new NotaRepository());
            Path csv = dir.resolve("datos.csv");
            Files.writeString(csv, CABECERA
                    + "1;Java Junior;Indra;pendiente;20/10/2026;;\n"
                    + "2;Backend;Indra;inexistente;21/10/2026;;\n");

            assertThrows(DataAccessException.class, () -> new CsvImporter(db).importar(csv));

            assertEquals(0, service.totalOfertas());
            assertEquals(0, service.listarEmpresas(null).size());
        } finally {
            db.close();
        }
    }
}
