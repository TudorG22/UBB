package socialnetwork.controller;

import javafx.fxml.FXML;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.service.UserService;

/** Uses the same form for adding a user and editing the selected user. */
public class EditUserController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    private UserService service;
    private User user;

    /** Injects the service and a selected user, or null for a new user. */
    public void setService(UserService service, User user) {
        this.service = service;
        this.user = user;
        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    @FXML
    private void onSave() {
        try {
            if (user == null) {
                Long id = service.addUser(null, firstNameField.getText().trim(), lastNameField.getText().trim());
                MessageAlert.info(window(), "Utilizator adaugat", "Id-ul generat: " + id);
            } else {
                service.updateUser(user.getId(), firstNameField.getText().trim(), lastNameField.getText().trim());
            }
            window().close();
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Utilizatorul nu poate fi salvat", exception.getMessage());
        }
    }

    @FXML
    private void onCancel() {
        window().close();
    }

    private Stage window() {
        return (Stage) firstNameField.getScene().getWindow();
    }
}
