package socialnetwork.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.Friendship;
import socialnetwork.domain.RequestStatus;
import socialnetwork.domain.User;
import socialnetwork.exceptions.ValidationException;
import socialnetwork.repository.CererePrietenieRepository;
import socialnetwork.repository.InMemoryRepository;
import socialnetwork.validation.CererePrietenieValidator;
import socialnetwork.validation.FriendshipValidator;
import socialnetwork.validation.UserValidator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CererePrietenieServiceTest {
    private UserService users;
    private FriendshipService friendships;
    private CererePrietenieService requests;
    private MemoryRequests repository;

    @BeforeEach
    void setUp() {
        var userRepository = new InMemoryRepository<Long, User>(new UserValidator());
        var friendshipRepository = new InMemoryRepository<String, Friendship>(new FriendshipValidator(userRepository));
        users = new UserService(userRepository, friendshipRepository);
        friendships = new FriendshipService(friendshipRepository, users);
        repository = new MemoryRequests(friendshipRepository);
        requests = new CererePrietenieService(repository, users, friendships);
        users.addUser(1L, "Ana", "Pop");
        users.addUser(2L, "Dan", "Ionescu");
        users.addUser(3L, "Mara", "Popa");
    }

    @Test
    void sendsPendingWithoutCreatingFriendshipAndRejectsBothDuplicateDirections() {
        CererePrietenie sent = requests.send(1L, 2L);
        assertNotNull(sent.getId());
        assertEquals(RequestStatus.PENDING, sent.getStatus());
        assertFalse(friendships.areFriends(1L, 2L));
        assertEquals(List.of(sent), requests.getReceived(2L));
        assertTrue(requests.getReceived(1L).isEmpty());
        assertThrows(ValidationException.class, () -> requests.send(1L, 2L));
        assertThrows(ValidationException.class, () -> requests.send(2L, 1L));
        assertEquals(1, repository.findAll().size());
    }

    @Test
    void rejectsSelfMissingUsersAndExistingFriends() {
        assertThrows(ValidationException.class, () -> requests.send(1L, 1L));
        assertThrows(ValidationException.class, () -> requests.send(1L, 99L));
        assertThrows(IllegalArgumentException.class, () -> requests.send(null, 2L));
        friendships.addFriendship(1L, 2L);
        assertThrows(ValidationException.class, () -> requests.send(2L, 1L));
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void onlyRecipientCanRespondOnceAndApprovalNotifiesFriendsAndRequests() {
        CererePrietenie sent = requests.send(1L, 2L);
        List<String> events = new ArrayList<>();
        requests.addObserver(event -> events.add("request"));
        friendships.addObserver(event -> events.add("friendship"));
        assertThrows(ValidationException.class, () -> requests.respond(sent.getId(), 1L, RequestStatus.APPROVED));
        assertThrows(ValidationException.class, () -> requests.respond(sent.getId(), 3L, RequestStatus.APPROVED));
        assertThrows(IllegalArgumentException.class, () -> requests.respond(sent.getId(), 2L, RequestStatus.PENDING));
        assertTrue(events.isEmpty());
        requests.respond(sent.getId(), 2L, RequestStatus.APPROVED);
        assertEquals(RequestStatus.APPROVED, repository.findOne(sent.getId()).getStatus());
        assertTrue(friendships.areFriends(1L, 2L));
        assertEquals(List.of("friendship", "request"), events);
        assertThrows(ValidationException.class, () -> requests.respond(sent.getId(), 2L, RequestStatus.REJECTED));
        assertEquals(2, events.size());
    }

    @Test
    void rejectionCreatesNoFriendshipAndAllowsAnotherInvitation() {
        CererePrietenie sent = requests.send(1L, 2L);
        requests.respond(sent.getId(), 2L, RequestStatus.REJECTED);
        assertFalse(friendships.areFriends(1L, 2L));
        assertEquals(RequestStatus.REJECTED, requests.getReceived(2L).getFirst().getStatus());
        assertEquals(RequestStatus.PENDING, requests.send(2L, 1L).getStatus());
    }

    @Test
    void userMutationsNotifyObserversAndUnsubscribeWorks() {
        List<String> events = new ArrayList<>();
        socialnetwork.utils.observer.Observer<socialnetwork.utils.event.ChangeEvent> observer =
                event -> events.add(event.name());
        users.addObserver(observer);
        users.updateUser(1L, "Ana Maria", "Pop");
        assertEquals("Ana Maria", users.findUser(1L).orElseThrow().getFirstName());
        users.addUser(4L, "Ion", "Pop");
        users.removeUser(4L);
        assertEquals(3, events.size());
        users.removeObserver(observer);
        users.updateUser(1L, "Ana", "Pop");
        assertEquals(3, events.size());
    }

    private static class MemoryRequests extends InMemoryRepository<Long, CererePrietenie>
            implements CererePrietenieRepository {
        private long nextId = 1;
        private final InMemoryRepository<String, Friendship> friendships;

        MemoryRequests(InMemoryRepository<String, Friendship> friendships) {
            super(new CererePrietenieValidator());
            this.friendships = friendships;
        }

        @Override
        public CererePrietenie save(CererePrietenie request) {
            request.setId(nextId++);
            return super.save(request);
        }

        @Override
        public List<CererePrietenie> findReceivedBy(Long userId) {
            return findAll(request -> request.getToId().equals(userId));
        }

        @Override
        public boolean hasPendingBetween(Long firstId, Long secondId) {
            return findAll().stream().anyMatch(request -> request.getStatus() == RequestStatus.PENDING
                    && ((request.getFromId().equals(firstId) && request.getToId().equals(secondId))
                    || (request.getFromId().equals(secondId) && request.getToId().equals(firstId))));
        }

        @Override
        public CererePrietenie respond(Long id, Long recipient, RequestStatus status) {
            CererePrietenie old = findOne(id);
            CererePrietenie updated = new CererePrietenie(id, old.getFromId(), recipient, status, old.getDate());
            if (status == RequestStatus.APPROVED) {
                friendships.save(new Friendship(old.getFromId(), recipient, LocalDateTime.now()));
            }
            update(updated);
            return updated;
        }
    }
}
