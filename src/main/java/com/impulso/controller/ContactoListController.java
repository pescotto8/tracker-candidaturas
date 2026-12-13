package com.impulso.controller;

import com.impulso.db.DataAccessException;
import com.impulso.model.Contacto;
import com.impulso.model.Empresa;
import com.impulso.service.ImpulsoService;
import com.impulso.util.Dialogs;
import com.impulso.util.Fmt;
import javafx.beans.binding.Bindings;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Listado de contactos. La tabla se alimenta de una {@link FilteredList} cuyo predicado y cuyo
 * resumen están enlazados al buscador y al filtro de empresa, de modo que se actualiza sola.
 */
public class ContactoListController {

    private static final Empresa TODAS = new Empresa(0, "Todas las empresas", "", null, null);

    private final ImpulsoService service = ImpulsoService.get();
    private final ObservableList<Contacto> contactos = FXCollections.observableArrayList();
    private final FilteredList<Contacto> filtrados = new FilteredList<>(contactos);

    @FXML private TextField txtBuscar;
    @FXML private ComboBox<Empresa> cmbEmpresa;
    @FXML private Label lblResumen;
    @FXML private TableView<Contacto> tabla;
    @FXML private TableColumn<Contacto, Contacto> colNombre;
    @FXML private TableColumn<Contacto, String> colEmpresa;
    @FXML private TableColumn<Contacto, String> colPuesto;
    @FXML private TableColumn<Contacto, String> colEmail;
    @FXML private TableColumn<Contacto, String> colTelefono;
    @FXML private TableColumn<Contacto, String> colFecha;
    @FXML private TableColumn<Contacto, Contacto> colAcciones;

    @FXML
    private void initialize() {
        colNombre.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        colNombre.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Contacto c, boolean empty) {
                super.updateItem(c, empty);
                if (empty || c == null) {
                    setGraphic(null);
                    return;
                }
                Label badge = new Label(iniciales(c.getNombre()));
                badge.getStyleClass().add("company-badge");
                Label nombre = new Label(c.getNombre());
                nombre.getStyleClass().add("strong");
                HBox box = new HBox(12, badge, nombre);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }
        });
        colEmpresa.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmpresaNombre()));
        colPuesto.setCellValueFactory(c -> new SimpleStringProperty(orDash(c.getValue().getPuesto())));
        colEmail.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEmail()));
        colTelefono.setCellValueFactory(c -> new SimpleStringProperty(orDash(c.getValue().getTelefono())));
        colFecha.setCellValueFactory(c -> new SimpleStringProperty(Fmt.fecha(c.getValue().getFechaContacto())));
        colAcciones.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue()));
        colAcciones.setCellFactory(col -> new AccionesCell());

        tabla.setItems(filtrados);
        tabla.setPlaceholder(new Label("No hay contactos que coincidan."));
        filtrados.predicateProperty().bind(Bindings.createObjectBinding(this::predicado,
                txtBuscar.textProperty(), cmbEmpresa.valueProperty()));
        lblResumen.textProperty().bind(Bindings.createStringBinding(
                () -> filtrados.size() + " de " + contactos.size() + " contactos",
                filtrados, contactos));
        cargar();
    }

    private java.util.function.Predicate<Contacto> predicado() {
        String texto = txtBuscar.getText() == null ? "" : txtBuscar.getText().trim().toLowerCase();
        Empresa empresa = cmbEmpresa.getValue();
        return c -> (empresa == null || empresa == TODAS || c.getEmpresaActual().getId() == empresa.getId())
                && (texto.isEmpty()
                    || contiene(c.getNombre(), texto) || contiene(c.getEmail(), texto)
                    || contiene(c.getPuesto(), texto) || contiene(c.getEmpresaNombre(), texto));
    }

    private void cargar() {
        try {
            List<Empresa> empresas = new ArrayList<>();
            empresas.add(TODAS);
            empresas.addAll(service.listarEmpresas(null));
            cmbEmpresa.setItems(FXCollections.observableArrayList(empresas));
            cmbEmpresa.setValue(TODAS);
            contactos.setAll(service.listarContactos(null, null));
        } catch (DataAccessException e) {
            Dialogs.error("No se pudieron cargar los contactos", e.getMessage());
        }
    }

    @FXML
    private void nuevo() {
        Navigator.formContacto(null);
    }

    private void eliminar(Contacto c) {
        if (!Dialogs.confirmar("Eliminar contacto", "¿Eliminar a «" + c.getNombre() + "»?")) {
            return;
        }
        try {
            service.eliminarContacto(c.getId());
            contactos.remove(c);
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo eliminar el contacto", e.getMessage());
        }
    }

    private static boolean contiene(String valor, String texto) {
        return valor != null && valor.toLowerCase().contains(texto);
    }

    private static String orDash(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    private static String iniciales(String nombre) {
        String[] partes = nombre.trim().split("\\s+");
        String a = partes[0].substring(0, 1);
        String b = partes.length > 1 ? partes[1].substring(0, 1) : "";
        return (a + b).toUpperCase();
    }

    private class AccionesCell extends TableCell<Contacto, Contacto> {
        private final HBox box = new HBox(12);
        private final Hyperlink editar = new Hyperlink("Editar");
        private final Hyperlink borrar = new Hyperlink("Eliminar");

        AccionesCell() {
            box.setAlignment(Pos.CENTER_LEFT);
            borrar.getStyleClass().add("link-danger");
            box.getChildren().addAll(editar, borrar);
            editar.setOnAction(e -> Navigator.formContacto(getItem().getId()));
            borrar.setOnAction(e -> eliminar(getItem()));
        }

        @Override
        protected void updateItem(Contacto c, boolean empty) {
            super.updateItem(c, empty);
            setGraphic(empty || c == null ? null : box);
        }
    }
}
