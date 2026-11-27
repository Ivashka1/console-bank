package app.exception;

public class DuplicateLoginException extends RuntimeException {
    public DuplicateLoginException(String login) {
        super("User with login '" + login + "' already exists.");
    }
}
