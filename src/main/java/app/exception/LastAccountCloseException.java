package app.exception;

public class LastAccountCloseException extends RuntimeException {
    public LastAccountCloseException(int accountId) {
        super("Cannot close account " + accountId + " because it is the user's last account.");
    }
}
