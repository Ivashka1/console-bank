package app.exception;

import java.math.BigDecimal;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(int accountId, BigDecimal balance, BigDecimal amount) {
        super("Insufficient funds in account " + accountId + ". Available: " + balance
                + ". Requested: " + amount + ".");
    }
}
