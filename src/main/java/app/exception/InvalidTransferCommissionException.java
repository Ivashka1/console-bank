package app.exception;

import java.math.BigDecimal;

public class InvalidTransferCommissionException extends RuntimeException {
    public InvalidTransferCommissionException(BigDecimal commission) {
        super("Transfer commission must be at least zero and less than one. Received: " + commission);
    }
}
