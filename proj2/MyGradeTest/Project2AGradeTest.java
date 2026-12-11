import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.AssertTree;
import com.sun.source.tree.AssignmentTree;
import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.BlockTree;
import com.sun.source.tree.BreakTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.CompoundAssignmentTree;
import com.sun.source.tree.ConditionalExpressionTree;
import com.sun.source.tree.ContinueTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EmptyStatementTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ExpressionStatementTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.InstanceOfTree;
import com.sun.source.tree.LabeledStatementTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.ModifiersTree;
import com.sun.source.tree.NewArrayTree;
import com.sun.source.tree.NewClassTree;
import com.sun.source.tree.ParenthesizedTree;
import com.sun.source.tree.ReturnTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.TypeCastTree;
import com.sun.source.tree.UnaryTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.SourcePositions;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * Project 2 测试覆盖本地评分，满分 100。
 *
 * <p>阅读 {@code proj2/tests} 里的全部测试，按规格里的 flag 给分。某个场景要在
 * {@code @Test} 里真的发生，并且有断言检查这个 deque。测试里要 {@code new ArrayDeque61B}。
 * 不要求 {@code ArrayDeque61B} 已经写好。
 *
 * <p>放大、缩小按作业里的 staff 行为模拟：底层数组从长度 8 开始，放满后按 2 倍放大，
 * 长度至少 16 且元素个数不超过数组长度的 25% 时，下一次 remove 之前缩小。
 * 规格说 staff 可能和你的实现差 1，所以测试里宁可多加、多删一两个。
 *
 * <p>规格：https://fa26.datastructur.es/projects/proj2/
 *
 * <p>在 IntelliJ 里打开 {@code proj2}，运行 {@code Project2AGradeTest}。
 */
public class Project2AGradeTest {
    /** flag, points, hint. Points must match the {@link Graded} annotations below. */
    private static final String[][] TABLE = {
            {"add_first_from_empty", "3", "新建一个空 ArrayDeque61B，调用 addFirst，再用 assertThat 或 assertEquals 检查它。"},
            {"add_last_from_empty", "3", "新建一个空 ArrayDeque61B，调用 addLast，再断言。"},
            {"add_first_nonempty", "3", "deque 里已经有元素时再调用 addFirst，再断言。"},
            {"add_last_nonempty", "3", "deque 里已经有元素时再调用 addLast，再断言。"},
            {"add_first_trigger_resize", "4", "连续 addFirst 至少 9 次，让长度为 8 的数组先放满再溢出。建议加到 10 次。然后断言内容。"},
            {"add_last_trigger_resize", "4", "连续 addLast 至少 9 次，建议 10 次，然后断言内容。"},
            {"add_first_after_remove_to_empty", "3", "先加入元素，再全部删光，然后 addFirst，并断言。"},
            {"add_last_after_remove_to_empty", "3", "先加入元素，再全部删光，然后 addLast，并断言。"},
            {"remove_first", "3", "至少放 3 个元素，然后 removeFirst，并断言返回值或剩下的内容。"},
            {"remove_last", "3", "至少放 3 个元素，然后 removeLast，并断言。"},
            {"remove_first_to_empty", "3", "删到只剩 1 个元素后再 removeFirst，并断言。"},
            {"remove_last_to_empty", "3", "删到只剩 1 个元素后再 removeLast，并断言。"},
            {"remove_first_to_one", "3", "至少加过 3 个元素，删到只剩 2 个时再 removeFirst，并断言。这次删掉之后应该只剩 1 个。"},
            {"remove_last_to_one", "3", "至少加过 3 个元素，删到只剩 2 个时再 removeLast，并断言。"},
            {"remove_first_trigger_resize", "4", "先 add 至少 9 个，把数组放大到 16。再 removeFirst，直到只剩 4 个或更少之后再删一次。建议删到只剩 2 个。然后断言。"},
            {"remove_last_trigger_resize", "4", "同样先放大，再用 removeLast 删到只剩不超过 4 个之后再删一次。建议删到只剩 2 个，然后断言。"},
            {"get_first_empty", "3", "对空 deque 调用 getFirst，断言结果是 null。"},
            {"get_first_valid", "3", "对非空 deque 调用 getFirst，断言它是第一个元素。"},
            {"get_last_empty", "3", "对空 deque 调用 getLast，断言结果是 null。"},
            {"get_last_valid", "3", "对非空 deque 调用 getLast，断言它是最后一个元素。"},
            {"get_valid", "4", "用合法下标调用 get，并断言取到的元素。"},
            {"get_oob_large", "3", "用过大的下标调用 get，例如 get(1000) 或 get(size())。断言是 null。空 deque 上的 get(0) 不算。"},
            {"get_oob_neg", "3", "用负数下标调用 get，断言是 null。"},
            {"size", "3", "调用 size 并断言返回值。"},
            {"size_after_remove_to_empty", "3", "把加入的元素全部删光，再断言 size。"},
            {"size_after_remove_from_empty", "3", "对空 deque 调用 removeFirst 或 removeLast，再断言 size 仍是 0。"},
            {"is_empty_true", "3", "对空 deque 断言 isEmpty() 为 true。"},
            {"is_empty_false", "3", "对非空 deque 断言 isEmpty() 为 false。"},
            {"to_list_empty", "3", "对空 deque 调用 toList 并断言。空表要得到空列表，不能是 null。"},
            {"to_list_nonempty", "4", "对非空 deque 调用 toList，并断言里面的元素和顺序。"},
            {"resize_up_and_resize_down", "4", "同一个 @Test 里先放大再缩小：连续 add 至少 9 次，再 remove 到只剩很少，两边都要有断言。"},
    };

    private static Set<String> covered;
    private static String analysisError;

    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        checkTable();
        try {
            for (Path file : testFiles()) {
                System.out.println("阅读测试: " + file.toAbsolutePath());
            }
        } catch (RuntimeException e) {
            System.out.println(e.getMessage());
        }
        return GradeMain.run(Project2AGradeTest.class,
                "Project 2 — 测试覆盖（规格里的 flag）");
    }

    private static void checkTable() {
        Map<String, Integer> expected = new LinkedHashMap<>();
        int sum = 0;
        for (String[] row : TABLE) {
            int points = Integer.parseInt(row[1]);
            if (expected.put(row[0], points) != null) {
                throw new IllegalStateException("重复 flag " + row[0]);
            }
            sum += points;
        }
        if (sum != 100) {
            throw new IllegalStateException("flag 分数之和是 " + sum);
        }
        Set<String> seen = new HashSet<>();
        for (Method method : Project2AGradeTest.class.getDeclaredMethods()) {
            Graded graded = method.getAnnotation(Graded.class);
            if (graded == null) {
                continue;
            }
            if (!expected.containsKey(graded.flag())) {
                throw new IllegalStateException(method.getName() + " 的 flag 不在表里: " + graded.flag());
            }
            if (expected.get(graded.flag()) != graded.points()) {
                throw new IllegalStateException(graded.flag() + " 的 @Graded 分数和表不一致");
            }
            if (!seen.add(graded.flag())) {
                throw new IllegalStateException("重复测试 " + graded.flag());
            }
        }
        if (!seen.equals(expected.keySet())) {
            Set<String> missing = new HashSet<>(expected.keySet());
            missing.removeAll(seen);
            throw new IllegalStateException("还没写评分项: " + missing);
        }
    }

    private void require(String flag) {
        load();
        if (analysisError != null) {
            fail(analysisError);
        }
        if (!covered.contains(flag)) {
            String hint = "";
            for (String[] row : TABLE) {
                if (row[0].equals(flag)) {
                    hint = row[2];
                    break;
                }
            }
            fail("未覆盖 " + flag + "。\n" + hint
                    + "\n测试里要 new ArrayDeque61B，并用断言检查这个 deque"
                    + "（toList、get、size、isEmpty、containsExactly，或被断言使用的返回值）。"
                    + "\n循环上界写成具体数字，例如 i < 32。不要超过几千。");
        }
    }

    private static void load() {
        if (covered != null || analysisError != null) {
            return;
        }
        try {
            Set<String> flags = new HashSet<>();
            for (Path file : testFiles()) {
                flags.addAll(analyze(file));
            }
            covered = flags;
            if ("1".equals(System.getenv("GRADE_DEBUG"))) {
                System.out.println("covered " + covered);
            }
        } catch (Throwable thrown) {
            analysisError = thrown.getMessage() == null ? thrown.toString() : thrown.getMessage();
            covered = Set.of();
        }
    }

    static List<Path> testFiles() {
        String override = System.getenv("GRADE_TEST_FILE");
        if (override != null && !override.isBlank()) {
            Path path = Path.of(override);
            if (!Files.isRegularFile(path)) {
                throw new IllegalStateException("GRADE_TEST_FILE 不是可读文件: " + path.toAbsolutePath());
            }
            return List.of(path);
        }
        Path dir = testsDir();
        List<Path> files = new ArrayList<>();
        try (var stream = Files.newDirectoryStream(dir, "*.java")) {
            for (Path file : stream) {
                if (Files.isRegularFile(file)) {
                    files.add(file);
                }
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("读不到测试目录 " + dir + ": " + e.getMessage());
        }
        files.sort((left, right) -> left.getFileName().toString().compareTo(right.getFileName().toString()));
        if (files.isEmpty()) {
            throw new IllegalStateException(dir + " 里没有 .java 测试。");
        }
        return files;
    }

    private static Path testsDir() {
        List<Path> starts = new ArrayList<>();
        starts.add(Path.of("").toAbsolutePath());
        try {
            var source = Project2AGradeTest.class.getProtectionDomain().getCodeSource();
            if (source != null && source.getLocation() != null) {
                starts.add(Path.of(source.getLocation().toURI()));
            }
        } catch (Exception ignored) {
            // Fall through to the working-directory search.
        }
        for (Path start : starts) {
            for (Path dir = start; dir != null; dir = dir.getParent()) {
                Path direct = dir.resolve(Path.of("tests", "ArrayDeque61BTest.java"));
                Path nested = dir.resolve(Path.of("proj2", "tests", "ArrayDeque61BTest.java"));
                if (Files.isRegularFile(direct)) {
                    return direct.getParent();
                }
                if (Files.isRegularFile(nested)) {
                    return nested.getParent();
                }
            }
        }
        throw new IllegalStateException(
                "找不到 proj2/tests/ArrayDeque61BTest.java。请在 proj2 目录下运行，或设置 GRADE_TEST_FILE。");
    }

    private static Set<String> analyze(Path path) throws Exception {
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("需要完整 JDK（含 javac）才能阅读测试文件。");
        }
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager files = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
            JavacTask task = (JavacTask) compiler.getTask(
                    null, files, diagnostics, List.of("-proc:none"), null,
                    files.getJavaFileObjects(path));
            Iterator<? extends CompilationUnitTree> units = task.parse().iterator();
            String errors = errorText(diagnostics);
            if (!errors.isEmpty()) {
                throw new IllegalStateException("测试文件有语法错误，先改到能编译再评分。\n" + errors);
            }
            if (!units.hasNext()) {
                throw new IllegalStateException("没有读到 " + path);
            }
            CompilationUnitTree unit = units.next();
            String source = Files.readString(path);
            SourcePositions positions = Trees.instance(task).getSourcePositions();
            return new Sim(unit, source, positions).covered();
        }
    }

    private static String errorText(DiagnosticCollector<JavaFileObject> diagnostics) {
        StringBuilder text = new StringBuilder();
        for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics()) {
            if (diagnostic.getKind() != Diagnostic.Kind.ERROR) {
                continue;
            }
            text.append("第 ").append(diagnostic.getLineNumber()).append(" 行: ")
                    .append(diagnostic.getMessage(Locale.ENGLISH)).append('\n');
        }
        return text.toString();
    }

    private static boolean hit(String id, Event event) {
        if (!event.checked || event.sizeUnknown) {
            return false;
        }
        return switch (id) {
            case "add_first_from_empty" -> event.op.equals("addFirst") && event.sizeBefore == 0;
            case "add_last_from_empty" -> event.op.equals("addLast") && event.sizeBefore == 0;
            case "add_first_nonempty" -> event.op.equals("addFirst") && event.sizeBefore >= 1;
            case "add_last_nonempty" -> event.op.equals("addLast") && event.sizeBefore >= 1;
            case "add_first_trigger_resize" -> event.op.equals("addFirst") && event.resizeUp;
            case "add_last_trigger_resize" -> event.op.equals("addLast") && event.resizeUp;
            case "add_first_after_remove_to_empty" ->
                    event.op.equals("addFirst") && event.sizeBefore == 0 && event.emptiedBefore;
            case "add_last_after_remove_to_empty" ->
                    event.op.equals("addLast") && event.sizeBefore == 0 && event.emptiedBefore;
            case "remove_first" -> event.op.equals("removeFirst") && event.sizeBefore >= 3;
            case "remove_last" -> event.op.equals("removeLast") && event.sizeBefore >= 3;
            case "remove_first_to_empty" ->
                    event.op.equals("removeFirst") && event.sizeBefore == 1 && event.maxBefore >= 2;
            case "remove_last_to_empty" ->
                    event.op.equals("removeLast") && event.sizeBefore == 1 && event.maxBefore >= 2;
            case "remove_first_to_one" ->
                    event.op.equals("removeFirst") && event.sizeBefore == 2 && event.maxBefore >= 3;
            case "remove_last_to_one" ->
                    event.op.equals("removeLast") && event.sizeBefore == 2 && event.maxBefore >= 3;
            case "remove_first_trigger_resize" -> event.op.equals("removeFirst") && event.resizeDown;
            case "remove_last_trigger_resize" -> event.op.equals("removeLast") && event.resizeDown;
            case "get_first_empty" -> event.op.equals("getFirst") && event.sizeBefore == 0;
            case "get_first_valid" -> event.op.equals("getFirst") && event.sizeBefore >= 1;
            case "get_last_empty" -> event.op.equals("getLast") && event.sizeBefore == 0;
            case "get_last_valid" -> event.op.equals("getLast") && event.sizeBefore >= 1;
            case "get_valid" -> event.op.equals("get") && validIndex(event);
            case "get_oob_large" -> event.op.equals("get") && largeIndex(event);
            case "get_oob_neg" -> event.op.equals("get") && event.indexKnown && event.index < 0;
            case "size" -> event.op.equals("size");
            case "size_after_remove_to_empty" ->
                    event.op.equals("size") && event.sizeBefore == 0 && event.emptiedBefore;
            case "size_after_remove_from_empty" ->
                    event.op.equals("size") && event.sizeBefore == 0 && event.pendingBefore;
            case "is_empty_true" -> event.op.equals("isEmpty") && event.sizeBefore == 0;
            case "is_empty_false" -> event.op.equals("isEmpty") && event.sizeBefore >= 1;
            case "to_list_empty" -> event.op.equals("toList") && event.sizeBefore == 0;
            case "to_list_nonempty" -> event.op.equals("toList") && event.sizeBefore >= 1;
            case "resize_up_and_resize_down" -> false;
            default -> false;
        };
    }

    private static boolean validIndex(Event event) {
        return event.indexKnown && event.index >= 0 && event.index < event.sizeBefore;
    }

    private static boolean largeIndex(Event event) {
        return event.indexKnown && event.index >= event.sizeBefore && (event.sizeBefore > 0 || event.index > 0);
    }

    @Test @Order(1) @Graded(points = 3, flag = "add_first_from_empty")
    @DisplayName("add_first_from_empty: 空 deque 上 addFirst (3)")
    public void addFirstFromEmpty() { require("add_first_from_empty"); }

    @Test @Order(2) @Graded(points = 3, flag = "add_last_from_empty")
    @DisplayName("add_last_from_empty: 空 deque 上 addLast (3)")
    public void addLastFromEmpty() { require("add_last_from_empty"); }

    @Test @Order(3) @Graded(points = 3, flag = "add_first_nonempty")
    @DisplayName("add_first_nonempty: 非空 deque 上 addFirst (3)")
    public void addFirstNonempty() { require("add_first_nonempty"); }

    @Test @Order(4) @Graded(points = 3, flag = "add_last_nonempty")
    @DisplayName("add_last_nonempty: 非空 deque 上 addLast (3)")
    public void addLastNonempty() { require("add_last_nonempty"); }

    @Test @Order(5) @Graded(points = 4, flag = "add_first_trigger_resize")
    @DisplayName("add_first_trigger_resize: addFirst 撑满数组后再加 (4)")
    public void addFirstTriggerResize() { require("add_first_trigger_resize"); }

    @Test @Order(6) @Graded(points = 4, flag = "add_last_trigger_resize")
    @DisplayName("add_last_trigger_resize: addLast 撑满数组后再加 (4)")
    public void addLastTriggerResize() { require("add_last_trigger_resize"); }

    @Test @Order(7) @Graded(points = 3, flag = "add_first_after_remove_to_empty")
    @DisplayName("add_first_after_remove_to_empty: 删空后再 addFirst (3)")
    public void addFirstAfterRemove() { require("add_first_after_remove_to_empty"); }

    @Test @Order(8) @Graded(points = 3, flag = "add_last_after_remove_to_empty")
    @DisplayName("add_last_after_remove_to_empty: 删空后再 addLast (3)")
    public void addLastAfterRemove() { require("add_last_after_remove_to_empty"); }

    @Test @Order(9) @Graded(points = 3, flag = "remove_first")
    @DisplayName("remove_first: 至少 3 个元素时 removeFirst (3)")
    public void removeFirstBasic() { require("remove_first"); }

    @Test @Order(10) @Graded(points = 3, flag = "remove_last")
    @DisplayName("remove_last: 至少 3 个元素时 removeLast (3)")
    public void removeLastBasic() { require("remove_last"); }

    @Test @Order(11) @Graded(points = 3, flag = "remove_first_to_empty")
    @DisplayName("remove_first_to_empty: 最后一个元素 removeFirst (3)")
    public void removeFirstToEmpty() { require("remove_first_to_empty"); }

    @Test @Order(12) @Graded(points = 3, flag = "remove_last_to_empty")
    @DisplayName("remove_last_to_empty: 最后一个元素 removeLast (3)")
    public void removeLastToEmpty() { require("remove_last_to_empty"); }

    @Test @Order(13) @Graded(points = 3, flag = "remove_first_to_one")
    @DisplayName("remove_first_to_one: 剩 2 个时 removeFirst (3)")
    public void removeFirstToOne() { require("remove_first_to_one"); }

    @Test @Order(14) @Graded(points = 3, flag = "remove_last_to_one")
    @DisplayName("remove_last_to_one: 剩 2 个时 removeLast (3)")
    public void removeLastToOne() { require("remove_last_to_one"); }

    @Test @Order(15) @Graded(points = 4, flag = "remove_first_trigger_resize")
    @DisplayName("remove_first_trigger_resize: 占用率不超过 25% 时 removeFirst (4)")
    public void removeFirstTriggerResize() { require("remove_first_trigger_resize"); }

    @Test @Order(16) @Graded(points = 4, flag = "remove_last_trigger_resize")
    @DisplayName("remove_last_trigger_resize: 占用率不超过 25% 时 removeLast (4)")
    public void removeLastTriggerResize() { require("remove_last_trigger_resize"); }

    @Test @Order(17) @Graded(points = 3, flag = "get_first_empty")
    @DisplayName("get_first_empty: 空 deque 的 getFirst (3)")
    public void getFirstEmpty() { require("get_first_empty"); }

    @Test @Order(18) @Graded(points = 3, flag = "get_first_valid")
    @DisplayName("get_first_valid: 非空 getFirst (3)")
    public void getFirstValid() { require("get_first_valid"); }

    @Test @Order(19) @Graded(points = 3, flag = "get_last_empty")
    @DisplayName("get_last_empty: 空 deque 的 getLast (3)")
    public void getLastEmpty() { require("get_last_empty"); }

    @Test @Order(20) @Graded(points = 3, flag = "get_last_valid")
    @DisplayName("get_last_valid: 非空 getLast (3)")
    public void getLastValid() { require("get_last_valid"); }

    @Test @Order(21) @Graded(points = 4, flag = "get_valid")
    @DisplayName("get_valid: 合法下标 get (4)")
    public void getValid() { require("get_valid"); }

    @Test @Order(22) @Graded(points = 3, flag = "get_oob_large")
    @DisplayName("get_oob_large: 过大下标 get (3)")
    public void getOobLarge() { require("get_oob_large"); }

    @Test @Order(23) @Graded(points = 3, flag = "get_oob_neg")
    @DisplayName("get_oob_neg: 负下标 get (3)")
    public void getOobNeg() { require("get_oob_neg"); }

    @Test @Order(24) @Graded(points = 3, flag = "size")
    @DisplayName("size: size 的返回值 (3)")
    public void sizeBasic() { require("size"); }

    @Test @Order(25) @Graded(points = 3, flag = "size_after_remove_to_empty")
    @DisplayName("size_after_remove_to_empty: 删空后的 size (3)")
    public void sizeAfterRemoveToEmpty() { require("size_after_remove_to_empty"); }

    @Test @Order(26) @Graded(points = 3, flag = "size_after_remove_from_empty")
    @DisplayName("size_after_remove_from_empty: 空删一次后的 size (3)")
    public void sizeAfterRemoveFromEmpty() { require("size_after_remove_from_empty"); }

    @Test @Order(27) @Graded(points = 3, flag = "is_empty_true")
    @DisplayName("is_empty_true: 空 deque 的 isEmpty (3)")
    public void isEmptyTrue() { require("is_empty_true"); }

    @Test @Order(28) @Graded(points = 3, flag = "is_empty_false")
    @DisplayName("is_empty_false: 非空 deque 的 isEmpty (3)")
    public void isEmptyFalse() { require("is_empty_false"); }

    @Test @Order(29) @Graded(points = 3, flag = "to_list_empty")
    @DisplayName("to_list_empty: 空 deque 的 toList (3)")
    public void toListEmpty() { require("to_list_empty"); }

    @Test @Order(30) @Graded(points = 4, flag = "to_list_nonempty")
    @DisplayName("to_list_nonempty: 非空 deque 的 toList (4)")
    public void toListNonempty() { require("to_list_nonempty"); }

    @Test @Order(31) @Graded(points = 4, flag = "resize_up_and_resize_down")
    @DisplayName("resize_up_and_resize_down: 同一个测试里先放大再缩小 (4)")
    public void resizeUpAndDown() { require("resize_up_and_resize_down"); }

    private static final class Sim {
        private static final Set<String> DEQUE_OPS = Set.of(
                "addFirst", "addLast", "removeFirst", "removeLast", "toList",
                "getFirst", "getLast", "get", "getRecursive", "size", "isEmpty");
        private static final int LOOP_CAP = 4096;

        private final List<Klass> klasses = new ArrayList<>();
        private final List<Model> models = new ArrayList<>();
        private final List<Event> allEvents = new ArrayList<>();
        private final Set<MethodTree> varargs = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        private Klass current;
        private Scope scope = new Scope(null);
        private Scope staticScope = new Scope(null);
        private Scope fieldScope;
        private boolean asserting;
        private boolean returning;
        private boolean breaking;
        private boolean continuing;
        private Value returned;
        private int depth;
        private int currentTest;

        Sim(CompilationUnitTree unit, String source, SourcePositions positions) {
            List<ClassTree> trees = new ArrayList<>();
            for (Tree decl : unit.getTypeDecls()) {
                if (decl instanceof ClassTree klass) {
                    collect(klass, trees);
                }
            }
            for (ClassTree tree : trees) {
                Klass klass = Klass.from(tree);
                klasses.add(klass);
                for (List<MethodTree> methods : klass.methods.values()) {
                    for (MethodTree method : methods) {
                        if (declaresVarargs(unit, source, positions, method)) {
                            varargs.add(method);
                        }
                    }
                }
            }
            run();
        }

        private static boolean declaresVarargs(CompilationUnitTree unit, String source,
                                                SourcePositions positions, MethodTree method) {
            if (method.getParameters().isEmpty()) {
                return false;
            }
            VariableTree last = method.getParameters().get(method.getParameters().size() - 1);
            long start = positions.getStartPosition(unit, last);
            long end = positions.getEndPosition(unit, last);
            if (start < 0 || end > source.length() || end <= start) {
                return false;
            }
            String text = source.substring((int) start, (int) end);
            int dots = text.indexOf("...");
            int nameAt = text.lastIndexOf(last.getName().toString());
            return dots >= 0 && (nameAt < 0 || dots < nameAt);
        }

        Set<String> covered() {
            Set<String> flags = new HashSet<>();
            int lastTest = Integer.MIN_VALUE;
            boolean sawUp = false;
            for (Event event : allEvents) {
                if (event.testId != lastTest) {
                    sawUp = false;
                    lastTest = event.testId;
                }
                for (String[] row : TABLE) {
                    if (hit(row[0], event)) {
                        flags.add(row[0]);
                    }
                }
                if (event.checked && !event.sizeUnknown && event.resizeUp
                        && (event.op.equals("addFirst") || event.op.equals("addLast"))) {
                    sawUp = true;
                }
                if (sawUp && event.checked && !event.sizeUnknown && event.resizeDown
                        && (event.op.equals("removeFirst") || event.op.equals("removeLast"))) {
                    flags.add("resize_up_and_resize_down");
                }
            }
            if ("1".equals(System.getenv("GRADE_DEBUG"))) {
                for (Event event : allEvents) {
                    if (event.checked) {
                        System.out.println("  " + event);
                    }
                }
            }
            return flags;
        }

        private void run() {
            for (Klass klass : klasses) {
                current = klass;
                staticScope = new Scope(null);
                scope = staticScope;
                asserting = false;
                for (VariableTree field : klass.staticFields) {
                    declareInit(field);
                }
                fieldScope = staticScope;
                for (MethodTree hook : klass.beforeAll) {
                    invokeHelper(hook, List.of());
                }
                int testCounter = 1;
                for (MethodTree test : klass.tests) {
                    currentTest = testCounter++;
                    Scope fields = new Scope(staticScope);
                    fieldScope = fields;
                    scope = fields;
                    asserting = false;
                    returning = false;
                    breaking = false;
                    continuing = false;
                    returned = null;
                    for (VariableTree field : klass.instanceFields) {
                        declareInit(field);
                    }
                    for (MethodTree hook : klass.beforeEach) {
                        invokeHelper(hook, List.of());
                    }
                    scope = new Scope(fields);
                    returning = false;
                    breaking = false;
                    continuing = false;
                    for (VariableTree param : test.getParameters()) {
                        scope.declare(param.getName().toString(), Value.other());
                    }
                    if (test.getBody() != null) {
                        exec(test.getBody());
                    }
                }
            }
        }

        private void declareInit(VariableTree field) {
            Value init = field.getInitializer() == null ? Value.other() : eval(field.getInitializer());
            scope.declare(field.getName().toString(), init);
        }

        private Value invokeHelper(MethodTree method, List<Value> args) {
            if (++depth > 16) {
                depth--;
                taintAll();
                return Value.other();
            }
            boolean savedAssert = asserting;
            boolean savedReturn = returning;
            boolean savedBreak = breaking;
            boolean savedContinue = continuing;
            Value savedValue = returned;
            Scope savedScope = scope;
            returning = false;
            breaking = false;
            continuing = false;
            returned = null;
            asserting = false;
            scope = new Scope(fieldScope == null ? staticScope : fieldScope);
            bindHelperArgs(method, args);
            if (method.getBody() != null) {
                exec(method.getBody());
            }
            Value result = returned == null ? Value.other() : returned;
            depth--;
            asserting = savedAssert;
            returning = savedReturn;
            breaking = savedBreak;
            continuing = savedContinue;
            returned = savedValue;
            scope = savedScope;
            return result;
        }

        private MethodTree findHelper(String name, int arity) {
            MethodTree local = findIn(current, name, arity);
            if (local != null) {
                return local;
            }
            for (Klass klass : klasses) {
                MethodTree method = findIn(klass, name, arity);
                if (method != null) {
                    return method;
                }
            }
            return null;
        }

        private MethodTree findIn(Klass klass, String name, int arity) {
            if (klass == null) {
                return null;
            }
            MethodTree spread = null;
            for (MethodTree method : klass.methods.getOrDefault(name, List.of())) {
                int params = method.getParameters().size();
                if (!varargs.contains(method) && params == arity) {
                    return method;
                }
                int fixed = varargs.contains(method) ? params - 1 : -1;
                if (fixed >= 0 && arity >= fixed) {
                    spread = method;
                }
            }
            return spread;
        }

        private void bindHelperArgs(MethodTree method, List<Value> args) {
            List<? extends VariableTree> params = method.getParameters();
            if (!varargs.contains(method)) {
                for (int i = 0; i < params.size(); i++) {
                    Value value = i < args.size() ? args.get(i) : Value.other();
                    scope.declare(params.get(i).getName().toString(), value);
                }
                return;
            }
            int fixed = params.size() - 1;
            for (int i = 0; i < fixed; i++) {
                scope.declare(params.get(i).getName().toString(), args.get(i));
            }
            List<Value> rest = args.subList(Math.min(fixed, args.size()), args.size());
            Value packed;
            if (rest.size() == 1 && rest.get(0).arrayKnown) {
                packed = rest.get(0);
            } else {
                packed = Value.array(rest.size());
            }
            scope.declare(params.get(fixed).getName().toString(), packed);
        }

        private void exec(StatementTree statement) {
            if (statement == null || returning) {
                return;
            }
            if (statement instanceof BlockTree block) {
                Scope saved = scope;
                scope = new Scope(saved);
                for (StatementTree child : block.getStatements()) {
                    exec(child);
                    if (returning || breaking || continuing) {
                        break;
                    }
                }
                scope = saved;
            } else if (statement instanceof ExpressionStatementTree expression) {
                asserting = statementAsserts(expression);
                eval(expression.getExpression());
                asserting = false;
            } else if (statement instanceof VariableTree variable) {
                declareInit(variable);
            } else if (statement instanceof IfTree branch) {
                Value cond = eval(branch.getCondition());
                if (cond.boolKnown) {
                    exec(cond.boolVal ? branch.getThenStatement() : branch.getElseStatement());
                } else {
                    World shot = snap();
                    exec(branch.getThenStatement());
                    restore(shot);
                    exec(branch.getElseStatement());
                    restore(shot);
                }
            } else if (statement instanceof ForLoopTree loop) {
                execFor(loop);
            } else if (statement instanceof WhileLoopTree loop) {
                execWhile(loop.getCondition(), loop.getStatement(), false);
            } else if (statement instanceof DoWhileLoopTree loop) {
                execWhile(loop.getCondition(), loop.getStatement(), true);
            } else if (statement instanceof ReturnTree ret) {
                returned = ret.getExpression() == null ? Value.other() : eval(ret.getExpression());
                returning = true;
            } else if (statement instanceof BreakTree) {
                breaking = true;
            } else if (statement instanceof ContinueTree) {
                continuing = true;
            } else if (statement instanceof EmptyStatementTree) {
                // nothing to simulate
            } else if (statement instanceof LabeledStatementTree labeled) {
                exec(labeled.getStatement());
            } else if (statement instanceof AssertTree assertion) {
                asserting = true;
                eval(assertion.getCondition());
                asserting = false;
            } else if (statement instanceof EnhancedForLoopTree loop) {
                execForEach(loop);
            } else {
                taintAll();
            }
        }

        private void execFor(ForLoopTree loop) {
            Scope saved = scope;
            scope = new Scope(saved);
            for (StatementTree init : loop.getInitializer()) {
                exec(init);
            }
            boolean finished = false;
            int ran = 0;
            while (ran < LOOP_CAP) {
                if (loop.getCondition() != null) {
                    Value cond = eval(loop.getCondition());
                    if (!cond.boolKnown) {
                        break;
                    }
                    if (!cond.boolVal) {
                        finished = true;
                        break;
                    }
                } else {
                    break;
                }
                if (runBody(loop.getStatement())) {
                    finished = true;
                    break;
                }
                for (ExpressionStatementTree update : loop.getUpdate()) {
                    asserting = false;
                    eval(update.getExpression());
                }
                if (returning) {
                    finished = true;
                    break;
                }
                ran++;
            }
            if (!finished) {
                taintAll();
            }
            scope = saved;
        }

        private void execWhile(ExpressionTree condition, StatementTree body, boolean doFirst) {
            boolean finished = false;
            int ran = 0;
            while (ran < LOOP_CAP) {
                if (doFirst) {
                    if (runBody(body)) {
                        finished = true;
                        break;
                    }
                    if (returning) {
                        finished = true;
                        break;
                    }
                }
                Value cond = eval(condition);
                if (!cond.boolKnown) {
                    break;
                }
                if (!cond.boolVal) {
                    finished = true;
                    break;
                }
                if (!doFirst && runBody(body)) {
                    finished = true;
                    break;
                }
                if (returning) {
                    finished = true;
                    break;
                }
                ran++;
            }
            if (!finished) {
                taintAll();
            }
        }

        private void execForEach(EnhancedForLoopTree loop) {
            Value iterable = eval(loop.getExpression());
            if (!iterable.arrayKnown) {
                taintAll();
                return;
            }
            Scope saved = scope;
            String name = loop.getVariable().getName().toString();
            int times = Math.min(iterable.num, LOOP_CAP);
            for (int i = 0; i < times; i++) {
                scope = new Scope(saved);
                scope.declare(name, Value.other());
                if (runBody(loop.getStatement()) || returning) {
                    break;
                }
            }
            if (iterable.num > LOOP_CAP) {
                taintAll();
            }
            scope = saved;
        }

        /** @return true when the body executed {@code break} */
        private boolean runBody(StatementTree body) {
            boolean savedBreak = breaking;
            boolean savedContinue = continuing;
            breaking = false;
            continuing = false;
            exec(body);
            boolean stop = breaking || returning;
            breaking = savedBreak;
            continuing = savedContinue;
            return stop;
        }

        private Value eval(ExpressionTree expression) {
            if (expression == null) {
                return Value.other();
            }
            if (expression instanceof ParenthesizedTree parens) {
                return eval(parens.getExpression());
            }
            if (expression instanceof TypeCastTree cast) {
                return eval(cast.getExpression());
            }
            if (expression instanceof LiteralTree literal) {
                return literalValue(literal.getValue());
            }
            if (expression instanceof IdentifierTree id) {
                return evalId(id.getName().toString());
            }
            if (expression instanceof MemberSelectTree select) {
                return evalSelect(select);
            }
            if (expression instanceof MethodInvocationTree call) {
                return evalCall(call);
            }
            if (expression instanceof NewClassTree creation) {
                return evalNew(creation);
            }
            if (expression instanceof NewArrayTree array) {
                if (array.getInitializers() != null) {
                    List<Value> items = evalAll(array.getInitializers());
                    return Value.array(items.size());
                }
                return Value.other();
            }
            if (expression instanceof AssignmentTree assignment) {
                Value rhs = eval(assignment.getExpression());
                bind(assignment.getVariable(), rhs);
                return rhs;
            }
            if (expression instanceof CompoundAssignmentTree assignment) {
                return evalCompound(assignment);
            }
            if (expression instanceof UnaryTree unary) {
                return evalUnary(unary);
            }
            if (expression instanceof BinaryTree binary) {
                return evalBinary(binary);
            }
            if (expression instanceof ConditionalExpressionTree conditional) {
                return evalConditional(conditional);
            }
            if (expression instanceof InstanceOfTree) {
                return Value.unknownBool();
            }
            taintAll();
            return Value.other();
        }

        private Value evalId(String name) {
            if (name.equals("true")) {
                return Value.knownBool(true);
            }
            if (name.equals("false")) {
                return Value.knownBool(false);
            }
            if (name.equals("null")) {
                return Value.other();
            }
            Value value = scope.get(name);
            if (value == null) {
                return Value.other();
            }
            if (asserting && value.event != null) {
                markChecked(value.event);
            }
            return value;
        }

        private Value evalSelect(MemberSelectTree select) {
            String name = select.getIdentifier().toString();
            String owner = typeName(select.getExpression());
            if (owner.equals("Integer") || owner.endsWith(".Integer")) {
                if (name.equals("MAX_VALUE")) {
                    return Value.knownInt(Integer.MAX_VALUE);
                }
                if (name.equals("MIN_VALUE")) {
                    return Value.knownInt(Integer.MIN_VALUE);
                }
            }
            eval(select.getExpression());
            return Value.other();
        }

        private Value evalCall(MethodInvocationTree call) {
            String name = methodName(call);
            ExpressionTree receiver = receiverTree(call);
            List<? extends ExpressionTree> argTrees = call.getArguments();
            Value receiverValue = null;
            boolean implicitOrStatic = receiver == null;
            if (receiver instanceof IdentifierTree id) {
                String idName = id.getName().toString();
                if (scope.get(idName) != null) {
                    receiverValue = eval(receiver);
                } else if (idName.equals("this") || idName.equals("super") || idName.equals(current.name)) {
                    implicitOrStatic = true;
                } else {
                    receiverValue = eval(receiver);
                }
            } else if (receiver != null) {
                receiverValue = eval(receiver);
            }

            if (receiverValue != null && receiverValue.kind == Value.Kind.DEQUE && DEQUE_OPS.contains(name)) {
                boolean check = asserting;
                boolean saved = asserting;
                asserting = false;
                List<Value> args = evalAll(argTrees);
                asserting = saved;
                return applyDeque(receiverValue.model, name, args, check);
            }

            if (receiverValue == null && implicitOrStatic) {
                MethodTree helper = findHelper(name, argTrees.size());
                if (helper != null) {
                    boolean saved = asserting;
                    List<Value> args = evalAll(argTrees);
                    Value result = invokeHelper(helper, args);
                    asserting = saved;
                    if (saved && result.event != null) {
                        markChecked(result.event);
                    }
                    return result;
                }
            }

            boolean saved = asserting;
            List<Value> args = evalAll(argTrees);
            asserting = saved;
            if (saved) {
                markIfDeque(receiverValue);
                for (Value arg : args) {
                    markIfDeque(arg);
                }
            }
            if ((name.equals("of") || name.equals("asList")) && args.size() <= LOOP_CAP) {
                if (args.size() == 1 && args.get(0).arrayKnown) {
                    return args.get(0);
                }
                return Value.array(args.size());
            }
            return Value.other();
        }

        private Value evalNew(NewClassTree creation) {
            for (ExpressionTree arg : creation.getArguments()) {
                eval(arg);
            }
            if (isArrayDeque(creation.getIdentifier())) {
                Model model = new Model();
                models.add(model);
                if (creation.getClassBody() != null || !creation.getArguments().isEmpty()) {
                    model.sizeUnknown = true;
                }
                return Value.deque(model);
            }
            if (creation.getClassBody() != null) {
                taintAll();
            }
            return Value.other();
        }

        private Value evalCompound(CompoundAssignmentTree assignment) {
            Value rhs = eval(assignment.getExpression());
            String name = assignedName(assignment.getVariable());
            Value current = name == null ? null : scope.get(name);
            if (current != null && current.numKnown && rhs.numKnown) {
                int combined = switch (assignment.getKind()) {
                    case PLUS_ASSIGNMENT -> current.num + rhs.num;
                    case MINUS_ASSIGNMENT -> current.num - rhs.num;
                    case MULTIPLY_ASSIGNMENT -> current.num * rhs.num;
                    default -> Integer.MIN_VALUE;
                };
                if (assignment.getKind() == Tree.Kind.PLUS_ASSIGNMENT
                        || assignment.getKind() == Tree.Kind.MINUS_ASSIGNMENT
                        || assignment.getKind() == Tree.Kind.MULTIPLY_ASSIGNMENT) {
                    Value updated = Value.knownInt(combined);
                    bind(assignment.getVariable(), updated);
                    return updated;
                }
            }
            if (name != null) {
                scope.set(name, Value.unknownInt());
            }
            return Value.other();
        }

        private Value evalUnary(UnaryTree unary) {
            Tree.Kind kind = unary.getKind();
            if (kind == Tree.Kind.PREFIX_INCREMENT || kind == Tree.Kind.POSTFIX_INCREMENT
                    || kind == Tree.Kind.PREFIX_DECREMENT || kind == Tree.Kind.POSTFIX_DECREMENT) {
                String name = assignedName(unary.getExpression());
                Value current = name == null ? null : scope.get(name);
                int delta = (kind == Tree.Kind.PREFIX_INCREMENT || kind == Tree.Kind.POSTFIX_INCREMENT) ? 1 : -1;
                if (current != null && current.numKnown && name != null) {
                    int next = current.num + delta;
                    scope.set(name, Value.knownInt(next));
                    boolean prefix = kind == Tree.Kind.PREFIX_INCREMENT || kind == Tree.Kind.PREFIX_DECREMENT;
                    return Value.knownInt(prefix ? next : current.num);
                }
                return Value.unknownInt();
            }
            Value value = eval(unary.getExpression());
            if (kind == Tree.Kind.UNARY_MINUS && value.numKnown) {
                return Value.knownInt(-value.num);
            }
            if (kind == Tree.Kind.UNARY_PLUS && value.numKnown) {
                return value;
            }
            if (kind == Tree.Kind.BITWISE_COMPLEMENT && value.numKnown) {
                return Value.knownInt(~value.num);
            }
            if (kind == Tree.Kind.LOGICAL_COMPLEMENT) {
                if (value.boolKnown) {
                    return Value.knownBool(!value.boolVal);
                }
                return Value.unknownBool();
            }
            return Value.other();
        }

        private Value evalBinary(BinaryTree binary) {
            Tree.Kind kind = binary.getKind();
            if (kind == Tree.Kind.CONDITIONAL_AND || kind == Tree.Kind.AND) {
                Value left = eval(binary.getLeftOperand());
                if (left.boolKnown && !left.boolVal) {
                    return Value.knownBool(false);
                }
                Value right = eval(binary.getRightOperand());
                if (left.boolKnown && right.boolKnown) {
                    return Value.knownBool(left.boolVal && right.boolVal);
                }
                return Value.unknownBool();
            }
            if (kind == Tree.Kind.CONDITIONAL_OR || kind == Tree.Kind.OR) {
                Value left = eval(binary.getLeftOperand());
                if (left.boolKnown && left.boolVal) {
                    return Value.knownBool(true);
                }
                Value right = eval(binary.getRightOperand());
                if (left.boolKnown && right.boolKnown) {
                    return Value.knownBool(left.boolVal || right.boolVal);
                }
                return Value.unknownBool();
            }
            Value left = eval(binary.getLeftOperand());
            Value right = eval(binary.getRightOperand());
            if (left.numKnown && right.numKnown) {
                int a = left.num;
                int b = right.num;
                return switch (kind) {
                    case PLUS -> Value.knownInt(a + b);
                    case MINUS -> Value.knownInt(a - b);
                    case MULTIPLY -> Value.knownInt(a * b);
                    case DIVIDE -> b == 0 ? Value.unknownInt() : Value.knownInt(a / b);
                    case REMAINDER -> b == 0 ? Value.unknownInt() : Value.knownInt(a % b);
                    case LESS_THAN -> Value.knownBool(a < b);
                    case GREATER_THAN -> Value.knownBool(a > b);
                    case LESS_THAN_EQUAL -> Value.knownBool(a <= b);
                    case GREATER_THAN_EQUAL -> Value.knownBool(a >= b);
                    case EQUAL_TO -> Value.knownBool(a == b);
                    case NOT_EQUAL_TO -> Value.knownBool(a != b);
                    default -> Value.other();
                };
            }
            if (left.boolKnown && right.boolKnown && kind == Tree.Kind.EQUAL_TO) {
                return Value.knownBool(left.boolVal == right.boolVal);
            }
            if (left.boolKnown && right.boolKnown && kind == Tree.Kind.NOT_EQUAL_TO) {
                return Value.knownBool(left.boolVal != right.boolVal);
            }
            if (kind == Tree.Kind.LESS_THAN || kind == Tree.Kind.GREATER_THAN
                    || kind == Tree.Kind.LESS_THAN_EQUAL || kind == Tree.Kind.GREATER_THAN_EQUAL
                    || kind == Tree.Kind.EQUAL_TO || kind == Tree.Kind.NOT_EQUAL_TO) {
                return Value.unknownBool();
            }
            return Value.other();
        }

        private Value evalConditional(ConditionalExpressionTree conditional) {
            Value cond = eval(conditional.getCondition());
            if (cond.boolKnown) {
                return eval(cond.boolVal ? conditional.getTrueExpression() : conditional.getFalseExpression());
            }
            World shot = snap();
            eval(conditional.getTrueExpression());
            restore(shot);
            eval(conditional.getFalseExpression());
            restore(shot);
            return Value.other();
        }

        private Value applyDeque(Model model, String name, List<Value> args, boolean check) {
            Event event = new Event();
            event.op = name;
            event.model = model;
            event.testId = currentTest;
            event.sizeBefore = model.size;
            event.maxBefore = model.maxSize;
            event.emptiedBefore = model.emptied;
            event.pendingBefore = model.pendingEmptyRemove;
            event.sizeUnknown = model.sizeUnknown;
            event.mutation = name.startsWith("add") || name.startsWith("remove");
            if ((name.equals("get") || name.equals("getRecursive")) && !args.isEmpty() && args.get(0).numKnown) {
                event.indexKnown = true;
                event.index = args.get(0).num;
            }
            if (!model.sizeUnknown) {
                switch (name) {
                    case "addFirst", "addLast" -> {
                        // Staff array starts at 8 and doubles when it is full.
                        if (model.size == model.capacity) {
                            model.capacity *= 2;
                            event.resizeUp = true;
                        }
                        model.size++;
                        model.maxSize = Math.max(model.maxSize, model.size);
                        model.pendingEmptyRemove = false;
                    }
                    case "removeFirst", "removeLast" -> {
                        if (model.size == 0) {
                            model.pendingEmptyRemove = true;
                        } else {
                            // Length >= 16 and usage <= 25%: shrink before this remove.
                            if (model.capacity >= 16 && model.size * 4L <= model.capacity) {
                                while (model.capacity >= 16 && model.size * 4L <= model.capacity) {
                                    model.capacity /= 2;
                                }
                                event.resizeDown = true;
                            }
                            model.size--;
                            if (model.size == 0) {
                                model.emptied = true;
                            }
                        }
                    }
                    default -> {
                    }
                }
            }
            model.events.add(event);
            allEvents.add(event);
            Value result = switch (name) {
                case "size" -> model.sizeUnknown ? Value.unknownInt() : Value.knownInt(model.size);
                case "isEmpty" -> model.sizeUnknown ? Value.unknownBool() : Value.knownBool(model.size == 0);
                default -> Value.other();
            };
            result = result.withEvent(event);
            if (check) {
                markChecked(event);
            }
            return result;
        }

        private void markChecked(Event event) {
            event.checked = true;
            if (event.model == null) {
                return;
            }
            for (Event other : event.model.events) {
                if (other.mutation) {
                    other.checked = true;
                }
            }
        }

        /** {@code assertThat(deque)} counts, including Truth's containsExactly after iterator exists. */
        private void markIfDeque(Value value) {
            if (value == null) {
                return;
            }
            if (value.event != null) {
                markChecked(value.event);
            } else if (value.model != null) {
                for (Event other : value.model.events) {
                    other.checked = true;
                }
            }
        }

        private void bind(ExpressionTree target, Value value) {
            String name = assignedName(target);
            if (name != null) {
                scope.set(name, value);
            }
        }

        private String assignedName(ExpressionTree target) {
            if (target instanceof IdentifierTree id) {
                return id.getName().toString();
            }
            if (target instanceof ParenthesizedTree parens) {
                return assignedName(parens.getExpression());
            }
            if (target instanceof MemberSelectTree select && isThis(select.getExpression())) {
                return select.getIdentifier().toString();
            }
            return null;
        }

        private List<Value> evalAll(List<? extends ExpressionTree> trees) {
            List<Value> values = new ArrayList<>();
            for (ExpressionTree tree : trees) {
                values.add(eval(tree));
            }
            return values;
        }

        private void taintAll() {
            for (Model model : models) {
                model.sizeUnknown = true;
            }
        }

        private World snap() {
            Map<Model, Snap> shot = new IdentityHashMap<>();
            for (Model model : models) {
                shot.put(model, model.snap());
            }
            return new World(shot, allEvents.size());
        }

        private void restore(World world) {
            for (Map.Entry<Model, Snap> entry : world.models.entrySet()) {
                entry.getKey().restore(entry.getValue());
            }
            if (allEvents.size() > world.eventCount) {
                allEvents.subList(world.eventCount, allEvents.size()).clear();
            }
        }
    }

    private static final class World {
        final Map<Model, Snap> models;
        final int eventCount;

        World(Map<Model, Snap> models, int eventCount) {
            this.models = models;
            this.eventCount = eventCount;
        }
    }

    private static final class Klass {
        final String name;
        final List<MethodTree> tests = new ArrayList<>();
        final List<MethodTree> beforeEach = new ArrayList<>();
        final List<MethodTree> beforeAll = new ArrayList<>();
        final List<VariableTree> instanceFields = new ArrayList<>();
        final List<VariableTree> staticFields = new ArrayList<>();
        final Map<String, List<MethodTree>> methods = new HashMap<>();

        Klass(String name) {
            this.name = name;
        }

        static Klass from(ClassTree tree) {
            Klass klass = new Klass(tree.getSimpleName().toString());
            for (Tree member : tree.getMembers()) {
                if (member instanceof MethodTree method && method.getBody() != null) {
                    klass.methods.computeIfAbsent(method.getName().toString(), key -> new ArrayList<>()).add(method);
                    if (hasAnnotation(method, "Test")) {
                        klass.tests.add(method);
                    } else if (hasAnnotation(method, "BeforeEach") || hasAnnotation(method, "Before")) {
                        klass.beforeEach.add(method);
                    } else if (hasAnnotation(method, "BeforeAll")) {
                        klass.beforeAll.add(method);
                    }
                } else if (member instanceof VariableTree field) {
                    if (isStatic(field.getModifiers())) {
                        klass.staticFields.add(field);
                    } else {
                        klass.instanceFields.add(field);
                    }
                }
            }
            return klass;
        }
    }

    private static final class Model {
        int size;
        int maxSize;
        int capacity = 8;
        boolean emptied;
        boolean pendingEmptyRemove;
        boolean sizeUnknown;
        final List<Event> events = new ArrayList<>();

        Snap snap() {
            return new Snap(size, maxSize, capacity, emptied, pendingEmptyRemove, sizeUnknown, events.size());
        }

        void restore(Snap shot) {
            size = shot.size;
            maxSize = shot.maxSize;
            capacity = shot.capacity;
            emptied = shot.emptied;
            pendingEmptyRemove = shot.pendingEmptyRemove;
            sizeUnknown = shot.sizeUnknown;
            if (events.size() > shot.eventCount) {
                events.subList(shot.eventCount, events.size()).clear();
            }
        }
    }

    private record Snap(int size, int maxSize, int capacity, boolean emptied, boolean pendingEmptyRemove,
                         boolean sizeUnknown, int eventCount) {
    }

    private static final class Event {
        String op = "";
        Model model;
        int testId;
        int sizeBefore;
        int maxBefore;
        boolean emptiedBefore;
        boolean pendingBefore;
        boolean sizeUnknown;
        boolean indexKnown;
        int index;
        boolean mutation;
        boolean checked;
        boolean resizeUp;
        boolean resizeDown;

        @Override
        public String toString() {
            return op + " sizeBefore=" + sizeBefore + " max=" + maxBefore
                    + " emptied=" + emptiedBefore + " pending=" + pendingBefore
                    + " index=" + (indexKnown ? Integer.toString(index) : "?")
                    + " unknown=" + sizeUnknown + " checked=" + checked
                    + " up=" + resizeUp + " down=" + resizeDown;
        }
    }

    private static final class Value {
        enum Kind { DEQUE, INT, BOOL, OTHER }

        final Kind kind;
        final Model model;
        final Event event;
        final int num;
        final boolean numKnown;
        final boolean boolVal;
        final boolean boolKnown;
        final boolean arrayKnown;

        private Value(Kind kind, Model model, Event event, int num, boolean numKnown,
                      boolean boolVal, boolean boolKnown, boolean arrayKnown) {
            this.kind = kind;
            this.model = model;
            this.event = event;
            this.num = num;
            this.numKnown = numKnown;
            this.boolVal = boolVal;
            this.boolKnown = boolKnown;
            this.arrayKnown = arrayKnown;
        }

        static Value deque(Model model) {
            return new Value(Kind.DEQUE, model, null, 0, false, false, false, false);
        }

        static Value knownInt(int num) {
            return new Value(Kind.INT, null, null, num, true, false, false, false);
        }

        static Value unknownInt() {
            return new Value(Kind.INT, null, null, 0, false, false, false, false);
        }

        static Value knownBool(boolean value) {
            return new Value(Kind.BOOL, null, null, 0, false, value, true, false);
        }

        static Value unknownBool() {
            return new Value(Kind.BOOL, null, null, 0, false, false, false, false);
        }

        static Value array(int length) {
            return new Value(Kind.OTHER, null, null, length, false, false, false, true);
        }

        static Value other() {
            return new Value(Kind.OTHER, null, null, 0, false, false, false, false);
        }

        Value withEvent(Event event) {
            return new Value(kind, model == null ? event.model : model, event, num, numKnown, boolVal, boolKnown, arrayKnown);
        }
    }

    private static final class Scope {
        final Scope parent;
        final Map<String, Value> locals = new HashMap<>();

        Scope(Scope parent) {
            this.parent = parent;
        }

        Value get(String name) {
            if (locals.containsKey(name)) {
                return locals.get(name);
            }
            return parent == null ? null : parent.get(name);
        }

        void declare(String name, Value value) {
            locals.put(name, value);
        }

        void set(String name, Value value) {
            if (locals.containsKey(name) || parent == null || parent.get(name) == null) {
                locals.put(name, value);
            } else {
                parent.set(name, value);
            }
        }
    }

    private static void collect(ClassTree tree, List<ClassTree> out) {
        out.add(tree);
        for (Tree member : tree.getMembers()) {
            if (member instanceof ClassTree inner) {
                collect(inner, out);
            }
        }
    }

    private static boolean hasAnnotation(MethodTree method, String simpleName) {
        for (AnnotationTree annotation : method.getModifiers().getAnnotations()) {
            if (simpleName.equals(typeName(annotation.getAnnotationType()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isStatic(ModifiersTree modifiers) {
        return modifiers.getFlags().contains(javax.lang.model.element.Modifier.STATIC);
    }

    private static boolean statementAsserts(Tree tree) {
        boolean[] found = {false};
        new TreeScanner<Void, Void>() {
            @Override
            public Void visitMethodInvocation(MethodInvocationTree node, Void unused) {
                if (methodName(node).startsWith("assert")) {
                    found[0] = true;
                }
                return super.visitMethodInvocation(node, unused);
            }

            @Override
            public Void visitAssert(AssertTree node, Void unused) {
                found[0] = true;
                return super.visitAssert(node, unused);
            }
        }.scan(tree, null);
        return found[0];
    }

    private static String methodName(MethodInvocationTree call) {
        ExpressionTree select = call.getMethodSelect();
        if (select instanceof IdentifierTree id) {
            return id.getName().toString();
        }
        if (select instanceof MemberSelectTree member) {
            return member.getIdentifier().toString();
        }
        return "";
    }

    private static ExpressionTree receiverTree(MethodInvocationTree call) {
        ExpressionTree select = call.getMethodSelect();
        if (select instanceof MemberSelectTree member) {
            return member.getExpression();
        }
        return null;
    }

    private static boolean isThis(ExpressionTree expression) {
        return expression instanceof IdentifierTree id && id.getName().contentEquals("this");
    }

    private static boolean isArrayDeque(Tree identifier) {
        String name = typeName(identifier);
        return name.equals("ArrayDeque61B") || name.endsWith(".ArrayDeque61B");
    }

    private static String typeName(Tree tree) {
        if (tree instanceof IdentifierTree id) {
            return id.getName().toString();
        }
        if (tree instanceof MemberSelectTree member) {
            return typeName(member.getExpression()) + "." + member.getIdentifier();
        }
        if (tree instanceof com.sun.source.tree.ParameterizedTypeTree parameterized) {
            return typeName(parameterized.getType());
        }
        return "";
    }

    private static Value literalValue(Object value) {
        if (value instanceof Integer number) {
            return Value.knownInt(number);
        }
        if (value instanceof Long number && number >= Integer.MIN_VALUE && number <= Integer.MAX_VALUE) {
            return Value.knownInt(number.intValue());
        }
        if (value instanceof Short number) {
            return Value.knownInt(number);
        }
        if (value instanceof Byte number) {
            return Value.knownInt(number);
        }
        if (value instanceof Character character) {
            return Value.knownInt(character);
        }
        if (value instanceof Boolean bool) {
            return Value.knownBool(bool);
        }
        return Value.other();
    }
}
