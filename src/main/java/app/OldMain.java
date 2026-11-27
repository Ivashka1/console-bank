package app;

import app.console.OperationsConsoleListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class OldMain {
    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext("app")) {
            context.getBean(OperationsConsoleListener.class).run();
        }
    }
}
