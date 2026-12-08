package socialnetwork.repository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import javafx.event.ActionEvent;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelFormat;
import javafx.stage.Stage;
import socialnetwork.FxTestSupport;
import socialnetwork.controller.MainController;
import socialnetwork.controller.EditUserController;
import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.RequestStatus;
import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.service.CererePrietenieService;
import socialnetwork.service.FriendshipService;
import socialnetwork.service.UserService;
import socialnetwork.util.paging.Pageable;
import socialnetwork.validation.CererePrietenieValidator;
import socialnetwork.validation.FriendshipValidator;
import socialnetwork.validation.UserValidator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Uses only a fresh private schema in the database explicitly supplied by the test environment. */
class DatabaseIntegrationTest {
    private String baseUrl;
    private String url;
    private String schema;
    private String dbUser;
    private String password;
    private UtilizatorDbRepository users;
    private PrietenieDbRepository friendships;
    private CererePrietenieDbRepository requests;
    private UserService userService;
    private FriendshipService friendshipService;
    private CererePrietenieService requestService;

    @BeforeEach
    void setUp() throws Exception {
        baseUrl = System.getenv("LAB7_TEST_DB_URL");
        assumeTrue(baseUrl != null && !baseUrl.isBlank(), "Set LAB7_TEST_DB_URL to run PostgreSQL integration tests");
        dbUser = System.getenv().getOrDefault("LAB7_TEST_DB_USER", "postgres");
        password = System.getenv().getOrDefault("LAB7_TEST_DB_PASSWORD", "");
        schema = "lab7_test_" + UUID.randomUUID().toString().replace("-", "");
        try (Connection connection = DriverManager.getConnection(baseUrl, dbUser, password);
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE SCHEMA " + schema);
        }
        url = baseUrl + (baseUrl.contains("?") ? "&" : "?") + "currentSchema=" + schema;
        String baseSchema = Files.readString(Path.of("database.sql"))
                .replace("CREATE DATABASE socialnetwork;", "")
                .replace("\\connect socialnetwork", "")
                .replace("\\ir friend_requests.sql", "");
        execute(baseSchema);
        execute(Files.readString(Path.of("friend_requests.sql")));
        users = new UtilizatorDbRepository(new UserValidator(true), url, dbUser, password);
        friendships = new PrietenieDbRepository(new FriendshipValidator(users), url, dbUser, password);
        requests = new CererePrietenieDbRepository(new CererePrietenieValidator(), url, dbUser, password);
        userService = new UserService(users, friendships);
        friendshipService = new FriendshipService(friendships, userService);
        requestService = new CererePrietenieService(requests, userService, friendshipService);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (schema != null) {
            try (Connection connection = DriverManager.getConnection(baseUrl, dbUser, password);
                 Statement statement = connection.createStatement()) {
                statement.execute("DROP SCHEMA " + schema + " CASCADE");
            }
        }
    }

    @Test
    void userCrudAndSqlPagingPreserveCountsAndGeneratedIds() {
        Long first = addUser("Ana");
        Long second = addUser("Dan");
        Long third = addUser("Mara");
        assertTrue(first < second && second < third);
        assertEquals(3, users.findAllOnPage(new Pageable(0, 2)).getTotalNumberOfElements());
        assertEquals(2, users.findAllOnPage(new Pageable(0, 2)).getElementsOnPage().size());
        assertEquals(third, users.findAllOnPage(new Pageable(1, 2)).getElementsOnPage().getFirst().getId());
        assertTrue(users.findAllOnPage(new Pageable(2, 2)).getElementsOnPage().isEmpty());
        userService.updateUser(first, "Ana Maria", "Pop");
        assertEquals("Ana Maria", users.findOne(first).getFirstName());
        User missing = new User(9999L, "Absent", "Pop");
        assertSame(missing, users.update(missing));
        assertEquals(third, users.delete(third).getId());
        assertEquals(2, users.findAllOnPage(new Pageable(0, 2)).getTotalNumberOfElements());
    }

    @Test
    void approvedRequestsPersistAndAppearAsFriendsForBothUsers() {
        Long first = addUser("Ana");
        Long second = addUser("Dan");
        Long third = addUser("Mara");
        CererePrietenie sent = requestService.send(first, second);
        assertTrue(friendships.findAll().isEmpty());
        assertThrows(ValidationException.class, () -> requestService.send(second, first));
        assertThrows(ValidationException.class, () -> requestService.respond(sent.getId(), first, RequestStatus.APPROVED));
        requestService.respond(sent.getId(), second, RequestStatus.APPROVED);
        assertEquals(RequestStatus.APPROVED, requests.findOne(sent.getId()).getStatus());
        assertThrows(ValidationException.class, () -> requestService.respond(sent.getId(), second, RequestStatus.REJECTED));
        assertThrows(ValidationException.class, () -> requestService.send(first, second));
        assertEquals(second, friendships.findFriendsOnPage(first, new Pageable(0, 1)).getElementsOnPage().getFirst().getId());
        assertEquals(first, friendships.findFriendsOnPage(second, new Pageable(0, 1)).getElementsOnPage().getFirst().getId());
        CererePrietenie another = requestService.send(third, second);
        requestService.respond(another.getId(), second, RequestStatus.APPROVED);
        var pastLast = friendships.findFriendsOnPage(second, new Pageable(2, 1));
        assertTrue(pastLast.getElementsOnPage().isEmpty());
        assertEquals(2, pastLast.getTotalNumberOfElements());
        var reopened = new CererePrietenieDbRepository(new CererePrietenieValidator(), url, dbUser, password);
        assertEquals(RequestStatus.APPROVED, reopened.findOne(sent.getId()).getStatus());
        userService.removeUser(second);
        assertTrue(requests.findAll().isEmpty());
        assertTrue(friendships.findAll().isEmpty());
    }

    @Test
    void rejectionHistoryAndTheUnorderedPendingConstraintWork() {
        Long first = addUser("Ana");
        Long second = addUser("Dan");
        CererePrietenie sent = requestService.send(first, second);
        assertThrows(RepositoryException.class, () -> requests.save(new CererePrietenie(null,
                second, first, RequestStatus.PENDING, LocalDateTime.now())));
        requestService.respond(sent.getId(), second, RequestStatus.REJECTED);
        assertTrue(friendships.findAll().isEmpty());
        assertEquals(RequestStatus.REJECTED, requests.findReceivedBy(second).getFirst().getStatus());
        assertNotNull(requestService.send(second, first).getId());
        assertTrue(friendships.findFriendsOnPage(first, new Pageable(0, 5)).getElementsOnPage().isEmpty());
    }

    @Test
    void failedFriendshipInsertRollsBackRequestApproval() throws Exception {
        Long first = addUser("Ana");
        Long second = addUser("Dan");
        CererePrietenie sent = requestService.send(first, second);
        execute("ALTER TABLE friendships ADD CONSTRAINT force_test_failure CHECK (false)");
        assertThrows(RepositoryException.class, () -> requestService.respond(sent.getId(), second, RequestStatus.APPROVED));
        assertEquals(RequestStatus.PENDING, requests.findOne(sent.getId()).getStatus());
        assertTrue(friendships.findAll().isEmpty());
    }

    private Long addUser(String firstName) {
        return userService.addUser(null, firstName, "Pop");
    }

    @Test
    @SuppressWarnings("unchecked")
    void guiUpdatesSelectionFriendsRequestsAndPageCountAfterChanges() throws Exception {
        Long first = addUser("Ana");
        Long second = addUser("Dan");
        Long third = addUser("Mara");
        FxTestSupport.run(() -> {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/socialnetwork/main-view.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/socialnetwork/style.css").toExternalForm());
            Stage stage = new Stage();
            stage.setScene(scene);
            MainController controller = loader.getController();
            controller.setServices(userService, friendshipService, requestService, 2);
            stage.show();
            var namespace = loader.getNamespace();
            TableView<User> userTable = (TableView<User>) namespace.get("usersTable");
            TableView<User> friendTable = (TableView<User>) namespace.get("friendsTable");
            TableView<CererePrietenie> requestTable = (TableView<CererePrietenie>) namespace.get("requestsTable");
            Label pageLabel = (Label) namespace.get("usersPageLabel");
            assertEquals("Pagina 1 din 2", pageLabel.getText());
            userTable.getSelectionModel().select(0);
            requestService.send(first, second);
            assertTrue(friendTable.getItems().isEmpty());
            userTable.getSelectionModel().select(1);
            assertEquals(1, requestTable.getItems().size());
            requestTable.getSelectionModel().select(0);
            ((Button) namespace.get("approveButton")).fire();
            assertEquals(first, friendTable.getItems().getFirst().getId());
            assertEquals(RequestStatus.APPROVED, requestTable.getItems().getFirst().getStatus());
            assertTrue(((Button) namespace.get("approveButton")).isDisabled());
            scene.getRoot().applyCss();
            scene.getRoot().layout();
            var snapshot = scene.snapshot(null);
            int width = (int) snapshot.getWidth();
            int height = (int) snapshot.getHeight();
            int[] pixels = new int[width * height];
            snapshot.getPixelReader().getPixels(0, 0, width, height,
                    PixelFormat.getIntArgbInstance(), pixels, 0, width);
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            image.setRGB(0, 0, width, height, pixels, 0, width);
            Path screenshot = Path.of("build/reports/main-window.png");
            Files.createDirectories(screenshot.getParent());
            ImageIO.write(image, "png", screenshot.toFile());

            requestService.send(second, third);
            ((Button) namespace.get("usersNext")).fire();
            assertEquals("Pagina 2 din 2", pageLabel.getText());
            userTable.getSelectionModel().select(0);
            assertEquals(third, userTable.getSelectionModel().getSelectedItem().getId());
            requestTable.getSelectionModel().select(0);
            ((Button) namespace.get("rejectButton")).fire();
            assertEquals(RequestStatus.REJECTED, requestTable.getItems().getFirst().getStatus());
            assertTrue(friendTable.getItems().isEmpty());

            FXMLLoader form = new FXMLLoader(getClass().getResource("/socialnetwork/edit-user-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(form.load()));
            EditUserController editor = form.getController();
            editor.setService(userService, users.findOne(third));
            TextField firstName = (TextField) form.getNamespace().get("firstNameField");
            assertEquals("Mara", firstName.getText());
            firstName.setText("Maria");
            TextField lastName = (TextField) form.getNamespace().get("lastNameField");
            lastName.getOnAction().handle(new ActionEvent());
            assertEquals("Maria", userTable.getItems().getFirst().getFirstName());
            assertEquals(third, userTable.getSelectionModel().getSelectedItem().getId());

            userService.removeUser(third);
            assertEquals("Pagina 1 din 1", pageLabel.getText());
            assertEquals(2, userTable.getItems().size());
            assertTrue(((Button) namespace.get("usersNext")).isDisabled());
            assertTrue(friendTable.getItems().isEmpty());
            assertTrue(requestTable.getItems().isEmpty());
            controller.dispose();
            stage.close();
            return null;
        });
    }

    private void execute(String sql) throws Exception {
        try (Connection connection = DriverManager.getConnection(url, dbUser, password);
             Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }
}
