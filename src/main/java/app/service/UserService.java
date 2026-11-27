package app.service;

import app.exception.DuplicateLoginException;
import app.exception.UserNotFoundException;
import app.model.User;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class UserService {
    private final AccountService accountService;
    private int userIdCounter = 1;
    private final List<User> users = new ArrayList<>();

    public UserService(AccountService accountService) {
        this.accountService = accountService;
    }

    public List<User> getUsers() {
        return List.copyOf(users);
    }

    public User getUserById(Integer userId) {
        return users.stream()
                .filter(user -> user.getId() == userId)
                .findFirst()
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private boolean loginIsUnique(String login) {
        return users.stream()
                .noneMatch(user -> user.getLogin().equals(login));
    }

    public User createUser(String login) {
        if (login == null || login.isBlank()) {
            throw new IllegalArgumentException("Login must not be blank.");
        }

        if (!loginIsUnique(login)) throw new DuplicateLoginException(login);

        User newUser = new User(userIdCounter, login);
        accountService.createAccount(newUser);
        users.add(newUser);

        userIdCounter++;

        return newUser;
    }
}
