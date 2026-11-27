package app.exception;

public class SameAccountTransferException extends RuntimeException {
    public SameAccountTransferException(int accountId) {
        super("Cannot transfer money to the same account: " + accountId + ".");
    }
}
