package app;

import app.console.OperationsConsoleListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class Main {
    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext("app")) {
            var listener = context.getBean(OperationsConsoleListener.class);
            var consoleThread = new Thread(listener, "bank-console");
            consoleThread.start();
            waitForConsole(consoleThread);
        }
    }

    private static void waitForConsole(Thread consoleThread) {
        boolean interrupted = false;
        try {
            while (true) {
                try {
                    consoleThread.join();
                    return;
                } catch (InterruptedException exception) {
                    interrupted = true;
                }
            }
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
