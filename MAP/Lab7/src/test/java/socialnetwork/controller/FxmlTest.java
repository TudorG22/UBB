package socialnetwork.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.junit.jupiter.api.Test;

import socialnetwork.FxTestSupport;

import static org.junit.jupiter.api.Assertions.*;

class FxmlTest {
    @Test
    void loadsBothFxmlViewsAndDisablesActionsWithoutSelection() throws Exception {
        FxTestSupport.run(() -> {
            FXMLLoader main = new FXMLLoader(getClass().getResource("/socialnetwork/main-view.fxml"));
            Parent root = main.load();
            new Scene(root);
            assertInstanceOf(MainController.class, main.getController());
            assertInstanceOf(TableView.class, main.getNamespace().get("usersTable"));
            assertInstanceOf(TableView.class, main.getNamespace().get("friendsTable"));
            assertInstanceOf(TableView.class, main.getNamespace().get("requestsTable"));
            for (String id : new String[]{"editButton", "deleteButton", "sendButton", "approveButton", "rejectButton"}) {
                assertTrue(((Button) main.getNamespace().get(id)).isDisabled(), id);
            }
            FXMLLoader edit = new FXMLLoader(getClass().getResource("/socialnetwork/edit-user-view.fxml"));
            Parent form = edit.load();
            new Scene(form);
            assertInstanceOf(EditUserController.class, edit.getController());
            assertNotNull(edit.getNamespace().get("firstNameField"));
            assertEquals("", ((TextField) edit.getNamespace().get("lastNameField")).getText());
            return null;
        });
    }
}
