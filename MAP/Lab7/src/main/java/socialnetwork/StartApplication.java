package socialnetwork;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import socialnetwork.config.RepositoryType;
import socialnetwork.controller.MainController;
import socialnetwork.controller.MessageAlert;
import socialnetwork.domain.Friendship;
import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.repository.Repository;
import socialnetwork.repository.RepositoryFactory;
import socialnetwork.service.CererePrietenieService;
import socialnetwork.service.FriendshipService;
import socialnetwork.service.UserService;
import socialnetwork.validation.FriendshipValidator;
import socialnetwork.validation.UserValidator;
import socialnetwork.validation.Validator;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** Builds services through the factory and injects them into the FXML controller. */
public class StartApplication extends Application {
    @Override
    public void start(Stage stage) {
        try {
            Properties properties = loadConfiguration();
            if (RepositoryType.fromString(properties.getProperty("repository.type")) != RepositoryType.DATABASE) {
                throw new IllegalArgumentException("Interfata Lab 7 necesita repository.type=DATABASE.");
            }
            int pageSize;
            try {
                pageSize = Integer.parseInt(properties.getProperty("page.size", "5").trim());
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("page.size trebuie sa fie un numar pozitiv.", exception);
            }
            if (pageSize <= 0) throw new IllegalArgumentException("page.size trebuie sa fie pozitiv.");
            RepositoryFactory factory = new RepositoryFactory(properties);
            Validator<User> validator = new UserValidator(true).andThen(user -> {
                if (user.getFirstName().length() > 50 || user.getLastName().length() > 50) {
                    throw new ValidationException("Numele poate avea cel mult 50 de caractere.");
                }
            });
            Repository<Long, User> users = factory.createUtilizatorRepository(validator);
            Repository<String, Friendship> friendships = factory.createPrietenieRepository(new FriendshipValidator(users));
            UserService userService = new UserService(users, friendships);
            FriendshipService friendshipService = new FriendshipService(friendships, userService);
            CererePrietenieService requestService = new CererePrietenieService(
                    factory.createCererePrietenieRepository(), userService, friendshipService);

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/socialnetwork/main-view.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/socialnetwork/style.css").toExternalForm());
            stage.setScene(scene);
            stage.setTitle("Retea de socializare — Lab 7");
            stage.setMinWidth(950);
            stage.setMinHeight(650);
            MainController controller = loader.getController();
            controller.setServices(userService, friendshipService, requestService, pageSize);
            stage.setOnHidden(event -> controller.dispose());
            stage.show();
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(null, "Aplicatia nu poate porni", exception.getMessage());
        } catch (IOException exception) {
            MessageAlert.error(null, "Eroare de interfata", "Nu se poate incarca fereastra: " + exception.getMessage());
        }
    }

    private Properties loadConfiguration() {
        Properties properties = new Properties();
        try (InputStream input = getClass().getResourceAsStream("/config.properties")) {
            if (input == null) throw new IllegalArgumentException("Lipseste config.properties.");
            properties.load(input);
        } catch (IOException exception) {
            throw new RepositoryException("Nu se poate citi configuratia.", exception);
        }
        return properties;
    }
}
