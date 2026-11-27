package app.service;

import app.config.AccountProperties;
import app.exception.AccountNotFoundException;
import app.exception.DuplicateLoginException;
import app.exception.InsufficientFundsException;
import app.exception.InvalidTransferCommissionException;
import app.exception.LastAccountCloseException;
import app.exception.SameAccountTransferException;
import app.exception.UserNotFoundException;
import app.model.Account;
import app.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BankServicesTest {
    private AnnotationConfigApplicationContext context;
    private UserService userService;
    private AccountService accountService;

    @BeforeEach
    void startContext() {
        context = new AnnotationConfigApplicationContext("app");
        userService = context.getBean(UserService.class);
        accountService = context.getBean(AccountService.class);
    }

    @AfterEach
    void closeContext() {
        context.close();
    }

    @Test
    void createsUserWithOneRegisteredAccountAndConfiguredBalance() {
        User user = userService.createUser("Pavel Sorokin");

        assertEquals(1, user.getId());
        assertEquals("Pavel Sorokin", user.getLogin());
        assertSame(user, userService.getUserById(user.getId()));
        assertEquals(1, user.getAccountList().size());

        Account account = user.getAccountList().getFirst();
        assertEquals(1, account.getId());
        assertEquals(user.getId(), account.getUserId());
        assertSame(account, accountService.getAccountById(account.getId()));
        assertEquals(context.getBean(AccountProperties.class).getDefaultAmount(), account.getMoneyAmount());
    }

    @Test
    void rejectsDuplicateLoginWithoutCreatingAnotherUserOrAccount() {
        User original = userService.createUser("ivan");

        DuplicateLoginException error = assertThrows(DuplicateLoginException.class,
                () -> userService.createUser("ivan"));

        assertTrue(error.getMessage().contains("ivan"));
        assertSame(original, userService.getUserById(1));
        assertEquals(1, original.getAccountList().size());
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(2));
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccountById(2));

        User next = userService.createUser("olena");
        assertEquals(2, next.getId());
        assertEquals(2, next.getAccountList().getFirst().getId());
    }

    @Test
    void createsAnotherAccountWithItsOwnIdAndAddsItToTheOwner() {
        User owner = userService.createUser("ivan");
        Account first = owner.getAccountList().getFirst();

        Account second = accountService.createAccount(owner);

        assertEquals(owner.getId(), second.getUserId());
        assertEquals(first.getId() + 1, second.getId());
        assertSame(first, accountService.getAccountById(first.getId()));
        assertSame(second, accountService.getAccountById(second.getId()));
        assertEquals(first.getMoneyAmount(), second.getMoneyAmount());
        assertEquals(List.of(first, second), owner.getAccountList());
    }

    @Test
    void closingFirstAccountMovesItsFullBalanceToFirstRemainingAccount() {
        User owner = userService.createUser("ivan");
        Account first = owner.getAccountList().getFirst();
        Account second = accountService.createAccount(owner);
        Account third = accountService.createAccount(owner);
        first.setMoneyAmount(new BigDecimal("27.35"));
        second.setMoneyAmount(new BigDecimal("80.10"));
        BigDecimal thirdBalance = third.getMoneyAmount();

        accountService.closeAccount(owner, first.getId());

        assertEquals(List.of(second, third), owner.getAccountList());
        assertEquals(new BigDecimal("107.45"), second.getMoneyAmount());
        assertEquals(thirdBalance, third.getMoneyAmount());
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccountById(first.getId()));
    }

    @Test
    void preservesLastAccountAndItsBalance() {
        User owner = userService.createUser("ivan");
        Account onlyAccount = owner.getAccountList().getFirst();
        BigDecimal balance = onlyAccount.getMoneyAmount();

        assertThrows(LastAccountCloseException.class,
                () -> accountService.closeAccount(owner, onlyAccount.getId()));

        assertEquals(List.of(onlyAccount), owner.getAccountList());
        assertSame(onlyAccount, accountService.getAccountById(onlyAccount.getId()));
        assertEquals(balance, onlyAccount.getMoneyAmount());
    }

    @Test
    void rejectsUnknownAccountEvenWhenOwnerHasOnlyOneAccount() {
        User owner = userService.createUser("ivan");

        assertThrows(AccountNotFoundException.class, () -> accountService.closeAccount(owner, 42));
    }

    @Test
    void rejectsClosingAnotherUsersAccount() {
        User owner = userService.createUser("ivan");
        Account first = owner.getAccountList().getFirst();
        Account second = accountService.createAccount(owner);
        Account foreign = userService.createUser("olena").getAccountList().getFirst();

        assertThrows(AccountNotFoundException.class, () -> accountService.closeAccount(owner, foreign.getId()));
        assertEquals(List.of(first, second), owner.getAccountList());
        assertSame(foreign, accountService.getAccountById(foreign.getId()));
    }

    @Test
    void looksUpUsersAndAccountsInSeparateIdSequences() {
        User firstOwner = userService.createUser("ivan");
        Account extraAccount = accountService.createAccount(firstOwner);
        User secondOwner = userService.createUser("olena");
        Account secondOwnersAccount = secondOwner.getAccountList().getFirst();

        assertEquals(secondOwner.getId(), extraAccount.getId());
        assertSame(secondOwner, userService.getUserById(secondOwner.getId()));
        assertSame(extraAccount, accountService.getAccountById(secondOwner.getId()));
        assertSame(secondOwnersAccount, accountService.getAccountById(secondOwnersAccount.getId()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingOrBlankLoginWithoutCreatingUserOrAccount(String login) {
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(login));
        assertThrows(UserNotFoundException.class, () -> userService.getUserById(1));
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccountById(1));
    }

    @Test
    void reportsUnknownUserId() {
        userService.createUser("ivan");

        UserNotFoundException error = assertThrows(UserNotFoundException.class,
                () -> userService.getUserById(42));

        assertTrue(error.getMessage().contains("42"));
    }

    @Test
    void reportsUnknownAccountId() {
        userService.createUser("ivan");

        AccountNotFoundException error = assertThrows(AccountNotFoundException.class,
                () -> accountService.getAccountById(42));

        assertTrue(error.getMessage().contains("42"));
    }

    @Test
    void accountListIsAnUnmodifiableSnapshot() {
        User owner = new User(1, "ivan");
        Account first = new Account(1, owner.getId(), BigDecimal.ZERO);
        owner.addAccount(first);
        List<Account> snapshot = owner.getAccountList();
        Account second = new Account(2, owner.getId(), BigDecimal.ZERO);

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(second));
        owner.addAccount(second);
        assertEquals(List.of(first), snapshot);
        assertEquals(List.of(first, second), owner.getAccountList());
        owner.deleteAccount(second);
        assertEquals(snapshot, owner.getAccountList());
    }

    @Test
    void transfersFullAmountBetweenAccountsOfTheSameOwner() {
        User owner = userService.createUser("ivan");
        Account sender = owner.getAccountList().getFirst();
        Account receiver = accountService.createAccount(owner);
        BigDecimal amount = new BigDecimal("20.00");
        BigDecimal senderBalance = sender.getMoneyAmount();
        BigDecimal receiverBalance = receiver.getMoneyAmount();

        accountService.transfer(sender.getId(), receiver.getId(), amount);

        assertEquals(senderBalance.subtract(amount), sender.getMoneyAmount());
        assertEquals(receiverBalance.add(amount), receiver.getMoneyAmount());
    }

    @Test
    void appliesCommissionOnlyToAmountCreditedToAnotherOwner() {
        Account sender = userService.createUser("ivan").getAccountList().getFirst();
        Account receiver = userService.createUser("olena").getAccountList().getFirst();
        sender.setMoneyAmount(new BigDecimal("100.00"));
        receiver.setMoneyAmount(new BigDecimal("15.00"));

        accountService.transfer(sender.getId(), receiver.getId(), new BigDecimal("20.00"));

        assertEquals(0, new BigDecimal("80.00").compareTo(sender.getMoneyAmount()));
        assertEquals(0, new BigDecimal("34.00").compareTo(receiver.getMoneyAmount()));
    }

    @Test
    void rejectsTransferToTheSameAccountWithoutChangingBalance() {
        Account account = userService.createUser("ivan").getAccountList().getFirst();
        BigDecimal balance = account.getMoneyAmount();

        assertThrows(SameAccountTransferException.class,
                () -> accountService.transfer(account.getId(), account.getId(), BigDecimal.ONE));
        assertEquals(balance, account.getMoneyAmount());
    }

    @Test
    void rejectsTransferToMissingRecipientWithoutDebitingSender() {
        Account sender = userService.createUser("ivan").getAccountList().getFirst();
        BigDecimal balance = sender.getMoneyAmount();

        assertThrows(AccountNotFoundException.class,
                () -> accountService.transfer(sender.getId(), 42, BigDecimal.ONE));
        assertEquals(balance, sender.getMoneyAmount());
    }

    @Test
    void rejectsTransferWithInsufficientFundsWithoutChangingEitherBalance() {
        Account sender = userService.createUser("ivan").getAccountList().getFirst();
        Account receiver = userService.createUser("olena").getAccountList().getFirst();
        BigDecimal senderBalance = sender.getMoneyAmount();
        BigDecimal receiverBalance = receiver.getMoneyAmount();

        assertThrows(InsufficientFundsException.class, () -> accountService.transfer(
                sender.getId(), receiver.getId(), senderBalance.add(BigDecimal.ONE)));
        assertEquals(senderBalance, sender.getMoneyAmount());
        assertEquals(receiverBalance, receiver.getMoneyAmount());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.05", "1.00", "1.01"})
    void rejectsInvalidCommissionWithoutChangingEitherBalance(String commission) {
        try (var configuredContext = new AnnotationConfigApplicationContext()) {
            configuredContext.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                    "testCommission", Map.of("account.transfer-commission", commission)));
            configuredContext.scan("app");
            configuredContext.refresh();

            UserService users = configuredContext.getBean(UserService.class);
            AccountService accounts = configuredContext.getBean(AccountService.class);
            Account sender = users.createUser("ivan").getAccountList().getFirst();
            Account receiver = users.createUser("olena").getAccountList().getFirst();
            BigDecimal senderBalance = sender.getMoneyAmount();
            BigDecimal receiverBalance = receiver.getMoneyAmount();

            assertThrows(InvalidTransferCommissionException.class,
                    () -> accounts.transfer(sender.getId(), receiver.getId(), BigDecimal.ONE));
            assertEquals(senderBalance, sender.getMoneyAmount());
            assertEquals(receiverBalance, receiver.getMoneyAmount());
        }
    }

    @Test
    void loadsCommissionAndDefaultBalanceFromSpringProperties() {
        try (var configuredContext = new AnnotationConfigApplicationContext()) {
            configuredContext.getEnvironment().getPropertySources().addFirst(new MapPropertySource(
                    "testAccountProperties", Map.of(
                    "account.default-amount", "250.75",
                    "account.transfer-commission", "0.025")));
            configuredContext.scan("app");
            configuredContext.refresh();

            AccountProperties settings = configuredContext.getBean(AccountProperties.class);
            Account account = configuredContext.getBean(UserService.class)
                    .createUser("olena").getAccountList().getFirst();

            assertEquals(new BigDecimal("250.75"), account.getMoneyAmount());
            assertEquals(new BigDecimal("0.025"), settings.getTransferCommission());
        }
    }
}
