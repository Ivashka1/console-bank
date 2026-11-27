package app.exception;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(int accountId) {
        super("Account with ID " + accountId + " was not found.");
    }
}
