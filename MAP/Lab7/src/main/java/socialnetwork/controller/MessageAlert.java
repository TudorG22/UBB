package socialnetwork.controller;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Window;

/** Displays owned error, information and confirmation dialogs. */
public final class MessageAlert {
    private MessageAlert() { }

    public static void error(Window owner, String header, String message) {
        show(owner, Alert.AlertType.ERROR, header, message);
    }

    public static void info(Window owner, String header, String message) {
        show(owner, Alert.AlertType.INFORMATION, header, message);
    }

    public static boolean confirm(Window owner, String header, String message) {
        Alert alert = create(owner, Alert.AlertType.CONFIRMATION, header, message);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        return alert.showAndWait().orElse(ButtonType.NO) == ButtonType.YES;
    }

    private static void show(Window owner, Alert.AlertType type, String header, String message) {
        create(owner, type, header, message).showAndWait();
    }

    private static Alert create(Window owner, Alert.AlertType type, String header, String message) {
        Alert alert = new Alert(type);
        if (owner != null) alert.initOwner(owner);
        alert.setTitle("Retea de socializare");
        alert.setHeaderText(header);
        alert.setContentText(message);
        return alert;
    }
}
