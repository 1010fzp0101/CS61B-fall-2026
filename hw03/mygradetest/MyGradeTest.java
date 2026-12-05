import jh61b.grader.GradedTest;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Local Gradescope-style autograder for HW3.
 *
 * <p>Run {@link #main}. Required tests sum to 100 and are all or nothing.
 * Optional practice is scored separately and is not part of that 100.
 * The recursion and {@code new} checks read the compiled bytecode of
 * {@code incrRecursiveDestructive}, which is the hidden staff check described
 * in the spec.
 *
 * <p>Spec: https://fa26.datastructur.es/homeworks/hw03/
 */
@Timeout(value = 5, unit = TimeUnit.SECONDS)
public class MyGradeTest {

    private static final int TIMEOUT_SECONDS = 5;
    private static final Set<String> STARTER_METHODS = Set.of(
            "size", "iterativeSize", "get", "sum", "addLast", "addFirst", "main", "<init>", "<clinit>");
    private static final Set<String> JUMPS = Set.of(
            "goto", "goto_w", "ifeq", "ifne", "iflt", "ifle", "ifgt", "ifge",
            "ifnull", "ifnonnull", "if_icmpeq", "if_icmpne", "if_icmplt", "if_icmpge",
            "if_icmpgt", "if_icmple", "if_acmpeq", "if_acmpne");
    private static final Set<String> ALLOCATES = Set.of("new", "newarray", "anewarray", "multianewarray");
    private static final Pattern INSTRUCTION = Pattern.compile(
            "^\\s+(\\d+):\\s+(\\S+)(?:\\s+(\\S+))?(?:\\s+//\\s*(.*))?$");
    private static final Pattern METHOD_REF = Pattern.compile("Method \"?([^\":]+)\"?:");

    private static Inspection cachedInspection;

    public static void main(String[] args) throws Exception {
        checkPointTable();
        System.out.println("mygradetest — HW3 IntLists");
        System.out.println("All-or-nothing tests, in the CS 61B Gradescope layout.");
        System.out.println("Required is out of 100. Optional practice is not part of that 100.");
        System.out.println();
        double required = runSuite("required");
        System.out.println();
        System.out.println("Optional practice: sum, addLast, addFirst. Not part of the 100.");
        System.out.println();
        runSuite("optional");
        if (required < 100.0) {
            System.exit(1);
        }
    }

    private static void checkPointTable() {
        double required = 0;
        double optional = 0;
        Set<Integer> orders = new LinkedHashSet<>();
        for (Method method : MyGradeTest.class.getDeclaredMethods()) {
            if (method.getAnnotation(Test.class) == null) {
                continue;
            }
            GradedTest graded = method.getAnnotation(GradedTest.class);
            Tag tag = method.getAnnotation(Tag.class);
            Order order = method.getAnnotation(Order.class);
            if (graded == null || tag == null || order == null) {
                throw new IllegalStateException(method.getName() + " is missing @GradedTest, @Tag, or @Order");
            }
            if (!orders.add(order.value())) {
                throw new IllegalStateException("duplicate @Order " + order.value());
            }
            if (tag.value().equals("required")) {
                required += graded.max_score();
            } else if (tag.value().equals("optional")) {
                optional += graded.max_score();
            } else {
                throw new IllegalStateException(method.getName() + " has tag " + tag.value());
            }
        }
        if (required != 100.0) {
            throw new IllegalStateException("required points sum to " + required + ", expected 100");
        }
        if (optional != 40.0) {
            throw new IllegalStateException("optional points sum to " + optional + ", expected 40");
        }
    }

    private static double runSuite(String tag) throws Exception {
        List<Method> tests = new ArrayList<>();
        for (Method method : MyGradeTest.class.getDeclaredMethods()) {
            if (method.getAnnotation(Test.class) == null) {
                continue;
            }
            Tag methodTag = method.getAnnotation(Tag.class);
            if (methodTag != null && methodTag.value().equals(tag)) {
                tests.add(method);
            }
        }
        tests.sort(Comparator.comparingInt(method -> method.getAnnotation(Order.class).value()));

        double earned = 0;
        double max = 0;
        int passed = 0;
        for (Method method : tests) {
            GradedTest graded = method.getAnnotation(GradedTest.class);
            max += graded.max_score();
            System.out.println("Starting test " + graded.number() + ": " + graded.name());
            Throwable failure = runOne(method);
            if (failure == null) {
                earned += graded.max_score();
                passed++;
                System.out.printf("==> Score: %.3f / %.3f%n", graded.max_score(), graded.max_score());
            } else {
                System.out.println("Test Failed!");
                printFailure(failure);
                System.out.printf("==> Score: %.3f / %.3f%n", 0.0, graded.max_score());
            }
            System.out.println("-".repeat(80));
        }
        System.out.printf("Passed: %d/%d tests.%n", passed, tests.size());
        System.out.printf("Score: %.3f/%.3f%n", earned, max);
        return earned;
    }

    private static Throwable runOne(Method method) throws InterruptedException {
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        AtomicBoolean finished = new AtomicBoolean(false);
        Thread thread = new Thread(() -> {
            try {
                method.invoke(new MyGradeTest());
            } catch (InvocationTargetException wrapped) {
                thrown.set(wrapped.getCause() == null ? wrapped : wrapped.getCause());
            } catch (Throwable caught) {
                thrown.set(caught);
            } finally {
                finished.set(true);
            }
        }, "mygradetest-" + method.getName());
        thread.setDaemon(true);
        thread.start();
        thread.join(TimeUnit.SECONDS.toMillis(TIMEOUT_SECONDS));
        if (!finished.get()) {
            thread.interrupt();
            return new AssertionError("Timed out after " + TIMEOUT_SECONDS
                    + " seconds. An infinite loop, or recursion that never hits its base case, will do this.");
        }
        return thrown.get();
    }

    private static void printFailure(Throwable cause) {
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            message = cause.toString();
        }
        String[] lines = message.strip().split("\\R");
        int limit = Math.min(lines.length, 30);
        for (int i = 0; i < limit; i++) {
            System.out.println(lines[i]);
        }
        if (lines.length > limit) {
            System.out.println("...");
        }
        if (!(cause instanceof AssertionError)) {
            StackTraceElement[] trace = cause.getStackTrace();
            int frames = Math.min(trace.length, 8);
            for (int i = 0; i < frames; i++) {
                System.out.println("    at " + trace[i]);
            }
        }
    }

    private static IntList of(int... values) {
        IntList head = null;
        for (int i = values.length - 1; i >= 0; i--) {
            head = new IntList(values[i], head);
        }
        return head;
    }

    private static IntList[] snapshot(IntList head) {
        List<IntList> nodes = new ArrayList<>();
        Set<IntList> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (IntList node = head; node != null; node = node.rest) {
            if (!seen.add(node)) {
                fail("list has a cycle at a node whose first is " + node.first);
            }
            if (nodes.size() > 100_000) {
                fail("list is longer than 100000 nodes");
            }
            nodes.add(node);
        }
        return nodes.toArray(IntList[]::new);
    }

    private static String preview(int[] values) {
        int shown = Math.min(values.length, 12);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < shown; i++) {
            if (i > 0) {
                out.append(" -> ");
            }
            out.append(values[i]);
        }
        if (shown < values.length) {
            out.append(" -> ... (").append(values.length).append(" nodes)");
        }
        return out.toString();
    }

    private static String preview(IntList head) {
        if (head == null) {
            return "null";
        }
        return preview(snapshot(head));
    }

    private static String preview(IntList[] nodes) {
        int[] values = new int[nodes.length];
        for (int i = 0; i < nodes.length; i++) {
            values[i] = nodes[i].first;
        }
        return preview(values);
    }

    private static int manualSum(int... values) {
        int sum = 0;
        for (int value : values) {
            sum += value;
        }
        return sum;
    }

    private static void expectIncr(IntList list, IntList[] nodes, int x, int[] expected) {
        String before = preview(nodes);
        IntList returned = IntList.incrRecursiveDestructive(list, x);
        if (returned == null) {
            fail("incrRecursiveDestructive(" + before + ", " + x + ") returned null. "
                    + "It should return the same list, now " + preview(expected) + ".");
        }
        if (returned != nodes[0]) {
            fail("incrRecursiveDestructive(" + before + ", " + x
                    + ") must return the original list object, not a copy.\n  returned: "
                    + preview(returned));
        }
        IntList[] after = snapshot(list);
        if (after.length != expected.length) {
            fail("incrRecursiveDestructive(" + before + ", " + x + ") changed the length.\n  expected: "
                    + preview(expected) + "\n  actual:   " + preview(after));
        }
        for (int i = 0; i < expected.length; i++) {
            if (after[i] != nodes[i]) {
                fail("incrRecursiveDestructive(" + before + ", " + x + ") replaced node " + i
                        + ". Mutate the existing nodes; do not build a new chain.\n  actual: " + preview(after));
            }
            if (after[i].first != expected[i]) {
                fail("incrRecursiveDestructive(" + before + ", " + x + ") at index " + i
                        + ": expected " + expected[i] + " but found " + after[i].first
                        + ".\n  expected: " + preview(expected) + "\n  actual:   " + preview(after));
            }
            IntList expectedRest = i + 1 < expected.length ? nodes[i + 1] : null;
            if (after[i].rest != expectedRest) {
                fail("incrRecursiveDestructive(" + before + ", " + x
                        + ") changed the rest link of node " + i + ".");
            }
        }
    }

    private static void checkIncr(int x, int... values) {
        IntList list = of(values);
        IntList[] nodes = snapshot(list);
        int[] expected = new int[values.length];
        for (int i = 0; i < values.length; i++) {
            expected[i] = values[i] + x;
        }
        expectIncr(list, nodes, x, expected);
    }

    private static void assertValues(String what, IntList list, int... expected) {
        IntList[] nodes = snapshot(list);
        if (nodes.length != expected.length || !Arrays.equals(valuesOf(nodes), expected)) {
            fail(what + "\n  expected: " + preview(expected) + "\n  actual:   " + preview(nodes));
        }
    }

    private static int[] valuesOf(IntList[] nodes) {
        int[] values = new int[nodes.length];
        for (int i = 0; i < nodes.length; i++) {
            values[i] = nodes[i].first;
        }
        return values;
    }

    private static void assertSameNodes(String what, IntList[] before, IntList[] after, int prefix) {
        if (after.length < prefix || before.length < prefix) {
            fail(what + " shortened the existing chain.");
        }
        for (int i = 0; i < prefix; i++) {
            if (after[i] != before[i]) {
                fail(what + " replaced existing node " + i + ".");
            }
        }
    }

    private static void assertOriginalNodesInOrder(String what, IntList[] oldNodes, IntList[] now) {
        int matched = 0;
        for (IntList node : now) {
            if (matched < oldNodes.length && node == oldNodes[matched]) {
                matched++;
            }
        }
        if (matched != oldNodes.length) {
            fail(what + " dropped or reordered an original node. Every node that was already in the list "
                    + "must still be reachable, in the same order.");
        }
    }

    private static void expectSum(int... values) {
        IntList list = of(values);
        IntList[] before = snapshot(list);
        int[] firsts = valuesOf(before);
        int actual = list.sum();
        int expected = manualSum(values);
        if (actual != expected) {
            fail("sum of " + preview(values) + " should be " + expected + " but was " + actual + ".");
        }
        IntList[] after = snapshot(list);
        if (after.length != before.length) {
            fail("sum changed the length of " + preview(values) + ".");
        }
        for (int i = 0; i < before.length; i++) {
            if (after[i] != before[i] || after[i].first != firsts[i]
                    || after[i].rest != (i + 1 < before.length ? before[i + 1] : null)) {
                fail("sum must not modify the list. Before " + preview(values) + ", after " + preview(after) + ".");
            }
        }
    }

    private static void expectAddLast(int x, int... values) {
        IntList list = of(values);
        IntList[] before = snapshot(list);
        list.addLast(x);
        IntList[] after = snapshot(list);
        int[] expected = Arrays.copyOf(values, values.length + 1);
        expected[expected.length - 1] = x;
        if (!Arrays.equals(valuesOf(after), expected)) {
            fail("addLast(" + x + ") on " + preview(values) + "\n  expected: " + preview(expected)
                    + "\n  actual:   " + preview(after));
        }
        if (after[0] != before[0]) {
            fail("addLast must keep the caller's node as the head of the list.");
        }
        assertSameNodes("addLast(" + x + ")", before, after, before.length);
        for (int i = 0; i < before.length; i++) {
            if (after[i].first != values[i]) {
                fail("addLast changed an existing value. Node " + i + " was " + values[i]
                        + " and is now " + after[i].first + ".");
            }
        }
        if (after[after.length - 1].rest != null) {
            fail("the node added by addLast must be the tail.");
        }
        for (IntList old : before) {
            if (after[after.length - 1] == old) {
                fail("addLast must append a new node, not reuse an existing one as the new tail.");
            }
        }
    }

    private static int[] addedNumbers(int count) {
        Random random = new Random(829);
        int[] values = new int[count];
        for (int i = 0; i < count; i++) {
            values[i] = random.nextInt(0, 800);
        }
        return values;
    }

    /** Staff tests publish a checksum so the oracle can be locked without hard-coding the answers. */
    private static void verifyOracle() {
        int[] added = addedNumbers(1000);
        int sum = added[0] + added[1] + added[2] + added[3] + added[4];
        long product = 1L * added[0] * added[1] * added[2] * added[3] * added[4];
        if (sum != 758 || product != 6929521200L) {
            fail("Internal error: first-five oracle drifted from the staff checksum.");
        }
        int middle = added[499];
        if (middle % 7 != 1 || middle % 11 != 7 || middle % 13 != 10
                || middle % 31 != 26 || middle % 37 != 10) {
            fail("Internal error: middle-number oracle drifted from the staff checksum.");
        }
    }

    private static Inspection inspect() {
        if (cachedInspection == null) {
            cachedInspection = Inspection.ofLoadedClass();
        }
        return cachedInspection;
    }

    private static final class Inspection {
        final boolean recursive;
        final boolean loop;
        final boolean usesNew;
        final String detail;

        Inspection(boolean recursive, boolean loop, boolean usesNew, String detail) {
            this.recursive = recursive;
            this.loop = loop;
            this.usesNew = usesNew;
            this.detail = detail;
        }

        static Inspection ofLoadedClass() {
            String javap = disassemble();
            Map<String, MethodBody> methods = parse(javap);
            MethodBody target = methods.get("incrRecursiveDestructive");
            if (target == null) {
                return new Inspection(false, false, false,
                        "incrRecursiveDestructive was not found in the compiled IntList.");
            }
            boolean recursive = reachesRecursiveCycle("incrRecursiveDestructive", methods, new LinkedHashSet<>());
            boolean loop = hasBackwardJump("incrRecursiveDestructive", methods, new LinkedHashSet<>());
            boolean usesNew = allocates("incrRecursiveDestructive", methods, new LinkedHashSet<>());
            String detail = "";
            if (!recursive) {
                detail = "No recursive call was found. The method itself, or a helper it calls, "
                        + "must call itself. Calling size or get does not count.";
            } else if (loop) {
                detail = "A backward jump (a loop) is in the method or in a helper it uses. "
                        + "Walk the list by calling yourself on the rest, not with while or for.";
            } else if (usesNew) {
                detail = "A new, newarray, anewarray, or multianewarray instruction is in the method "
                        + "or in a helper it uses.";
            }
            return new Inspection(recursive, loop, usesNew, detail);
        }

        private static boolean reachesRecursiveCycle(String name, Map<String, MethodBody> methods, Set<String> stack) {
            if (!stack.add(name)) {
                return !STARTER_METHODS.contains(name);
            }
            MethodBody body = methods.get(name);
            if (body == null || STARTER_METHODS.contains(name)) {
                stack.remove(name);
                return false;
            }
            for (String callee : body.calls) {
                if (reachesRecursiveCycle(callee, methods, stack)) {
                    stack.remove(name);
                    return true;
                }
            }
            stack.remove(name);
            return false;
        }

        private static boolean hasBackwardJump(String name, Map<String, MethodBody> methods, Set<String> seen) {
            if (!seen.add(name) || STARTER_METHODS.contains(name)) {
                return false;
            }
            MethodBody body = methods.get(name);
            if (body == null) {
                return false;
            }
            if (body.backwardJump) {
                return true;
            }
            for (String callee : body.calls) {
                if (hasBackwardJump(callee, methods, seen)) {
                    return true;
                }
            }
            return false;
        }

        private static boolean allocates(String name, Map<String, MethodBody> methods, Set<String> seen) {
            if (!seen.add(name) || STARTER_METHODS.contains(name)) {
                return false;
            }
            MethodBody body = methods.get(name);
            if (body == null) {
                return false;
            }
            if (body.allocates) {
                return true;
            }
            for (String callee : body.calls) {
                if (allocates(callee, methods, seen)) {
                    return true;
                }
            }
            return false;
        }

        private static String disassemble() {
            try {
                Path javap = Path.of(System.getProperty("java.home"), "bin", "javap");
                Path classpath = classpathRoot();
                Process process = new ProcessBuilder(
                        javap.toString(), "-c", "-p", "-classpath", classpath.toString(), "IntList")
                        .redirectErrorStream(true)
                        .start();
                byte[] output = process.getInputStream().readAllBytes();
                if (!process.waitFor(10, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    fail("javap timed out while reading IntList bytecode.");
                }
                String text = new String(output, StandardCharsets.UTF_8);
                if (process.exitValue() != 0) {
                    fail("javap could not disassemble IntList:\n" + text);
                }
                return text;
            } catch (AssertionError failed) {
                throw failed;
            } catch (Exception e) {
                fail("Could not disassemble IntList: " + e);
                return "";
            }
        }

        private static Path classpathRoot() throws URISyntaxException {
            CodeSource source = IntList.class.getProtectionDomain().getCodeSource();
            if (source != null && source.getLocation() != null) {
                return Path.of(source.getLocation().toURI());
            }
            URL resource = IntList.class.getResource("/IntList.class");
            if (resource == null) {
                fail("IntList.class is not on the classpath.");
            }
            return Path.of(resource.toURI()).getParent();
        }

        private static Map<String, MethodBody> parse(String javap) {
            Map<String, MethodBody> methods = new LinkedHashMap<>();
            MethodBody current = null;
            for (String line : javap.split("\\R")) {
                if (line.startsWith("  ") && !line.startsWith("   ") && line.contains("(") && line.endsWith(";")) {
                    String trimmed = line.trim();
                    int paren = trimmed.indexOf('(');
                    String before = trimmed.substring(0, paren).trim();
                    int space = before.lastIndexOf(' ');
                    String name = space < 0 ? before : before.substring(space + 1);
                    current = new MethodBody();
                    methods.put(name, current);
                    continue;
                }
                if (current == null) {
                    continue;
                }
                Matcher matcher = INSTRUCTION.matcher(line);
                if (!matcher.matches()) {
                    continue;
                }
                int offset = Integer.parseInt(matcher.group(1));
                String op = matcher.group(2);
                String argument = matcher.group(3);
                String comment = matcher.group(4);
                if (ALLOCATES.contains(op)) {
                    current.allocates = true;
                }
                if (JUMPS.contains(op) && argument != null) {
                    try {
                        int target = Integer.parseInt(argument);
                        if (target < offset) {
                            current.backwardJump = true;
                        }
                    } catch (NumberFormatException ignored) {
                        // Not a branch target.
                    }
                }
                if (comment != null && op.startsWith("invoke")) {
                    Matcher method = METHOD_REF.matcher(comment);
                    if (method.find()) {
                        String raw = method.group(1);
                        String owner = "IntList";
                        String name = raw;
                        int dot = raw.lastIndexOf('.');
                        if (dot >= 0) {
                            owner = raw.substring(0, dot);
                            name = raw.substring(dot + 1);
                        }
                        if (owner.equals("IntList")) {
                            current.calls.add(name);
                        }
                    }
                }
            }
            return methods;
        }
    }

    private static final class MethodBody {
        final Set<String> calls = new LinkedHashSet<>();
        boolean backwardJump;
        boolean allocates;
    }

    @Test
    @Order(1)
    @Tag("required")
    @GradedTest(number = "1.1", name = "Spec example 5 -> 7 -> 9 plus 3 is destructive", max_score = 10)
    public void specExample() {
        IntList list = new IntList(5, null);
        list.rest = new IntList(7, null);
        list.rest.rest = new IntList(9, null);
        IntList[] nodes = snapshot(list);
        expectIncr(list, nodes, 3, new int[] {8, 10, 12});
        nodes[0].first = 42;
        if (list.first != 42) {
            fail("L and the returned list must be the same object.");
        }
    }

    @Test
    @Order(2)
    @Tag("required")
    @GradedTest(number = "1.2", name = "Single-node list", max_score = 5)
    public void singleNode() {
        checkIncr(3, 5);
        checkIncr(-8, 0);
        checkIncr(1, -1);
    }

    @Test
    @Order(3)
    @Tag("required")
    @GradedTest(number = "1.3", name = "Two-node list, tail rest is null", max_score = 5)
    public void twoNodes() {
        checkIncr(2, 8, -3);
        checkIncr(-1, 0, 0);
    }

    @Test
    @Order(4)
    @Tag("required")
    @GradedTest(number = "1.4", name = "Adding zero keeps every value and every node", max_score = 5)
    public void addZero() {
        checkIncr(0, 4);
        checkIncr(0, 4, -2, 0, 11);
    }

    @Test
    @Order(5)
    @Tag("required")
    @GradedTest(number = "1.5", name = "Negative increment", max_score = 5)
    public void negativeIncrement() {
        checkIncr(-2, 10, 1, -4);
        checkIncr(-5, 3, 0, -3);
    }

    @Test
    @Order(6)
    @Tag("required")
    @GradedTest(number = "1.6", name = "List already holds negatives and zero", max_score = 5)
    public void negativeAndZeroValues() {
        checkIncr(4, 0, -1, -20, 5);
        checkIncr(1, -100, 100, -100);
    }

    @Test
    @Order(7)
    @Tag("required")
    @GradedTest(number = "1.7", name = "Length 12", max_score = 5)
    public void mediumList() {
        int[] values = new int[12];
        for (int i = 0; i < values.length; i++) {
            values[i] = i - 6;
        }
        checkIncr(13, values);
    }

    @Test
    @Order(8)
    @Tag("required")
    @GradedTest(number = "1.8", name = "Length 400", max_score = 6)
    public void longList() {
        int[] values = new int[400];
        for (int i = 0; i < values.length; i++) {
            values[i] = i * 3 - 100;
        }
        checkIncr(-7, values);
    }

    @Test
    @Order(9)
    @Tag("required")
    @GradedTest(number = "1.9", name = "Shared tail is mutated in place", max_score = 8)
    public void sharedTail() {
        IntList tail = of(4, 5, 6);
        IntList[] tailNodes = snapshot(tail);
        IntList head = new IntList(1, tail);
        IntList[] nodes = snapshot(head);
        expectIncr(head, nodes, 2, new int[] {3, 6, 7, 8});
        if (tail != tailNodes[0] || tail.rest != tailNodes[1] || tail.rest.rest != tailNodes[2]) {
            fail("the shared tail nodes were replaced.");
        }
        if (tail.first != 6 || tail.rest.first != 7 || tail.rest.rest.first != 8 || tail.rest.rest.rest != null) {
            fail("A second reference into the same chain must see the incremented values. Tail is now "
                    + preview(tail) + ".");
        }
    }

    @Test
    @Order(10)
    @Tag("required")
    @GradedTest(number = "1.10", name = "A list that shares no nodes is untouched", max_score = 4)
    public void disjointListUntouched() {
        IntList other = of(9, 8, 7);
        IntList[] frozen = snapshot(other);
        checkIncr(5, 1, 2, 3, 4);
        assertValues("a disjoint list was modified", other, 9, 8, 7);
        assertSameNodes("incrRecursiveDestructive", frozen, snapshot(other), frozen.length);
    }

    @Test
    @Order(11)
    @Tag("required")
    @GradedTest(number = "1.11", name = "A second call accumulates and keeps the same nodes", max_score = 6)
    public void successiveCalls() {
        IntList list = of(1, 1, 1, -5);
        IntList[] nodes = snapshot(list);
        expectIncr(list, nodes, 1, new int[] {2, 2, 2, -4});
        expectIncr(list, nodes, 4, new int[] {6, 6, 6, 0});
    }

    @Test
    @Order(12)
    @Tag("required")
    @GradedTest(number = "1.12", name = "int overflow wraps, as Java addition does", max_score = 6)
    public void intWrap() {
        checkIncr(1, Integer.MAX_VALUE, -1, Integer.MIN_VALUE);
        checkIncr(Integer.MIN_VALUE, 0, 1, -1);
    }

    @Test
    @Order(13)
    @Tag("required")
    @GradedTest(number = "1.13", name = "Hidden: recursive, and not a loop", max_score = 10)
    public void mustBeRecursive() {
        Inspection inspection = inspect();
        if (!inspection.recursive || inspection.loop) {
            fail("Hidden test: incrRecursiveDestructive must be recursive. " + inspection.detail);
        }
    }

    @Test
    @Order(14)
    @Tag("required")
    @GradedTest(number = "1.14", name = "Hidden: does not use new", max_score = 5)
    public void mustNotUseNew() {
        Inspection inspection = inspect();
        if (inspection.usesNew) {
            fail("Hidden test: incrRecursiveDestructive must not use new. " + inspection.detail);
        }
    }

    @Test
    @Order(15)
    @Tag("required")
    @GradedTest(number = "2.1", name = "firstFiveNumbers, the five numbers added first", max_score = 10)
    public void firstFiveNumbersExact() {
        verifyOracle();
        int[] actual = IntListMystery.firstFiveNumbers();
        int[] expected = Arrays.copyOf(addedNumbers(5), 5);
        if (actual == null) {
            fail("firstFiveNumbers() returned null.");
        }
        if (actual.length != 5) {
            fail("firstFiveNumbers() should return 5 numbers, returned " + actual.length + ".");
        }
        // mystery() inserts at the front, so head-to-tail is the reverse of the order the
        // numbers were added. The course test only checks the sum and product, which are
        // the same either way. Accept any order of those five numbers.
        int[] actualSorted = actual.clone();
        int[] expectedSorted = expected.clone();
        Arrays.sort(actualSorted);
        Arrays.sort(expectedSorted);
        if (!Arrays.equals(actualSorted, expectedSorted)) {
            fail("firstFiveNumbers() should be the first five numbers added. Order does not matter.\n  actual:   "
                    + Arrays.toString(actual) + "\n  expected: " + Arrays.toString(expected)
                    + " in any order");
        }
    }

    @Test
    @Order(16)
    @Tag("required")
    @GradedTest(number = "2.2", name = "middleNumber is the 500th number added", max_score = 5)
    public void middleNumberExact() {
        verifyOracle();
        int expected = addedNumbers(500)[499];
        int actual = IntListMystery.middleNumber();
        if (actual != expected) {
            fail("middleNumber() should be the 500th number added, when the list grows from 499 elements to 500.\n"
                    + "  actual:   " + actual + "\n  expected: " + expected);
        }
    }

    @Test
    @Order(17)
    @Tag("optional")
    @GradedTest(number = "3.1", name = "sum of one node", max_score = 2)
    public void sumSingleton() {
        expectSum(7);
        expectSum(0);
        expectSum(-9);
    }

    @Test
    @Order(18)
    @Tag("optional")
    @GradedTest(number = "3.2", name = "sum of mixed values, and sum does not mutate", max_score = 4)
    public void sumMixed() {
        expectSum(4, -8, 0, 15, -3, 100, -50);
        expectSum(1, 2, 3, 4, 5);
    }

    @Test
    @Order(19)
    @Tag("optional")
    @GradedTest(number = "3.3", name = "sum of 50 nodes", max_score = 3)
    public void sumLong() {
        int[] values = new int[50];
        for (int i = 0; i < values.length; i++) {
            values[i] = i - 20;
        }
        expectSum(values);
    }

    @Test
    @Order(20)
    @Tag("optional")
    @GradedTest(number = "3.4", name = "sum wraps like Java int addition", max_score = 3)
    public void sumWrap() {
        expectSum(Integer.MAX_VALUE, 1);
        expectSum(Integer.MIN_VALUE, -1);
    }

    @Test
    @Order(21)
    @Tag("optional")
    @GradedTest(number = "3.5", name = "addLast on one node", max_score = 3)
    public void addLastSingleton() {
        expectAddLast(-8, 5);
        expectAddLast(0, 0);
    }

    @Test
    @Order(22)
    @Tag("optional")
    @GradedTest(number = "3.6", name = "addLast keeps every old node and its value", max_score = 4)
    public void addLastPreservesNodes() {
        expectAddLast(9, 5, 7, 1);
        expectAddLast(-2, -4, 0, 4, 8);
    }

    @Test
    @Order(23)
    @Tag("optional")
    @GradedTest(number = "3.7", name = "addLast ten times", max_score = 3)
    public void addLastRepeated() {
        IntList list = of(0);
        IntList head = list;
        for (int value = 1; value <= 10; value++) {
            list.addLast(value);
        }
        if (list != head) {
            fail("addLast must leave the caller's reference pointing at the same head node.");
        }
        int[] expected = new int[11];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = i;
        }
        assertValues("addLast 1 through 10 onto (0)", list, expected);
    }

    @Test
    @Order(24)
    @Tag("optional")
    @GradedTest(number = "3.8", name = "addLast is visible through a shared tail", max_score = 4)
    public void addLastSharedTail() {
        IntList tail = of(1, 2);
        IntList[] tailNodes = snapshot(tail);
        IntList head = new IntList(9, tail);
        head.addLast(3);
        assertValues("addLast on a list whose tail is shared", head, 9, 1, 2, 3);
        assertValues("the shared tail after addLast", tail, 1, 2, 3);
        if (tail != tailNodes[0] || tail.rest != tailNodes[1] || tail.rest.rest == null || tail.rest.rest.first != 3) {
            fail("addLast must hang the new node off the existing tail, so another reference to that tail sees it.");
        }
    }

    @Test
    @Order(25)
    @Tag("optional")
    @GradedTest(number = "3.9", name = "addFirst on one node", max_score = 3)
    public void addFirstSingleton() {
        IntList list = of(5);
        IntList head = list;
        list.addFirst(3);
        if (list != head) {
            fail("addFirst must change the existing head node. The caller has no new reference to assign.");
        }
        assertValues("addFirst(3) on (5)", list, 3, 5);
        if (list.rest == head || list.rest == null || list.rest.rest != null) {
            fail("addFirst(3) on (5) should be 3 -> 5, and 5 must live in a following node.");
        }
    }

    @Test
    @Order(26)
    @Tag("optional")
    @GradedTest(number = "3.10", name = "addFirst keeps the head and the old nodes in order", max_score = 4)
    public void addFirstPreservesNodes() {
        IntList list = of(5, 7, 9, 11);
        IntList head = list;
        IntList[] oldNodes = snapshot(list);
        list.addFirst(-4);
        if (list != head) {
            fail("addFirst must keep the caller's node as the head.");
        }
        assertValues("addFirst(-4) on (5 -> 7 -> 9 -> 11)", list, -4, 5, 7, 9, 11);
        assertOriginalNodesInOrder("addFirst", oldNodes, snapshot(list));
    }

    @Test
    @Order(27)
    @Tag("optional")
    @GradedTest(number = "3.11", name = "addFirst three times", max_score = 3)
    public void addFirstRepeated() {
        IntList list = of(0);
        IntList head = list;
        list.addFirst(1);
        list.addFirst(2);
        list.addFirst(3);
        if (list != head) {
            fail("addFirst must keep the original head object.");
        }
        assertValues("addFirst 1, then 2, then 3 onto (0)", list, 3, 2, 1, 0);
    }

    @Test
    @Order(28)
    @Tag("optional")
    @GradedTest(number = "3.12", name = "addFirst and addLast leave a disjoint list alone", max_score = 2)
    public void destructiveOpsLeaveDisjointList() {
        IntList other = of(4, 5);
        IntList[] frozen = snapshot(other);
        IntList list = of(1);
        list.addFirst(2);
        list.addLast(3);
        assertValues("the list that was edited", list, 2, 1, 3);
        assertValues("a disjoint list", other, 4, 5);
        assertSameNodes("addFirst/addLast", frozen, snapshot(other), frozen.length);
    }

    @Test
    @Order(29)
    @Tag("optional")
    @GradedTest(number = "3.13", name = "addFirst, addLast, and sum together", max_score = 2)
    public void addFirstAddLastAndSum() {
        IntList list = of(2, 3);
        IntList head = list;
        list.addFirst(1);
        list.addLast(4);
        if (list != head) {
            fail("the caller's reference must still be the head after addFirst and addLast.");
        }
        assertValues("addFirst(1) then addLast(4) on (2 -> 3)", list, 1, 2, 3, 4);
        int sum = list.sum();
        if (sum != 10) {
            fail("after building 1 -> 2 -> 3 -> 4, sum should be 10 but was " + sum + ".");
        }
        assertValues("sum must not destroy the list", list, 1, 2, 3, 4);
    }
}
