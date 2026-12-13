package com.impulso.controller;

import com.impulso.App;
import com.impulso.db.DataAccessException;
import com.impulso.model.Empresa;
import com.impulso.model.Entrevista;
import com.impulso.ia.AsistenteIA;
import com.impulso.ia.AsistenteIAException;
import com.impulso.model.Estado;
import com.impulso.model.Nota;
import com.impulso.model.Oferta;
import com.impulso.service.ImpulsoService;
import com.impulso.util.Dialogs;
import com.impulso.util.Fmt;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;

public class OfertaDetailController {

    private final ImpulsoService service = ImpulsoService.get();
    private Oferta oferta;
    private boolean cargando;
    private Nota notaEnEdicion;
    private final ObservableList<Nota> notas = FXCollections.observableArrayList();

    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private ComboBox<Estado> cmbEstado;
    @FXML private Label lblFecha;
    @FXML private Label lblSalario;
    @FXML private Hyperlink linkOferta;
    @FXML private Label lblDescripcion;
    @FXML private Label lblEmpIniciales;
    @FXML private Label lblEmpNombre;
    @FXML private Label lblEmpSector;
    @FXML private Hyperlink linkEmpWeb;
    @FXML private Label lblEmpMeta;
    @FXML private Label lblEntrevistasTitulo;
    @FXML private TableView<Entrevista> tablaEntrevistas;
    @FXML private TableColumn<Entrevista, String> colEFecha;
    @FXML private TableColumn<Entrevista, String> colETipo;
    @FXML private TableColumn<Entrevista, String> colEResultado;
    @FXML private TableColumn<Entrevista, Entrevista> colEAcciones;
    @FXML private Label lblNotasTitulo;
    @FXML private ListView<Nota> listaNotas;
    @FXML private Label lblNotaModo;
    @FXML private TextArea txtNota;
    @FXML private Label lblNotaError;
    @FXML private Button btnGuardarNota;
    @FXML private Button btnCancelarNota;
    @FXML private Button btnIA;

    @FXML
    private void initialize() {
        cmbEstado.setItems(FXCollections.observableArrayList(Estado.values()));
        cmbEstado.setOnAction(e -> cambiarEstado());

        colEFecha.setCellValueFactory(c -> {
            Entrevista en = c.getValue();
            String h = en.getHora() == null ? "" : " · " + Fmt.hora(en.getHora());
            return new SimpleStringProperty(Fmt.fecha(en.getFecha()) + h);
        });
        colETipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipo().toString()));
        colEResultado.setCellValueFactory(c -> new SimpleStringProperty("●  " + c.getValue().getResultado()));
        colEAcciones.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        colEAcciones.setCellFactory(col -> new AccionesEntrevistaCell());
        tablaEntrevistas.setPlaceholder(new Label("Todavía no hay entrevistas."));

        listaNotas.setItems(notas);
        listaNotas.setPlaceholder(new Label("Todavía no hay notas."));
        listaNotas.setCellFactory(lv -> new NotaCell());
        lblNotasTitulo.textProperty().bind(Bindings.size(notas).asString("Notas (%d)"));
        listaNotas.prefHeightProperty().bind(Bindings.max(70, Bindings.size(notas).multiply(92).add(8)));
    }

    /** Carga (o recarga) la ficha completa: oferta + empresa (JOIN) + entrevistas. */
    public void cargar(int idOferta) {
        try {
            oferta = service.oferta(idOferta).orElse(null);
            if (oferta == null) {
                Dialogs.error("Candidatura no encontrada", "La candidatura #" + idOferta + " ya no existe.");
                Navigator.ofertas();
                return;
            }
            Empresa emp = service.empresa(oferta.getIdEmpresa()).orElse(null);

            lblTitulo.setText(oferta.getTitulo());
            lblSubtitulo.setText("Candidatura #" + oferta.getId() + " · " + oferta.getEmpresaNombre());
            cargando = true;
            cmbEstado.setValue(oferta.getEstado());
            pintarEstado(oferta.getEstado());
            cargando = false;
            lblFecha.setText(Fmt.fecha(oferta.getFechaPostulacion()));
            lblSalario.setText(oferta.getSalario() == null ? "—" : Fmt.money(oferta.getSalario()) + " / año");
            boolean hayEnlace = oferta.getEnlace() != null;
            linkOferta.setText(hayEnlace ? oferta.getEnlace().replaceFirst("(?i)^https?://", "") : "—");
            linkOferta.setDisable(!hayEnlace);
            lblDescripcion.setText(vacio(oferta.getDescripcion(), "Sin descripción."));
            notas.setAll(service.notasDe(oferta.getId()));

            if (emp != null) {
                lblEmpIniciales.setText(emp.getIniciales());
                lblEmpNombre.setText(emp.getNombre());
                lblEmpSector.setText(emp.getSector());
                linkEmpWeb.setText(emp.getWeb() == null ? "—" : emp.getWeb().replaceFirst("(?i)^https?://", ""));
                linkEmpWeb.setDisable(emp.getWeb() == null);
                lblEmpMeta.setText("Registrada el " + Fmt.fecha(emp.getFechaRegistro()) + " · "
                        + emp.getNumCandidaturas() + (emp.getNumCandidaturas() == 1 ? " candidatura" : " candidaturas"));
            }
            recargarEntrevistas();
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo cargar la candidatura", e.getMessage());
        }
    }

    private void recargarEntrevistas() {
        var lista = service.entrevistasDe(oferta.getId());
        tablaEntrevistas.setItems(FXCollections.observableArrayList(lista));
        tablaEntrevistas.setPrefHeight(48 + Math.max(lista.size(), 2) * 40.0);
        lblEntrevistasTitulo.setText("Entrevistas (" + lista.size() + ")");
    }

    @FXML
    private void guardarNota() {
        lblNotaError.setVisible(false);
        lblNotaError.setManaged(false);
        Nota nota = notaEnEdicion != null ? notaEnEdicion : new Nota(null, LocalDate.now());
        nota.setContenido(txtNota.getText());
        try {
            service.guardarNota(oferta.getId(), nota);
            notas.setAll(service.notasDe(oferta.getId()));
            salirDeEdicion();
        } catch (DataAccessException e) {
            lblNotaError.setText(e.getMessage());
            lblNotaError.setVisible(true);
            lblNotaError.setManaged(true);
        }
    }

    @FXML
    private void cancelarNota() {
        salirDeEdicion();
    }

    private void editarNota(Nota nota) {
        notaEnEdicion = nota;
        txtNota.setText(nota.getContenido());
        lblNotaModo.setText("Editando la nota del " + Fmt.fecha(nota.getFecha()));
        btnGuardarNota.setText("Guardar cambios");
        btnCancelarNota.setVisible(true);
        btnCancelarNota.setManaged(true);
        txtNota.requestFocus();
    }

    private void salirDeEdicion() {
        notaEnEdicion = null;
        txtNota.clear();
        lblNotaModo.setText("Nueva nota");
        btnGuardarNota.setText("Añadir nota");
        btnCancelarNota.setVisible(false);
        btnCancelarNota.setManaged(false);
    }

    private void eliminarNota(Nota nota) {
        if (!Dialogs.confirmar("Eliminar nota", "¿Eliminar esta nota?")) {
            return;
        }
        try {
            service.eliminarNota(nota.getId());
            notas.remove(nota);
            if (notaEnEdicion != null && notaEnEdicion.getId() == nota.getId()) {
                salirDeEdicion();
            }
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo eliminar la nota", e.getMessage());
        }
    }

    /** Pide al modelo local una carta de presentación sin bloquear la interfaz. */
    @FXML
    private void asistenteIA() {
        Oferta actual = oferta;
        java.util.List<Nota> contexto = java.util.List.copyOf(notas);
        Task<String> tarea = new Task<>() {
            @Override
            protected String call() {
                return AsistenteIA.porDefecto().generarCartaPresentacion(actual, contexto);
            }
        };
        btnIA.setDisable(true);
        btnIA.setText("✨  Generando…");
        tarea.setOnSucceeded(e -> {
            restaurarBotonIA();
            Dialogs.textoCopiable("Carta de presentación · " + actual.getEmpresaNombre(), tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            restaurarBotonIA();
            Throwable error = tarea.getException();
            String mensaje = error instanceof AsistenteIAException
                    ? error.getMessage() : "Error inesperado: " + error.getMessage();
            Dialogs.error("El asistente de IA no está disponible", mensaje);
        });
        Thread hilo = new Thread(tarea, "asistente-ia");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void restaurarBotonIA() {
        btnIA.setDisable(false);
        btnIA.setText("✨  Asistente IA");
    }

    private void cambiarEstado() {
        if (cargando || oferta == null || cmbEstado.getValue() == null || cmbEstado.getValue() == oferta.getEstado()) {
            return;
        }
        try {
            service.cambiarEstado(oferta.getId(), cmbEstado.getValue());
            oferta.setEstado(cmbEstado.getValue());
            pintarEstado(oferta.getEstado());
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo cambiar el estado", e.getMessage());
            cargando = true;
            cmbEstado.setValue(oferta.getEstado());
            cargando = false;
        }
    }

    private void pintarEstado(Estado e) {
        cmbEstado.getStyleClass().removeIf(s -> s.startsWith("estado-") && !s.equals("estado-combo"));
        cmbEstado.getStyleClass().add(e.getCssClass());
    }

    private static String vacio(String s, String def) {
        return s == null || s.isBlank() ? def : s;
    }

    @FXML private void volver() { Navigator.ofertas(); }
    @FXML private void editar() { Navigator.formOferta(oferta.getId()); }
    @FXML private void nuevaEntrevista() { Navigator.formEntrevista(oferta.getId(), null); }
    @FXML private void abrirOferta() { App.abrirUrl(oferta.getEnlace()); }
    @FXML private void abrirEmpresaWeb() { App.abrirUrl(oferta.getEmpresaWeb()); }

    @FXML
    private void eliminar() {
        if (!Dialogs.confirmar("Eliminar candidatura",
                "¿Eliminar «" + oferta.getTitulo() + "» y sus entrevistas? Esta acción no se puede deshacer.")) {
            return;
        }
        try {
            service.eliminarOferta(oferta.getId());
            Navigator.ofertas();
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo eliminar", e.getMessage());
        }
    }

    private class AccionesEntrevistaCell extends TableCell<Entrevista, Entrevista> {
        private final HBox box = new HBox(12);
        private final Hyperlink editar = new Hyperlink("Editar");
        private final Hyperlink borrar = new Hyperlink("Eliminar");

        AccionesEntrevistaCell() {
            box.setAlignment(Pos.CENTER_LEFT);
            borrar.getStyleClass().add("link-danger");
            box.getChildren().addAll(editar, borrar);
            editar.setOnAction(e -> Navigator.formEntrevista(oferta.getId(), getItem().getId()));
            borrar.setOnAction(e -> {
                if (Dialogs.confirmar("Eliminar entrevista", "¿Eliminar esta entrevista?")) {
                    try {
                        service.eliminarEntrevista(getItem().getId());
                        recargarEntrevistas();
                    } catch (DataAccessException ex) {
                        Dialogs.error("No se pudo eliminar", ex.getMessage());
                    }
                }
            });
        }

        @Override
        protected void updateItem(Entrevista item, boolean empty) {
            super.updateItem(item, empty);
            setGraphic(empty || item == null ? null : box);
        }
    }

    private class NotaCell extends ListCell<Nota> {
        private final Label fecha = new Label();
        private final Label contenido = new Label();
        private final Hyperlink editar = new Hyperlink("Editar");
        private final Hyperlink borrar = new Hyperlink("Eliminar");
        private final VBox caja = new VBox(4, fecha, contenido, new HBox(12, editar, borrar));

        NotaCell() {
            fecha.getStyleClass().add("muted-small");
            contenido.setWrapText(true);
            contenido.getStyleClass().add("body");
            borrar.getStyleClass().add("link-danger");
            caja.getStyleClass().add("nota-item");
            editar.setOnAction(e -> editarNota(getItem()));
            borrar.setOnAction(e -> eliminarNota(getItem()));
            prefWidthProperty().bind(listaNotas.widthProperty().subtract(24));
            contenido.maxWidthProperty().bind(listaNotas.widthProperty().subtract(60));
        }

        @Override
        protected void updateItem(Nota nota, boolean empty) {
            super.updateItem(nota, empty);
            if (empty || nota == null) {
                setGraphic(null);
                return;
            }
            fecha.setText(Fmt.fecha(nota.getFecha()));
            contenido.setText(nota.getContenido());
            setGraphic(caja);
        }
    }
}
