package socialnetwork.validation;

import socialnetwork.domain.CererePrietenie;
import socialnetwork.exceptions.ValidationException;

/** Validates the fields of a friendship request before JDBC writes. */
public class CererePrietenieValidator implements Validator<CererePrietenie> {
    @Override
    public void validate(CererePrietenie request) {
        if (request == null || request.getFromId() == null || request.getToId() == null
                || request.getFromId() <= 0 || request.getToId() <= 0
                || request.getFromId().equals(request.getToId())
                || request.getStatus() == null || request.getDate() == null
                || (request.getId() != null && request.getId() <= 0)) {
            throw new ValidationException("Date cerere de prietenie invalide.");
        }
    }
}
