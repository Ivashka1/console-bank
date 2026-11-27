package app.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(int userId) {
        super("User with ID " + userId + " was not found.");
    }
}
