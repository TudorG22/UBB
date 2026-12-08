package socialnetwork.repository;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.domain.RequestStatus;

import java.util.List;

/** Stores invitations and commits a response together with its resulting friendship. */
public interface CererePrietenieRepository extends Repository<Long, CererePrietenie> {
    List<CererePrietenie> findReceivedBy(Long userId);
    boolean hasPendingBetween(Long firstId, Long secondId);
    CererePrietenie respond(Long requestId, Long recipientId, RequestStatus status);
}
