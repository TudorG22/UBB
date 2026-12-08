package socialnetwork.validation;

import socialnetwork.domain.User;
import socialnetwork.exceptions.ValidationException;

public class UserValidator implements Validator<User> {
    private final boolean database;

    public UserValidator() {
        this(false);
    }

    public UserValidator(boolean database) {
        this.database = database;
    }

    @Override
    public void validate(User user) {
        if (user == null || (!database && user.getId() == null)
                || (user.getId() != null && user.getId() <= 0)
                || user.getFirstName() == null || user.getFirstName().isBlank()
                || user.getLastName() == null || user.getLastName().isBlank()
                || user.getFirstName().contains(";") || user.getLastName().contains(";")
                || user.getFirstName().contains("\n") || user.getLastName().contains("\n")
                || user.getFirstName().contains("\r") || user.getLastName().contains("\r")) {
            throw new ValidationException("Date utilizator invalide.");
        }
    }
}
