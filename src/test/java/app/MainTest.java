package app;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

class MainTest {
    @Test
    void rejectsUnknownOwnerAndKeepsNextAccountId() {
        String transcript = runConsole(
                "USER_CREATE", "ivan",
                "ACCOUNT_CREATE", "42",
                "ACCOUNT_CREATE", "1",
                "EXIT");

        assertTrue(transcript.contains("User with ID 42 was not found."), transcript);
        assertTrue(transcript.contains("Account 2 created for user ivan."), transcript);
    }

    @Test
    void showAllUsersReportsEmptyListAndAcceptsNextCommand() {
        String transcript = runConsole("SHOW_ALL_USERS", "USER_CREATE", "ivan", "EXIT");

        assertTrue(transcript.lines().anyMatch("None"::equals), transcript);
        assertTrue(transcript.contains("User ivan created with ID 1 and account ID 1."), transcript);
    }

    @Test
    void showAllUsersListsUsersAndTheirAccountDetails() {
        String transcript = runConsole(
                "USER_CREATE", "ivan",
                "USER_CREATE", "olena",
                "ACCOUNT_CREATE", "1",
                "SHOW_ALL_USERS", "EXIT");
        String lastCreation = "Account 3 created for user ivan.";
        int creationIndex = transcript.indexOf(lastCreation);
        assertTrue(creationIndex >= 0, transcript);

        String listing = transcript.substring(creationIndex + lastCreation.length());
        assertTrue(listing.contains("ivan"), listing);
        assertTrue(listing.contains("olena"), listing);
        for (int accountId : new int[]{1, 2, 3}) {
            assertTrue(Pattern.compile("\\b" + accountId + "\\b").matcher(listing).find(), listing);
        }
        assertTrue(Pattern.compile("\\b100(?:\\.0+)?\\b").matcher(listing).find(), listing);
    }

    @Test
    void closesAccountByIdAndKeepsTheLastAccount() {
        String transcript = runConsole(
                "USER_CREATE", "ivan",
                "ACCOUNT_CREATE", "1",
                "ACCOUNT_CLOSE", "bad-id",
                "ACCOUNT_CLOSE", "42",
                "ACCOUNT_CLOSE", "2",
                "ACCOUNT_CLOSE", "1",
                "SHOW_ALL_USERS", "EXIT");

        assertTrue(transcript.contains("ID must be an integer."), transcript);
        assertTrue(transcript.contains("Account with ID 42 was not found."), transcript);
        assertTrue(transcript.contains("Account 2 closed."), transcript);
        assertTrue(transcript.contains("Cannot close account 1 because it is the user's last account."), transcript);
        assertFalse(transcript.contains("Account 1 closed."), transcript);
        assertTrue(Pattern.compile("Account 1, balance: 200(?:\\.0+)?\\b").matcher(transcript).find(), transcript);
        assertFalse(transcript.contains("Account 2, balance:"), transcript);
    }

    @Test
    void exitsWithoutProcessingFurtherCommands() {
        String transcript = runConsole("EXIT", "USER_CREATE", "ivan");

        assertFalse(transcript.contains("Enter login:"), transcript);
    }

    @Test
    void exitsAtEndOfInputWhileWaitingForAnArgument() {
        String transcript = runConsole("ACCOUNT_TRANSFER", "1");

        assertTrue(transcript.contains("Enter target account ID:"), transcript);
        assertFalse(transcript.contains("Enter amount:"), transcript);
    }

    private String runConsole(String... commands) {
        var input = System.in;
        var output = System.out;
        var capturedOutput = new ByteArrayOutputStream();

        try (var console = new PrintStream(capturedOutput, true, StandardCharsets.UTF_8)) {
            System.setIn(new ByteArrayInputStream(String.join("\n", commands).getBytes(StandardCharsets.UTF_8)));
            System.setOut(console);
            Main.main(new String[0]);
        } finally {
            System.setIn(input);
            System.setOut(output);
        }

        return capturedOutput.toString(StandardCharsets.UTF_8);
    }
}
