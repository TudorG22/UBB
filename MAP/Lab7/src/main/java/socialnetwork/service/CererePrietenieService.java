package socialnetwork.service;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.RequestStatus;
import socialnetwork.exceptions.RepositoryException;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.repository.CererePrietenieRepository;
import socialnetwork.utils.event.ChangeEvent;
import socialnetwork.utils.observer.ObservableSupport;

import java.time.LocalDateTime;
import java.util.List;

/** Enforces invitation rules and publishes notifications after successful writes. */
public class CererePrietenieService extends ObservableSupport<ChangeEvent> {
    private final CererePrietenieRepository repository;
    private final UserService users;
    private final FriendshipService friendships;

    public CererePrietenieService(CererePrietenieRepository repository,
                                  UserService users, FriendshipService friendships) {
        this.repository = repository;
        this.users = users;
        this.friendships = friendships;
    }

    /** Sends a pending invitation, rejecting self, existing friends and either-direction duplicates. */
    public CererePrietenie send(Long fromId, Long toId) {
        requireUser(fromId);
        requireUser(toId);
        if (fromId.equals(toId)) {
            throw new ValidationException("Nu puteti trimite o cerere catre dumneavoastra.");
        }
        if (friendships.areFriends(fromId, toId)) {
            throw new ValidationException("Cei doi utilizatori sunt deja prieteni.");
        }
        if (repository.hasPendingBetween(fromId, toId)) {
            throw new ValidationException("Exista deja o cerere PENDING intre cei doi utilizatori.");
        }
        CererePrietenie request = new CererePrietenie(null, fromId, toId,
                RequestStatus.PENDING, LocalDateTime.now());
        if (repository.save(request) != null) {
            throw new RepositoryException("Cererea exista deja.");
        }
        notifyObservers(ChangeEvent.REQUESTS);
        return request;
    }

    /** Returns the current user's incoming invitations, including response history. */
    public List<CererePrietenie> getReceived(Long userId) {
        requireUser(userId);
        return repository.findReceivedBy(userId);
    }

    /** Lets only the recipient answer a pending invitation, once. */
    public void respond(Long requestId, Long actorId, RequestStatus decision) {
        requireUser(actorId);
        if (requestId == null || requestId <= 0 || decision == null || decision == RequestStatus.PENDING) {
            throw new IllegalArgumentException("Selectati o cerere si un raspuns APPROVED sau REJECTED.");
        }
        CererePrietenie request = repository.findOne(requestId);
        if (request == null) throw new ValidationException("Cerere inexistenta.");
        if (!request.getToId().equals(actorId)) {
            throw new ValidationException("Doar destinatarul poate raspunde la cerere.");
        }
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new ValidationException("La aceasta cerere s-a raspuns deja.");
        }
        repository.respond(requestId, actorId, decision);
        if (decision == RequestStatus.APPROVED) friendships.notifyFriendshipsChanged();
        notifyObservers(ChangeEvent.REQUESTS);
    }

    private void requireUser(Long id) {
        if (id == null || id <= 0) throw new IllegalArgumentException("Id-ul utilizatorului trebuie sa fie pozitiv.");
        if (!users.exists(id)) throw new ValidationException("Utilizator inexistent: " + id + ".");
    }
}
