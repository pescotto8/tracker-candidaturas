package com.impulso.controller;

import com.impulso.db.DataAccessException;
import com.impulso.model.Contacto;
import com.impulso.model.Empresa;
import com.impulso.service.ImpulsoService;
import com.impulso.util.Dialogs;
import com.impulso.util.Fmt;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.time.LocalDate;

/** Formulario de alta y edición de contactos. */
public class ContactoFormController {

    private final ImpulsoService service = ImpulsoService.get();
    private Contacto contacto;

    @FXML private Label lblTitulo;
    @FXML private Label lblSubtitulo;
    @FXML private Label lblError;
    @FXML private TextField txtNombre;
    @FXML private ComboBox<Empresa> cmbEmpresa;
    @FXML private TextField txtEmail;
    @FXML private TextField txtTelefono;
    @FXML private TextField txtPuesto;
    @FXML private DatePicker dpFecha;
    @FXML private TextArea txtNotas;

    @FXML
    private void initialize() {
        dpFecha.setConverter(Fmt.DATE_CONVERTER);
    }

    /** @param idContacto null = alta; con id = edición. */
    public void cargar(Integer idContacto) {
        try {
            cmbEmpresa.setItems(FXCollections.observableArrayList(service.listarEmpresas(null)));
            if (idContacto == null) {
                contacto = new Contacto();
                lblTitulo.setText("Nuevo contacto");
                lblSubtitulo.setText("Guarda a la persona con la que has hablado para no perder el hilo.");
                dpFecha.setValue(LocalDate.now());
                return;
            }
            contacto = service.contacto(idContacto)
                    .orElseThrow(() -> new DataAccessException("El contacto no existe."));
            lblTitulo.setText("Editar contacto");
            lblSubtitulo.setText(contacto.getNombre() + " · " + contacto.getEmpresaNombre());
            txtNombre.setText(contacto.getNombre());
            txtEmail.setText(contacto.getEmail());
            txtTelefono.setText(contacto.getTelefono() == null ? "" : contacto.getTelefono());
            txtPuesto.setText(contacto.getPuesto() == null ? "" : contacto.getPuesto());
            txtNotas.setText(contacto.getNotas() == null ? "" : contacto.getNotas());
            dpFecha.setValue(contacto.getFechaContacto());
            cmbEmpresa.getItems().stream().filter(e -> e.getId() == contacto.getEmpresaActual().getId())
                    .findFirst().ifPresent(cmbEmpresa::setValue);
        } catch (DataAccessException e) {
            Dialogs.error("No se pudo cargar el formulario", e.getMessage());
            Navigator.contactos();
        }
    }

    @FXML
    private void guardar() {
        ocultarError();
        contacto.setNombre(texto(txtNombre));
        contacto.setEmail(texto(txtEmail));
        contacto.setTelefono(txtTelefono.getText());
        contacto.setPuesto(txtPuesto.getText());
        contacto.setNotas(txtNotas.getText());
        contacto.setEmpresaActual(cmbEmpresa.getValue());

        String textoFecha = dpFecha.getEditor().getText();
        LocalDate fecha = Fmt.DATE_CONVERTER.fromString(textoFecha);
        if (textoFecha != null && !textoFecha.isBlank() && fecha == null) {
            mostrarError("La fecha debe tener el formato DD/MM/AAAA.");
            return;
        }
        contacto.setFechaContacto(fecha);

        try {
            service.guardarContacto(contacto);
            Navigator.contactos();
        } catch (DataAccessException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    private void cancelar() {
        Navigator.contactos();
    }

    private static String texto(TextField campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private void mostrarError(String msg) {
        lblError.setText(msg);
        lblError.setVisible(true);
        lblError.setManaged(true);
    }

    private void ocultarError() {
        lblError.setVisible(false);
        lblError.setManaged(false);
    }
}
