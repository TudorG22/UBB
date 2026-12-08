package socialnetwork.controller;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.RequestStatus;
import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.service.CererePrietenieService;
import socialnetwork.service.FriendshipService;
import socialnetwork.service.UserService;
import socialnetwork.util.paging.Page;
import socialnetwork.util.paging.Pageable;
import socialnetwork.utils.event.ChangeEvent;
import socialnetwork.utils.observer.Observer;

import java.io.IOException;
import java.time.format.DateTimeFormatter;

/** Presents paged users, the selected user's friends, and their incoming invitations. */
public class MainController implements Observer<ChangeEvent> {
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Long> userIdColumn;
    @FXML private TableColumn<User, String> firstNameColumn;
    @FXML private TableColumn<User, String> lastNameColumn;
    @FXML private Button editButton;
    @FXML private Button deleteButton;
    @FXML private Label usersPageLabel;
    @FXML private Button usersPrevious;
    @FXML private Button usersNext;
    @FXML private Label currentUserLabel;
    @FXML private TextField recipientField;
    @FXML private Button sendButton;
    @FXML private TableView<User> friendsTable;
    @FXML private TableColumn<User, Long> friendIdColumn;
    @FXML private TableColumn<User, String> friendFirstNameColumn;
    @FXML private TableColumn<User, String> friendLastNameColumn;
    @FXML private Label friendsPageLabel;
    @FXML private Button friendsPrevious;
    @FXML private Button friendsNext;
    @FXML private TableView<CererePrietenie> requestsTable;
    @FXML private TableColumn<CererePrietenie, Long> requestIdColumn;
    @FXML private TableColumn<CererePrietenie, Long> senderColumn;
    @FXML private TableColumn<CererePrietenie, RequestStatus> statusColumn;
    @FXML private TableColumn<CererePrietenie, String> dateColumn;
    @FXML private Button approveButton;
    @FXML private Button rejectButton;

    private final ObservableList<User> usersModel = FXCollections.observableArrayList();
    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<CererePrietenie> requestsModel = FXCollections.observableArrayList();
    private UserService users;
    private FriendshipService friendships;
    private CererePrietenieService requests;
    private int pageSize;
    private int usersPage;
    private int friendsPage;
    private long userPages = 1;
    private long friendPages = 1;
    private boolean refreshing;

    @FXML
    private void initialize() {
        userIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        firstNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFirstName()));
        lastNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getLastName()));
        friendIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        friendFirstNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getFirstName()));
        friendLastNameColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getLastName()));
        requestIdColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getId()));
        senderColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getFromId()));
        statusColumn.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().getStatus()));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
        dateColumn.setCellValueFactory(cell -> new ReadOnlyStringWrapper(cell.getValue().getDate().format(format)));
        usersTable.setItems(usersModel);
        friendsTable.setItems(friendsModel);
        requestsTable.setItems(requestsModel);
        var noUser = usersTable.getSelectionModel().selectedItemProperty().isNull();
        editButton.disableProperty().bind(noUser);
        deleteButton.disableProperty().bind(noUser);
        sendButton.disableProperty().bind(noUser);
        recipientField.disableProperty().bind(noUser);
        usersTable.getSelectionModel().selectedItemProperty().addListener((observable, oldUser, newUser) -> {
            if (!refreshing && users != null) {
                friendsPage = 0;
                refreshDetails();
            }
        });
        requestsTable.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            boolean disabled = newValue == null || newValue.getStatus() != RequestStatus.PENDING;
            approveButton.setDisable(disabled);
            rejectButton.setDisable(disabled);
        });
    }

    /** Injects shared observable services created by StartApplication. */
    public void setServices(UserService users, FriendshipService friendships,
                            CererePrietenieService requests, int pageSize) {
        if (pageSize <= 0) throw new IllegalArgumentException("Dimensiunea paginii trebuie sa fie pozitiva.");
        this.users = users;
        this.friendships = friendships;
        this.requests = requests;
        this.pageSize = pageSize;
        users.addObserver(this);
        friendships.addObserver(this);
        requests.addObserver(this);
        refresh();
    }

    @Override
    public void update(ChangeEvent event) {
        if (Platform.isFxApplicationThread()) refresh();
        else Platform.runLater(this::refresh);
    }

    /** Unsubscribes the closed window from all services. */
    public void dispose() {
        users.removeObserver(this);
        friendships.removeObserver(this);
        requests.removeObserver(this);
    }

    @FXML
    private void onRefresh() { refresh(); }

    @FXML
    private void onUsersPrevious() {
        if (usersPage > 0) usersPage--;
        friendsPage = 0;
        refresh();
    }

    @FXML
    private void onUsersNext() {
        if (usersPage + 1 < userPages) usersPage++;
        friendsPage = 0;
        refresh();
    }

    @FXML
    private void onFriendsPrevious() {
        if (friendsPage > 0) friendsPage--;
        refreshDetails();
    }

    @FXML
    private void onFriendsNext() {
        if (friendsPage + 1 < friendPages) friendsPage++;
        refreshDetails();
    }

    @FXML
    private void onAdd() { openForm(null); }

    @FXML
    private void onEdit() {
        User selected = selectedUser();
        if (selected != null) openForm(selected);
    }

    @FXML
    private void onDelete() {
        User selected = selectedUser();
        if (selected == null) return;
        if (!MessageAlert.confirm(window(), "Stergere utilizator",
                "Stergeti utilizatorul " + selected.getFirstName() + " " + selected.getLastName()
                        + " (id " + selected.getId() + ")?")) return;
        try {
            users.removeUser(selected.getId());
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Utilizatorul nu poate fi sters", exception.getMessage());
        }
    }

    @FXML
    private void onSend() {
        User selected = selectedUser();
        if (selected == null) return;
        try {
            long recipient = Long.parseLong(recipientField.getText().trim());
            requests.send(selected.getId(), recipient);
            recipientField.clear();
            MessageAlert.info(window(), "Cerere trimisa", "Selectati destinatarul pentru a accepta sau refuza cererea.");
        } catch (NumberFormatException exception) {
            MessageAlert.error(window(), "Destinatar invalid", "Introduceti un id numeric pozitiv.");
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Cererea nu poate fi trimisa", exception.getMessage());
        }
    }

    @FXML
    private void onApprove() { respond(RequestStatus.APPROVED); }

    @FXML
    private void onReject() { respond(RequestStatus.REJECTED); }

    private void respond(RequestStatus status) {
        User selected = selectedUser();
        CererePrietenie request = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null || request == null) return;
        try {
            requests.respond(request.getId(), selected.getId(), status);
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Raspunsul nu poate fi salvat", exception.getMessage());
        }
    }

    private void openForm(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/socialnetwork/edit-user-view.fxml"));
            Scene scene = new Scene(loader.load());
            scene.getStylesheets().add(getClass().getResource("/socialnetwork/style.css").toExternalForm());
            Stage dialog = new Stage();
            dialog.initOwner(window());
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.setTitle(user == null ? "Adauga utilizator" : "Modifica utilizator");
            dialog.setScene(scene);
            dialog.setResizable(false);
            EditUserController controller = loader.getController();
            controller.setService(users, user);
            dialog.showAndWait();
        } catch (IOException exception) {
            MessageAlert.error(window(), "Eroare de interfata", "Nu se poate deschide formularul: " + exception.getMessage());
        }
    }

    private void refresh() {
        if (refreshing) return;
        refreshing = true;
        try {
            User selected = selectedUser();
            Page<User> page = users.getUsersOnPage(new Pageable(usersPage, pageSize));
            userPages = pages(page.getTotalNumberOfElements());
            if (usersPage >= userPages) {
                usersPage = (int) (userPages - 1);
                page = users.getUsersOnPage(new Pageable(usersPage, pageSize));
            }
            usersTable.getSelectionModel().clearSelection();
            usersModel.setAll(page.getElementsOnPage());
            usersTable.refresh();
            if (selected != null) {
                usersModel.stream().filter(user -> user.getId().equals(selected.getId())).findFirst()
                        .ifPresent(user -> usersTable.getSelectionModel().select(user));
            }
            usersPageLabel.setText("Pagina " + (usersPage + 1) + " din " + userPages);
            usersPrevious.setDisable(usersPage == 0);
            usersNext.setDisable(usersPage + 1 >= userPages);
            refreshDetails();
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Datele nu pot fi incarcate", exception.getMessage());
        } finally {
            refreshing = false;
        }
    }

    private void refreshDetails() {
        try {
            User selected = selectedUser();
            friendsModel.clear();
            requestsModel.clear();
            requestsTable.getSelectionModel().clearSelection();
            approveButton.setDisable(true);
            rejectButton.setDisable(true);
            if (selected == null) {
                currentUserLabel.setText("Selectati un utilizator din tabel");
                friendsPageLabel.setText("Pagina 1 din 1");
                friendsPrevious.setDisable(true);
                friendsNext.setDisable(true);
                return;
            }
            currentUserLabel.setText("Utilizator curent: " + selected.getFirstName() + " "
                    + selected.getLastName() + " (id " + selected.getId() + ")");
            Page<User> page = friendships.getFriendsOnPage(selected.getId(), new Pageable(friendsPage, pageSize));
            friendPages = pages(page.getTotalNumberOfElements());
            if (friendsPage >= friendPages) {
                friendsPage = (int) (friendPages - 1);
                page = friendships.getFriendsOnPage(selected.getId(), new Pageable(friendsPage, pageSize));
            }
            friendsModel.setAll(page.getElementsOnPage());
            requestsModel.setAll(requests.getReceived(selected.getId()));
            friendsPageLabel.setText("Pagina " + (friendsPage + 1) + " din " + friendPages);
            friendsPrevious.setDisable(friendsPage == 0);
            friendsNext.setDisable(friendsPage + 1 >= friendPages);
        } catch (ValidationException | RepositoryException | IllegalArgumentException exception) {
            MessageAlert.error(window(), "Prietenii sau cererile nu pot fi incarcate", exception.getMessage());
        }
    }

    private long pages(long count) { return Math.max(1, (count + pageSize - 1) / pageSize); }
    private User selectedUser() { return usersTable.getSelectionModel().getSelectedItem(); }
    private Window window() { return usersTable.getScene() == null ? null : usersTable.getScene().getWindow(); }
}
