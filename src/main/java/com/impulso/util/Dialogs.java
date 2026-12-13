package com.impulso.util;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextArea;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;

public final class Dialogs {
    private Dialogs() {
    }

    public static void error(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.ERROR, mensaje, ButtonType.OK);
        a.setTitle("Impulso");
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    public static void info(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        a.setTitle("Impulso");
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    public static boolean confirmar(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION, mensaje, ButtonType.OK, ButtonType.CANCEL);
        a.setTitle("Impulso");
        a.setHeaderText(titulo);
        return a.showAndWait().filter(b -> b == ButtonType.OK).isPresent();
    }

    /** Muestra un texto largo en un diálogo modal con un botón para copiarlo al portapapeles. */
    public static void textoCopiable(String titulo, String texto) {
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setTitle("Impulso");
        dialogo.setHeaderText(titulo);
        TextArea area = new TextArea(texto);
        area.setWrapText(true);
        area.setPrefSize(560, 320);
        area.setAccessibleText("Texto generado por el asistente de IA");
        dialogo.getDialogPane().setContent(area);
        ButtonType copiar = new ButtonType("Copiar al portapapeles", javafx.scene.control.ButtonBar.ButtonData.LEFT);
        ButtonType cerrar = new ButtonType("Cerrar", javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        dialogo.getDialogPane().getButtonTypes().addAll(copiar, cerrar);
        dialogo.getDialogPane().lookupButton(copiar).addEventFilter(javafx.event.ActionEvent.ACTION, e -> {
            ClipboardContent contenido = new ClipboardContent();
            contenido.putString(area.getText());
            Clipboard.getSystemClipboard().setContent(contenido);
            e.consume();
        });
        dialogo.showAndWait();
    }
}
