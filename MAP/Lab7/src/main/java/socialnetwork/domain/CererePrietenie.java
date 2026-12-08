package socialnetwork.domain;

import java.time.LocalDateTime;

/** A persisted invitation from one user to another. */
public class CererePrietenie extends Entity<Long> {
    private final Long fromId;
    private final Long toId;
    private final RequestStatus status;
    private final LocalDateTime date;

    public CererePrietenie(Long id, Long fromId, Long toId, RequestStatus status, LocalDateTime date) {
        super(id);
        this.fromId = fromId;
        this.toId = toId;
        this.status = status;
        this.date = date;
    }

    public Long getFromId() { return fromId; }
    public Long getToId() { return toId; }
    public RequestStatus getStatus() { return status; }
    public LocalDateTime getDate() { return date; }
}
