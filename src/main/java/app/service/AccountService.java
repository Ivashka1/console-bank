package app.service;

import app.config.AccountProperties;
import app.exception.AccountNotFoundException;
import app.exception.InsufficientFundsException;
import app.exception.InvalidAmountException;
import app.exception.InvalidTransferCommissionException;
import app.exception.LastAccountCloseException;
import app.exception.SameAccountTransferException;
import app.model.Account;
import app.model.User;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Component
public class AccountService {
    private int accountIdCounter = 1;

    private final AccountProperties accountProperties;

    private final Map<Integer, Account> accounts = new HashMap<>();

    public AccountService(AccountProperties accountProperties) {
        this.accountProperties = accountProperties;
    }

    public Account getAccountById(Integer accountId) {
        Account account = accounts.get(accountId);
        if (account == null) {
            throw new AccountNotFoundException(accountId);
        }
        return account;
    }

    public Account createAccount(User user) {
        int userId = user.getId();

        Account newAccount = new Account(
                accountIdCounter,
                userId,
                accountProperties.getDefaultAmount());

        accounts.put(accountIdCounter++, newAccount);
        user.addAccount(newAccount);

        return newAccount;
    }

    public void closeAccount(User user, int accountId) {
        if (
                user.getAccountList()
                        .stream()
                        .noneMatch(account -> account.getId() == accountId)
        ) {
            throw new AccountNotFoundException(accountId);
        }

        if (user.getAccountList().size() == 1) {
            throw new LastAccountCloseException(accountId);
        }

        Account accountToClose = getAccountById(accountId);
        user.deleteAccount(accountToClose);
        accounts.remove(accountId);

        Account firstAccount = user.getAccountList().getFirst();
        BigDecimal sum = firstAccount.getMoneyAmount().add(accountToClose.getMoneyAmount());


        firstAccount.setMoneyAmount(sum);
    }

    public void deposit(int accountId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }

        Account account = getAccountById(accountId);

        account.setMoneyAmount(account.getMoneyAmount().add(amount));
    }

    public void withdraw(int accountId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }

        Account account = getAccountById(accountId);

        BigDecimal balance = account.getMoneyAmount();
        BigDecimal newAmount = balance.subtract(amount);

        if (newAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientFundsException(accountId, balance, amount);
        }

        account.setMoneyAmount(newAmount);
    }

    public void transfer(int senderId, int receiverId, BigDecimal amount) {
        if (senderId == receiverId) {
            throw new SameAccountTransferException(senderId);
        }

        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAmountException(amount);
        }

        Account sender = getAccountById(senderId);
        Account receiver = getAccountById(receiverId);

        BigDecimal commission = sender.getUserId() == receiver.getUserId() ? BigDecimal.ZERO : accountProperties.getTransferCommission();

        if (commission.compareTo(BigDecimal.ZERO) < 0) {
            throw  new InvalidTransferCommissionException(commission);
        }

        if (commission.compareTo(BigDecimal.ONE) >= 0) {
            throw new InvalidTransferCommissionException(commission);
        }

        BigDecimal balanceSender = sender.getMoneyAmount();

        if (balanceSender.subtract(amount).compareTo(BigDecimal.ZERO) < 0) {
            throw new InsufficientFundsException(senderId, balanceSender, amount);
        }


        withdraw(senderId, amount);
        deposit(receiverId, amount.multiply(BigDecimal.ONE.subtract(commission)));


    }
}
