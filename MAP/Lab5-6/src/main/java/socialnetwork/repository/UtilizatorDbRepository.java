package socialnetwork.repository;

import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.util.paging.Page;
import socialnetwork.util.paging.Pageable;
import socialnetwork.util.paging.PagingRepository;
import socialnetwork.validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UtilizatorDbRepository implements PagingRepository<Long, User> {
    private final Validator<User> validator;
    private final String url;
    private final String user;
    private final String password;

    public UtilizatorDbRepository(Validator<User> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public User save(User entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null.");
        }
        validator.validate(entity);
        if (entity.getId() != null) {
            throw new IllegalArgumentException("Id-ul utilizatorului este generat de baza de date.");
        }
        String sql = "INSERT INTO users (first_name, last_name) VALUES (?, ?) RETURNING id";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getFirstName());
            statement.setString(2, entity.getLastName());
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                entity.setId(result.getLong("id"));
            }
            return null;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate adauga utilizatorul: " + exception.getMessage(), exception);
        }
    }

    @Override
    public User delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi null.");
        }
        String sql = "DELETE FROM users WHERE id = ? RETURNING id, first_name, last_name";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readUser(result) : null;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate sterge utilizatorul: " + exception.getMessage(), exception);
        }
    }

    @Override
    public User update(User entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null.");
        }
        validator.validate(entity);
        if (entity.getId() == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi null la actualizare.");
        }
        String sql = "UPDATE users SET first_name = ?, last_name = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getFirstName());
            statement.setString(2, entity.getLastName());
            statement.setLong(3, entity.getId());
            return statement.executeUpdate() == 0 ? entity : null;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate actualiza utilizatorul: " + exception.getMessage(), exception);
        }
    }

    @Override
    public User findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi null.");
        }
        String sql = "SELECT id, first_name, last_name FROM users WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readUser(result) : null;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate cauta utilizatorul: " + exception.getMessage(), exception);
        }
    }

    @Override
    public List<User> findAll() {
        String sql = "SELECT id, first_name, last_name FROM users ORDER BY id";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (result.next()) {
                users.add(readUser(result));
            }
            return users;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se pot citi utilizatorii: " + exception.getMessage(), exception);
        }
    }

    @Override
    public Page<User> findAllOnPage(Pageable pageable) {
        if (pageable == null) {
            throw new IllegalArgumentException("Pagina nu poate fi null.");
        }
        String countSql = "SELECT COUNT(*) FROM users";
        String pageSql = "SELECT id, first_name, last_name FROM users ORDER BY id LIMIT ? OFFSET ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement countStatement = connection.prepareStatement(countSql);
             PreparedStatement pageStatement = connection.prepareStatement(pageSql)) {
            long total;
            try (ResultSet result = countStatement.executeQuery()) {
                result.next();
                total = result.getLong(1);
            }
            pageStatement.setInt(1, pageable.getPageSize());
            pageStatement.setLong(2, (long) pageable.getPageNumber() * pageable.getPageSize());
            List<User> users = new ArrayList<>();
            try (ResultSet result = pageStatement.executeQuery()) {
                while (result.next()) {
                    users.add(readUser(result));
                }
            }
            return new Page<>(users, total);
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate citi pagina de utilizatori: " + exception.getMessage(), exception);
        }
    }

    private User readUser(ResultSet result) throws SQLException {
        return new User(result.getLong("id"), result.getString("first_name"), result.getString("last_name"));
    }
}
