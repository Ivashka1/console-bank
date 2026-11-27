package app.model;

import org.springframework.context.annotation.PropertySource;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

public class User {
    private final int id;
    private final String login;
    private final List<Account> accountList = new ArrayList<>();

    public User(int id, String login) {
        this.id = id;
        this.login = login;
    }

    public int getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public List<Account> getAccountList() {
        return List.copyOf(accountList);
    }

    public Account addAccount(Account account) {
        accountList.add(account);
        return account;
    }

    public Account deleteAccount(Account account) {
        accountList.remove(account);
        return account;
    }
}
