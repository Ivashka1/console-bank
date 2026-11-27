package app.console;

import app.exception.AccountNotFoundException;
import app.exception.DuplicateLoginException;
import app.exception.InsufficientFundsException;
import app.exception.InvalidAmountException;
import app.exception.InvalidTransferCommissionException;
import app.exception.LastAccountCloseException;
import app.exception.SameAccountTransferException;
import app.exception.UserNotFoundException;
import app.model.Account;
import app.model.User;
import app.service.AccountService;
import app.service.UserService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Scanner;

@Component
public class OperationsConsoleListener implements Runnable {
    private final AccountService accountService;
    private final UserService userService;

    public OperationsConsoleListener(AccountService accountService, UserService userService) {
        this.accountService = accountService;
        this.userService = userService;
    }

    @Override
    public void run() {
        try (var scanner = new Scanner(System.in)) {
            while (true) {
                System.out.println("Enter a command (USER_CREATE, ACCOUNT_CREATE, ACCOUNT_CLOSE, ACCOUNT_DEPOSIT, "
                        + "ACCOUNT_WITHDRAW, ACCOUNT_TRANSFER, SHOW_ALL_USERS, EXIT):");
                if (!scanner.hasNextLine()) {
                    return;
                }

                String command = scanner.nextLine().trim();
                try {
                    switch (command) {
                        case "USER_CREATE" -> {
                            System.out.println("Enter login:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            String login = scanner.nextLine().trim();
                            if (login.isEmpty()) {
                                System.out.println("Login must not be blank.");
                                continue;
                            }
                            User user = userService.createUser(login);
                            Account account = user.getAccountList().getFirst();
                            System.out.printf("User %s created with ID %d and account ID %d.%n",
                                    user.getLogin(), user.getId(), account.getId());
                        }
                        case "ACCOUNT_CREATE" -> {
                            System.out.println("Enter user ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int userId = Integer.parseInt(scanner.nextLine().trim());
                            User owner = userService.getUserById(userId);
                            Account account = accountService.createAccount(owner);
                            System.out.printf("Account %d created for user %s.%n",
                                    account.getId(), owner.getLogin());
                        }
                        case "ACCOUNT_CLOSE" -> {
                            System.out.println("Enter account ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int accountId = Integer.parseInt(scanner.nextLine().trim());
                            Account account = accountService.getAccountById(accountId);
                            User owner = userService.getUserById(account.getUserId());
                            accountService.closeAccount(owner, accountId);
                            System.out.printf("Account %d closed.%n", accountId);
                        }
                        case "ACCOUNT_DEPOSIT" -> {
                            System.out.println("Enter account ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int accountId = Integer.parseInt(scanner.nextLine().trim());
                            System.out.println("Enter amount:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            BigDecimal amount;
                            try {
                                amount = new BigDecimal(scanner.nextLine().trim());
                            } catch (NumberFormatException exception) {
                                System.out.println("Amount must be a number, for example 12.50.");
                                continue;
                            }
                            accountService.deposit(accountId, amount);
                            System.out.printf("Amount %s deposited to account %d.%n", amount.toPlainString(), accountId);
                        }
                        case "ACCOUNT_WITHDRAW" -> {
                            System.out.println("Enter account ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int accountId = Integer.parseInt(scanner.nextLine().trim());
                            System.out.println("Enter amount:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            BigDecimal amount;
                            try {
                                amount = new BigDecimal(scanner.nextLine().trim());
                            } catch (NumberFormatException exception) {
                                System.out.println("Amount must be a number, for example 12.50.");
                                continue;
                            }
                            accountService.withdraw(accountId, amount);
                            System.out.printf("Amount %s withdrawn from account %d.%n", amount.toPlainString(), accountId);
                        }
                        case "ACCOUNT_TRANSFER" -> {
                            System.out.println("Enter source account ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int senderId = Integer.parseInt(scanner.nextLine().trim());
                            System.out.println("Enter target account ID:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            int receiverId = Integer.parseInt(scanner.nextLine().trim());
                            System.out.println("Enter amount:");
                            if (!scanner.hasNextLine()) {
                                return;
                            }
                            BigDecimal amount;
                            try {
                                amount = new BigDecimal(scanner.nextLine().trim());
                            } catch (NumberFormatException exception) {
                                System.out.println("Amount must be a number, for example 12.50.");
                                continue;
                            }
                            accountService.transfer(senderId, receiverId, amount);
                            System.out.printf("Amount %s transferred from account %d to account %d.%n",
                                    amount.toPlainString(), senderId, receiverId);
                        }
                        case "SHOW_ALL_USERS" -> {
                            List<User> allUsers = userService.getUsers();

                            if (!allUsers.isEmpty()) {
                                StringBuilder sb = new StringBuilder();
                                for(User user : allUsers) {
                                    sb.append("%s (user ID: %d)\n".formatted(user.getLogin(), user.getId()));
                                    List<Account> accountList = user.getAccountList();
                                    for (Account account : accountList) {
                                        sb.append("Account %d, balance: %s \n".formatted(account.getId(), account.getMoneyAmount().toPlainString()));
                                    }
                                }

                                System.out.println(sb);
                            } else {
                                System.out.println("None");
                            }
                        }
                        case "EXIT" -> {
                            return;
                        }
                        default -> System.out.println("Unknown command: " + command);
                    }
                } catch (NumberFormatException exception) {
                    System.out.println("ID must be an integer.");
                } catch (AccountNotFoundException | DuplicateLoginException | InsufficientFundsException
                         | InvalidAmountException | InvalidTransferCommissionException | LastAccountCloseException
                         | SameAccountTransferException | UserNotFoundException exception) {
                    System.out.println(exception.getMessage());
                }
            }
        }
    }
}
