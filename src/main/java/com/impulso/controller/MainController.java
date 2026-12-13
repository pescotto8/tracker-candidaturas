package com.impulso.controller;

import com.impulso.service.ImpulsoService;
import com.impulso.util.Fmt;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.StackPane;

import java.time.LocalDate;
import java.util.List;

/** Marco de la aplicación: menú lateral, barra superior y contenedor de pantallas. */
public class MainController {

    @FXML private Button navOfertas;
    @FXML private Button navEmpresas;
    @FXML private Button navContactos;
    @FXML private Button navStats;
    @FXML private Label badgeOfertas;
    @FXML private Label badgeEmpresas;
    @FXML private Label badgeContactos;
    @FXML private Label lblMigas;
    @FXML private Label lblFecha;
    @FXML private StackPane contentHost;

    @FXML
    private void initialize() {
        Navigator.register(this);
        lblFecha.setText("📅  " + Fmt.FECHA_LARGA.format(LocalDate.now()));
        contentHost.sceneProperty().addListener((obs, anterior, escena) -> {
            if (escena != null) {
                registrarAtajos(escena);
            }
        });
    }

    /** Navegación con teclado: Ctrl+1 candidaturas, Ctrl+2 empresas, Ctrl+3 contactos, Ctrl+4 estadísticas. */
    private void registrarAtajos(Scene escena) {
        escena.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT1, KeyCombination.CONTROL_DOWN), this::irOfertas);
        escena.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT2, KeyCombination.CONTROL_DOWN), this::irEmpresas);
        escena.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT3, KeyCombination.CONTROL_DOWN), this::irContactos);
        escena.getAccelerators().put(new KeyCodeCombination(KeyCode.DIGIT4, KeyCombination.CONTROL_DOWN), this::irStats);
    }

    @FXML private void irOfertas() { Navigator.ofertas(); }
    @FXML private void irEmpresas() { Navigator.empresas(); }
    @FXML private void irContactos() { Navigator.contactos(); }
    @FXML private void irStats() { Navigator.estadisticas(); }

    void setContent(Node node, String nav, String crumb) {
        contentHost.getChildren().setAll(node);
        lblMigas.setText(crumb);
        for (Button b : List.of(navOfertas, navEmpresas, navContactos, navStats)) {
            b.getStyleClass().remove("nav-item-active");
        }
        Button activo = switch (nav) {
            case "empresas" -> navEmpresas;
            case "contactos" -> navContactos;
            case "stats" -> navStats;
            default -> navOfertas;
        };
        activo.getStyleClass().add("nav-item-active");
    }

    StackPane host() {
        return contentHost;
    }

    /** Actualiza los contadores del menú lateral. */
    void refreshCounts() {
        try {
            badgeOfertas.setText(String.valueOf(ImpulsoService.get().totalOfertas()));
            badgeEmpresas.setText(String.valueOf(ImpulsoService.get().listarEmpresas(null).size()));
            badgeContactos.setText(String.valueOf(ImpulsoService.get().listarContactos(null, null).size()));
        } catch (RuntimeException e) {
            Platform.runLater(() -> {
                badgeOfertas.setText("–");
                badgeEmpresas.setText("–");
                badgeContactos.setText("–");
            });
        }
    }
}
