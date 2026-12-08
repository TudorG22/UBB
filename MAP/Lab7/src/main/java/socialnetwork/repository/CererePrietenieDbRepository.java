package socialnetwork.repository;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.RequestStatus;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Persists friendship requests using PostgreSQL and prepared statements. */
public class CererePrietenieDbRepository implements CererePrietenieRepository {
    private static final String COLUMNS = "id, from_id, to_id, status, date";
    private final Validator<CererePrietenie> validator;
    private final String url;
    private final String user;
    private final String password;

    public CererePrietenieDbRepository(Validator<CererePrietenie> validator,
                                      String url, String user, String password) {
        this.validator = validator;
        this.url = url;
        this.user = user;
        this.password = password;
    }

    @Override
    public CererePrietenie save(CererePrietenie entity) {
        validateEntity(entity);
        if (entity.getId() != null || entity.getStatus() != RequestStatus.PENDING) {
            throw new IllegalArgumentException("O cerere noua trebuie sa fie PENDING, fara id.");
        }
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?) RETURNING id";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, entity);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                entity.setId(result.getLong("id"));
            }
            return null;
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new RepositoryException("Exista deja o cerere PENDING intre cei doi utilizatori.", exception);
            }
            throw failure("Nu se poate trimite cererea", exception);
        }
    }

    @Override
    public CererePrietenie delete(Long id) {
        requireId(id);
        String sql = "DELETE FROM friend_requests WHERE id = ? RETURNING " + COLUMNS;
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readRequest(result) : null;
            }
        } catch (SQLException exception) {
            throw failure("Nu se poate sterge cererea", exception);
        }
    }

    @Override
    public CererePrietenie update(CererePrietenie entity) {
        validateEntity(entity);
        requireId(entity.getId());
        String sql = "UPDATE friend_requests SET from_id = ?, to_id = ?, status = ?, date = ? WHERE id = ?";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindFields(statement, entity);
            statement.setLong(5, entity.getId());
            return statement.executeUpdate() == 0 ? entity : null;
        } catch (SQLException exception) {
            throw failure("Nu se poate actualiza cererea", exception);
        }
    }

    @Override
    public CererePrietenie findOne(Long id) {
        requireId(id);
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM friend_requests WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? readRequest(result) : null;
            }
        } catch (SQLException exception) {
            throw failure("Nu se poate cauta cererea", exception);
        }
    }

    @Override
    public List<CererePrietenie> findAll() {
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT " + COLUMNS + " FROM friend_requests ORDER BY id");
             ResultSet result = statement.executeQuery()) {
            return readRequests(result);
        } catch (SQLException exception) {
            throw failure("Nu se pot citi cererile", exception);
        }
    }

    @Override
    public List<CererePrietenie> findReceivedBy(Long userId) {
        requireId(userId);
        String sql = "SELECT " + COLUMNS + " FROM friend_requests WHERE to_id = ? ORDER BY date DESC, id DESC";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet result = statement.executeQuery()) {
                return readRequests(result);
            }
        } catch (SQLException exception) {
            throw failure("Nu se pot citi cererile primite", exception);
        }
    }

    @Override
    public boolean hasPendingBetween(Long firstId, Long secondId) {
        requireId(firstId);
        requireId(secondId);
        String sql = "SELECT 1 FROM friend_requests WHERE status = 'PENDING'"
                + " AND ((from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?))";
        try (Connection connection = connect();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, firstId);
            statement.setLong(2, secondId);
            statement.setLong(3, secondId);
            statement.setLong(4, firstId);
            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }
        } catch (SQLException exception) {
            throw failure("Nu se pot verifica cererile existente", exception);
        }
    }

    /** Responds once; approval and friendship insertion share a transaction.
     * @param requestId invitation ID
     * @param recipientId user answering the invitation
     * @param status APPROVED or REJECTED
     * @return the invitation after the committed response
     * @throws ValidationException if it is no longer pending or belongs to another recipient
     * @throws RepositoryException if the transaction fails
     */
    @Override
    public CererePrietenie respond(Long requestId, Long recipientId, RequestStatus status) {
        requireId(requestId);
        requireId(recipientId);
        if (status == null || status == RequestStatus.PENDING) {
            throw new IllegalArgumentException("Raspunsul trebuie sa fie APPROVED sau REJECTED.");
        }
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ? AND to_id = ?"
                + " AND status = 'PENDING' RETURNING " + COLUMNS;
        try (Connection connection = connect()) {
            connection.setAutoCommit(false);
            try {
                CererePrietenie updated;
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setString(1, status.name());
                    statement.setLong(2, requestId);
                    statement.setLong(3, recipientId);
                    try (ResultSet result = statement.executeQuery()) {
                        if (!result.next()) {
                            throw new ValidationException("Cererea nu mai este PENDING sau nu va este adresata.");
                        }
                        updated = readRequest(result);
                    }
                }
                if (status == RequestStatus.APPROVED) {
                    String friendshipSql = "INSERT INTO friendships (id1, id2, friends_from)"
                            + " VALUES (?, ?, CURRENT_TIMESTAMP) ON CONFLICT DO NOTHING";
                    try (PreparedStatement statement = connection.prepareStatement(friendshipSql)) {
                        statement.setLong(1, Math.min(updated.getFromId(), updated.getToId()));
                        statement.setLong(2, Math.max(updated.getFromId(), updated.getToId()));
                        statement.executeUpdate();
                    }
                }
                connection.commit();
                return updated;
            } catch (SQLException | ValidationException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        } catch (SQLException exception) {
            throw failure("Nu se poate salva raspunsul la cerere", exception);
        }
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    private void validateEntity(CererePrietenie entity) {
        if (entity == null) throw new IllegalArgumentException("Cererea nu poate fi null.");
        validator.validate(entity);
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Id-ul trebuie sa fie pozitiv.");
    }

    private void bindFields(PreparedStatement statement, CererePrietenie entity) throws SQLException {
        statement.setLong(1, entity.getFromId());
        statement.setLong(2, entity.getToId());
        statement.setString(3, entity.getStatus().name());
        statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
    }

    private CererePrietenie readRequest(ResultSet result) throws SQLException {
        return new CererePrietenie(result.getLong("id"), result.getLong("from_id"),
                result.getLong("to_id"), RequestStatus.valueOf(result.getString("status")),
                result.getTimestamp("date").toLocalDateTime());
    }

    private List<CererePrietenie> readRequests(ResultSet result) throws SQLException {
        List<CererePrietenie> requests = new ArrayList<>();
        while (result.next()) requests.add(readRequest(result));
        return requests;
    }

    private RepositoryException failure(String operation, SQLException exception) {
        return new RepositoryException(operation + ": " + exception.getMessage(), exception);
    }
}
