import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Runs {@code @Test} methods and prints an all-or-nothing score. */
final class GradeMain {
    private GradeMain() {
    }

    static int run(Class<?> type, String title, int expected) {
        System.setProperty("java.awt.headless", "true");
        List<Method> tests = testsOf(type);
        int table = 0;
        for (Method method : tests) {
            table += method.getAnnotation(Graded.class).points();
        }
        if (table != expected) {
            throw new IllegalStateException(type.getSimpleName() + " 的分数加起来是 " + table + "，应该是 " + expected + "。");
        }

        System.out.println(title);
        System.out.println("每一项全对才得分，满分 " + expected + "。");
        System.out.println("-".repeat(72));

        int earned = 0;
        int passed = 0;
        for (Method method : tests) {
            int points = method.getAnnotation(Graded.class).points();
            int timeoutMs = method.getAnnotation(Graded.class).timeoutMs();
            DisplayName displayName = method.getAnnotation(DisplayName.class);
            String label = displayName == null ? method.getName() : displayName.value();
            Throwable failure = runOne(type, method, timeoutMs);
            if (failure == null) {
                earned += points;
                passed++;
                System.out.printf(" PASS  %2d/%-2d  %s%n", points, points, label);
            } else {
                System.out.printf(" FAIL   0/%-2d  %s%n", points, label);
                printFailure(failure);
            }
        }

        System.out.println("-".repeat(72));
        System.out.printf("通过 %d / %d    得分 %d / %d%n", passed, tests.size(), earned, expected);
        return earned;
    }

    private static List<Method> testsOf(Class<?> type) {
        List<Method> tests = new ArrayList<>();
        for (Method method : type.getDeclaredMethods()) {
            if (method.getAnnotation(Test.class) == null) {
                continue;
            }
            if (method.getAnnotation(Graded.class) == null || method.getAnnotation(Order.class) == null) {
                throw new IllegalStateException(method.getName() + " 缺少 @Graded 或 @Order。");
            }
            tests.add(method);
        }
        tests.sort(Comparator.comparingInt(method -> method.getAnnotation(Order.class).value()));
        return tests;
    }

    private static Throwable runOne(Class<?> type, Method method, int timeoutMs) {
        final Throwable[] thrown = new Throwable[1];
        final boolean[] finished = {false};
        Thread thread = new Thread(() -> {
            try {
                method.invoke(type.getDeclaredConstructor().newInstance());
            } catch (InvocationTargetException wrapped) {
                thrown[0] = wrapped.getCause() == null ? wrapped : wrapped.getCause();
            } catch (Throwable caught) {
                thrown[0] = caught;
            } finally {
                finished[0] = true;
            }
        }, "mygradetest-" + method.getName());
        thread.setDaemon(true);
        thread.start();
        try {
            thread.join(timeoutMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return e;
        }
        if (!finished[0]) {
            return new AssertionError("超过 " + (timeoutMs / 1000.0) + " 秒还没结束。死循环，或者每次查询都重新读大文件，都会这样。");
        }
        return thrown[0];
    }

    private static void printFailure(Throwable cause) {
        if (cause == null) {
            System.out.println("        (没有异常信息)");
            return;
        }
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            message = cause.toString();
        }
        String[] lines = message.strip().split("\\R");
        int limit = Math.min(lines.length, 28);
        for (int i = 0; i < limit; i++) {
            System.out.println("        " + lines[i]);
        }
        if (lines.length > limit) {
            System.out.println("        ...");
        }
        if (!(cause instanceof AssertionError)) {
            StackTraceElement[] trace = cause.getStackTrace();
            int frames = Math.min(trace.length, 8);
            for (int i = 0; i < frames; i++) {
                System.out.println("        at " + trace[i]);
            }
        }
    }
}
