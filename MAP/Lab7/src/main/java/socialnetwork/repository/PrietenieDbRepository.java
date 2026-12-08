package socialnetwork.repository;

import socialnetwork.domain.Friendship;
import socialnetwork.domain.User;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.util.paging.Page;
import socialnetwork.util.paging.Pageable;
import socialnetwork.validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class PrietenieDbRepository implements Repository<String, Friendship> {
    private final Validator<Friendship> validator;
    private final String url;
    private final String user;
    private final String password;

    public PrietenieDbRepository(Validator<Friendship> validator, String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public Friendship save(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null.");
        }
        validator.validate(entity);
        String sql = "INSERT INTO friendships (id1, id2, friends_from) VALUES (?, ?, ?) ON CONFLICT DO NOTHING";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, Math.min(entity.getFirstUserId(), entity.getSecondUserId()));
            statement.setLong(2, Math.max(entity.getFirstUserId(), entity.getSecondUserId()));
            statement.setTimestamp(3, Timestamp.valueOf(entity.getFriendshipDate()));
            return statement.executeUpdate() == 0 ? entity : null;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate adauga prietenia: " + exception.getMessage(), exception);
        }
    }

    @Override
    public Friendship delete(String id) {
        long[] ids = parseId(id);
        String sql = "DELETE FROM friendships WHERE id1 = ? AND id2 = ? RETURNING id1, id2, friends_from";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ids[0]);
            statement.setLong(2, ids[1]);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readFriendship(result) : null;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate sterge prietenia: " + exception.getMessage(), exception);
        }
    }

    @Override
    public Friendship update(Friendship entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitatea nu poate fi null.");
        }
        validator.validate(entity);
        String sql = "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(entity.getFriendshipDate()));
            statement.setLong(2, Math.min(entity.getFirstUserId(), entity.getSecondUserId()));
            statement.setLong(3, Math.max(entity.getFirstUserId(), entity.getSecondUserId()));
            return statement.executeUpdate() == 0 ? entity : null;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate actualiza prietenia: " + exception.getMessage(), exception);
        }
    }

    @Override
    public Friendship findOne(String id) {
        long[] ids = parseId(id);
        String sql = "SELECT id1, id2, friends_from FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, ids[0]);
            statement.setLong(2, ids[1]);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readFriendship(result) : null;
            }
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate cauta prietenia: " + exception.getMessage(), exception);
        }
    }

    @Override
    public List<Friendship> findAll() {
        String sql = "SELECT id1, id2, friends_from FROM friendships ORDER BY id1, id2";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            List<Friendship> friendships = new ArrayList<>();
            while (result.next()) {
                friendships.add(readFriendship(result));
            }
            return friendships;
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se pot citi prieteniile: " + exception.getMessage(), exception);
        }
    }

    public Page<User> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null || pageable == null) {
            throw new IllegalArgumentException("Id-ul si pagina nu pot fi null.");
        }
        String sql = "WITH friends AS ("
                + " SELECT u.id, u.first_name, u.last_name FROM friendships f"
                + " JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END"
                + " WHERE f.id1 = ? OR f.id2 = ?),"
                + " numbered AS (SELECT id, first_name, last_name FROM friends ORDER BY id LIMIT ? OFFSET ?)"
                + " SELECT numbered.id, numbered.first_name, numbered.last_name,"
                + " (SELECT COUNT(*) FROM friends) AS total"
                + " FROM (SELECT 1) one LEFT JOIN numbered ON true ORDER BY numbered.id";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.setLong(3, userId);
            statement.setInt(4, pageable.getPageSize());
            statement.setLong(5, (long) pageable.getPageNumber() * pageable.getPageSize());
            List<User> friends = new ArrayList<>();
            long total = 0;
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    total = result.getLong("total");
                    long id = result.getLong("id");
                    if (!result.wasNull()) {
                        friends.add(new User(id, result.getString("first_name"), result.getString("last_name")));
                    }
                }
            }
            return new Page<>(friends, total);
        } catch (SQLException exception) {
            throw new RepositoryException("Nu se poate citi pagina de prieteni: " + exception.getMessage(), exception);
        }
    }

    private Friendship readFriendship(ResultSet result) throws SQLException {
        return new Friendship(result.getLong("id1"), result.getLong("id2"),
                result.getTimestamp("friends_from").toLocalDateTime());
    }

    private long[] parseId(String id) {
        if (id == null) {
            throw new IllegalArgumentException("Id-ul nu poate fi null.");
        }
        String[] parts = id.split(";", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Id prietenie invalid.");
        }
        try {
            long first = Long.parseLong(parts[0]);
            long second = Long.parseLong(parts[1]);
            if (first <= 0 || second <= 0 || first >= second) {
                throw new IllegalArgumentException("Id prietenie invalid.");
            }
            return new long[]{first, second};
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Id prietenie invalid.", exception);
        }
    }
}
