import edu.princeton.cs.algs4.In;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Lab 5 本地评分，满分 100。
 *
 * <p>对照规格检查 {@code Star} 的 {@code compareTo} 和 {@code main}、
 * {@code WordComparators} 里的三个比较器、{@code WordFinder.findMax}，
 * 以及 Moby Dick 里小写元音最多的单词。Wikipedia 那一步不计分。
 *
 * <p>规格：https://fa26.datastructur.es/labs/lab05/
 *
 * <p>在 IntelliJ 里打开 {@code lab05}，运行 {@code Lab5GradeTest}。
 * 工作目录要是 {@code lab05} 这个模块目录。
 */
public class Lab5GradeTest {
    private static final Pattern COLLECTIONS_MAX = Pattern.compile(
            "Collections\\s*(?:\\.\\s*max\\s*\\(|::\\s*max\\b)");
    private static final Pattern STATIC_MAX_IMPORT = Pattern.compile(
            "import\\s+static\\s+java\\.util\\.Collections\\s*\\.\\s*(?:max|\\*)\\s*;");
    private static final Pattern MAX_CALL = Pattern.compile("(?<![\\w$.])max\\s*\\(");
    private static final Pattern FIND_MAX_CALL = Pattern.compile("(?<![\\w$])findMax\\s*\\(");

    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        System.out.println("规格: https://fa26.datastructur.es/labs/lab05/");
        return GradeMain.run(Lab5GradeTest.class, "Lab 5 — Comparables 和 Comparators");
    }

    @Test
    @Order(1)
    @Graded(points = 4)
    @DisplayName("Star 实现 Comparable<Star> (4)")
    public void comparableShape() {
        for (Type iface : Star.class.getGenericInterfaces()) {
            if (iface.getTypeName().equals("java.lang.Comparable<Star>")) {
                return;
            }
        }
        throw new AssertionError("把 Star 改成 implements Comparable<Star>。compareTo 按 massMsun 比较。");
    }

    @Test
    @Order(2)
    @Graded(points = 4)
    @DisplayName("质量相同则 compareTo 返回 0，名字、距离、星等都不参与 (4)")
    public void compareEqualMass() {
        Star alpha = new Star("Alpha", 4.2, 1.25, -1.0);
        Star beta = new Star("Beta", 0.01, 1.25, 8.0);
        assertSign("质量都是 1.25", compareStars(alpha, beta), 0);
        assertSign("反过来比较", compareStars(beta, alpha), 0);
        assertSign("自己和自己", compareStars(alpha, alpha), 0);
    }

    @Test
    @Order(3)
    @Graded(points = 6)
    @DisplayName("更重的星返回正数，更轻的星返回负数 (6)")
    public void compareByHeavierAndLighter() {
        Star heavy = star("Heavy", 0.9);
        Star light = star("Light", 0.2);
        assertSign("0.9 比 0.2 重", compareStars(heavy, light), 1);
        assertSign("0.2 比 0.9 轻", compareStars(light, heavy), -1);
        assertSign("-1 比 0 轻", compareStars(star("Neg", -1.0), star("Zero", 0.0)), -1);
        assertSign("2.5 比 0.5 重", compareStars(star("Big", 2.5), star("Small", 0.5)), 1);
    }

    @Test
    @Order(4)
    @Graded(points = 6)
    @DisplayName("只按质量排序，很接近的质量也不能当成相等 (6)")
    public void compareSortsByMass() {
        List<Star> stars = new ArrayList<>();
        stars.add(star("m", 0.5));
        stars.add(star("a", 2.0));
        stars.add(star("z", 2.0));
        stars.add(star("b", -3.0));
        stars.add(star("c", 1.0000001));
        stars.add(star("d", 1.0));
        stars.add(star("e", 0.0));
        stars.add(new Star("far", 99.0, 0.5, 9.0));
        try {
            sortStars(stars);
        } catch (ClassCastException e) {
            throw new AssertionError("Star 要实现 Comparable<Star>，才能按质量排序。");
        } catch (IllegalArgumentException e) {
            throw new AssertionError("compareTo 不一致。质量相等要返回 0，并且只比较 massMsun。");
        }
        double previous = Double.NEGATIVE_INFINITY;
        for (Star item : stars) {
            double mass = massOf(item);
            if (mass < previous) {
                throw new AssertionError("排序结果不是按质量从小到大。compareTo 只比较 massMsun。");
            }
            previous = mass;
        }
        assertSign("1.0000001 比 1.0 重", compareStars(star("c", 1.0000001), star("d", 1.0)), 1);
        assertSign("质量同为 2", compareStars(star("z", 2.0), star("a", 2.0)), 0);
        assertSign("质量同为 0.5，距离和星等不同",
                compareStars(new Star("near", 1.0, 0.5, 0.0), new Star("far", 99.0, 0.5, 9.0)), 0);
    }

    @Test
    @Order(5)
    @Graded(points = 4)
    @DisplayName("质量并列时 Collections.max 保留先出现的那颗星 (4)")
    public void maxKeepsFirstTie() {
        if (!Comparable.class.isAssignableFrom(Star.class)) {
            throw new AssertionError("Star 要实现 Comparable<Star>，Collections.max 才能用。");
        }
        Star first = star("First", 3.0);
        Star later = star("Later", 3.0);
        Star light = star("Light", 1.0);
        Star heavy = star("Heavy", 4.0);
        try {
            if (maxStar(List.of(first, light, later)) != first) {
                throw new AssertionError("两颗星质量相同时 compareTo 要返回 0。"
                        + "Collections.max 会留下先出现的那颗，这里应该是 First，而不是 Later。");
            }
            if (maxStar(List.of(light, first, heavy)) != heavy) {
                throw new AssertionError("Collections.max 应该返回质量最大的 Heavy。");
            }
        } catch (ClassCastException e) {
            throw new AssertionError("Star 要实现 Comparable<Star>。compareTo 要能接收另一个 Star。");
        }
    }

    @Test
    @Order(6)
    @Graded(points = 6)
    @DisplayName("Star.main 只打印质量最大的那颗星 (6)")
    public void mainPrintsHeaviest() {
        requireLabDirectory();
        Star best = heaviestInFile();
        String output = captureMain("Star.main", () -> Star.main(new String[0]));
        List<String> lines = outputLines(output);
        if (lines.size() != 1 || !lines.get(0).equals(best.toString())) {
            throw new AssertionError("Star.main 应该只打印质量最大的那颗星：\n"
                    + best.toString()
                    + "\n实际输出：\n"
                    + preview(output)
                    + "\n用 Collections.max，并注释掉打印前五颗星的代码。");
        }
    }

    @Test
    @Order(7)
    @Graded(points = 4)
    @DisplayName("Star.main 调用 Collections.max (4)")
    public void mainUsesCollectionsMax() {
        String live = liveSource(readSource("Star.java"));
        if (!usesCollectionsMax(live, mainBody(live))) {
            throw new AssertionError("在 Star.main 里用 Collections.max 选出质量最大的星。");
        }
    }

    @Test
    @Order(8)
    @Graded(points = 6)
    @DisplayName("xComparator 按小写 x 的个数比较 (6)")
    public void xComparatorOrder() {
        Comparator<String> cmp = requireComparator("getXComparator", WordComparators::getXComparator);
        assertSign("\"abc\" 和 \"def\" 都没有 x", compareText("getXComparator", cmp, "abc", "def"), 0);
        assertSign("\"xx\" 比 \"x\" 多", compareText("getXComparator", cmp, "xx", "x"), 1);
        assertSign("\"x\" 比 \"xx\" 少", compareText("getXComparator", cmp, "x", "xx"), -1);
        assertSign("\"xxx\" 和自己", compareText("getXComparator", cmp, "xxx", "xxx"), 0);
        assertSign("\"xelha\" 比 \"xoxocotla\" 少一个 x",
                compareText("getXComparator", cmp, "xelha", "xoxocotla"), -1);
    }

    @Test
    @Order(9)
    @Graded(points = 6)
    @DisplayName("xComparator 只数小写 x (6)")
    public void xComparatorCase() {
        Comparator<String> cmp = requireComparator("getXComparator", WordComparators::getXComparator);
        assertSign("\"Xx\" 比 \"xx\" 少", compareText("getXComparator", cmp, "Xx", "xx"), -1);
        assertSign("大写 X 不算，\"X\" 和空字符串都是 0 个", compareText("getXComparator", cmp, "X", ""), 0);
        assertSign("空字符串比 \"x\" 少", compareText("getXComparator", cmp, "", "x"), -1);
        assertSign("空格不是 x，\"a x\" 和 \"x\" 都是 1 个", compareText("getXComparator", cmp, "a x", "x"), 0);
        assertSign("\"a x\" 比 \"xx\" 少", compareText("getXComparator", cmp, "a x", "xx"), -1);
    }

    @Test
    @Order(10)
    @Graded(points = 6)
    @DisplayName("charComparator 统计给定字符的个数 (6)")
    public void charComparatorCounts() {
        Comparator<String> cmp = requireComparator(
                "getCharComparator('a')", () -> WordComparators.getCharComparator('a'));
        assertSign("\"caramel\" 的 a 比 \"almond\" 多", compareText("getCharComparator", cmp, "caramel", "almond"), 1);
        assertSign("\"aba\" 和 \"baa\" 都有 2 个 a", compareText("getCharComparator", cmp, "aba", "baa"), 0);
        assertSign("\"xelha\" 和 \"xoxocotla\" 都有 1 个 a",
                compareText("getCharComparator", cmp, "xelha", "xoxocotla"), 0);
        assertSign("\"aaa\" 比 \"a\" 多", compareText("getCharComparator", cmp, "aaa", "a"), 1);
    }

    @Test
    @Order(11)
    @Graded(points = 6)
    @DisplayName("charComparator 按给定的字符比较，并区分大小写 (6)")
    public void charComparatorRespectsCharacter() {
        Comparator<String> y = requireComparator(
                "getCharComparator('y')", () -> WordComparators.getCharComparator('y'));
        assertSign("\"zzz\" 没有 y", compareText("getCharComparator", y, "zzz", "y"), -1);
        Comparator<String> z = requireComparator(
                "getCharComparator('z')", () -> WordComparators.getCharComparator('z'));
        assertSign("\"alpha\" 和 \"beta\" 都没有 z", compareText("getCharComparator", z, "alpha", "beta"), 0);
        Comparator<String> upper = requireComparator(
                "getCharComparator('A')", () -> WordComparators.getCharComparator('A'));
        assertSign("\"Aa\" 比 \"aa\" 多一个 A", compareText("getCharComparator", upper, "Aa", "aa"), 1);
        Comparator<String> lower = requireComparator(
                "getCharComparator('a')", () -> WordComparators.getCharComparator('a'));
        assertSign("\"Aa\" 比 \"aa\" 少一个 a", compareText("getCharComparator", lower, "Aa", "aa"), -1);
    }

    @Test
    @Order(12)
    @Graded(points = 6)
    @DisplayName("charListComparator 统计列表中字符出现的次数 (6)")
    public void charListVowels() {
        Comparator<String> vowels = vowels();
        assertSign("\"education\" 的元音比 \"sky\" 多", compareText("getCharListComparator", vowels, "education", "sky"), 1);
        assertSign("\"paper\" 和 \"beta\" 都有 2 个元音", compareText("getCharListComparator", vowels, "paper", "beta"), 0);
        assertSign("\"myth\" 比 \"a\" 少", compareText("getCharListComparator", vowels, "myth", "a"), -1);
        assertSign("大写元音不算", compareText("getCharListComparator", vowels, "AEIOU", "xyz"), 0);
        assertSign("重复的元音要逐个计算", compareText("getCharListComparator", vowels, "bookkeeper", "book"), 1);
        Comparator<String> reversed = requireComparator(
                "getCharListComparator",
                () -> WordComparators.getCharListComparator(List.of('u', 'o', 'i', 'e', 'a')));
        assertSign("列表里的顺序不影响结果", compareText("getCharListComparator", reversed, "education", "sky"), 1);
    }

    @Test
    @Order(13)
    @Graded(points = 5)
    @DisplayName("空列表认为所有字符串相等；列表里没有的字符不计数 (5)")
    public void charListEmptyAndAbsent() {
        Comparator<String> empty = requireComparator(
                "getCharListComparator(List.of())",
                () -> WordComparators.getCharListComparator(List.of()));
        assertSign("空列表下 \"aeiou\" 和空字符串相等", compareText("getCharListComparator", empty, "aeiou", ""), 0);
        assertSign("空列表下 \"xyz\" 和 \"bbb\" 相等", compareText("getCharListComparator", empty, "xyz", "bbb"), 0);
        Comparator<String> qz = requireComparator(
                "getCharListComparator",
                () -> WordComparators.getCharListComparator(List.of('q', 'z')));
        assertSign("\"alpha\" 和 \"beta\" 都没有 q 或 z", compareText("getCharListComparator", qz, "alpha", "beta"), 0);
    }

    @Test
    @Order(14)
    @Graded(points = 5)
    @DisplayName("charListComparator 把字符串里重复出现的字符逐个计入 (5)")
    public void charListCountsRepeats() {
        Comparator<String> cmp = requireComparator(
                "getCharListComparator",
                () -> WordComparators.getCharListComparator(List.of('b', 'k')));
        assertSign("\"bookkeeper\" 里的 b 和 k 比 \"book\" 多",
                compareText("getCharListComparator", cmp, "bookkeeper", "book"), 1);
        assertSign("\"kkk\" 比 \"b\" 多", compareText("getCharListComparator", cmp, "kkk", "b"), 1);
        assertSign("\"book\" 和 \"kb\" 都有 1 个 b 和 1 个 k",
                compareText("getCharListComparator", cmp, "book", "kb"), 0);
    }

    @Test
    @Order(15)
    @Graded(points = 6)
    @DisplayName("findMax 返回比较器下最大的字符串 (6)")
    public void findMaxPicksMaximum() {
        String[] words = {"alpha", "beta", "gamma", "delta", "epsilon"};
        assertMax("m 最多的是 gamma", words, (left, right) -> count(left, 'm') - count(right, 'm'), "gamma");
        assertMax("d、l、t 最多的是 delta", words,
                (left, right) -> countAny(left, "dlt") - countAny(right, "dlt"), "delta");
        assertMax("最长的在最前面", new String[]{"zzz", "a", "bb"},
                (left, right) -> left.length() - right.length(), "zzz");
        assertMax("最长的在最后", new String[]{"a", "bb", "zzzz"},
                (left, right) -> left.length() - right.length(), "zzzz");
        assertMax("只有一个字符串", new String[]{"only"},
                (left, right) -> left.length() - right.length(), "only");
    }

    @Test
    @Order(16)
    @Graded(points = 6)
    @DisplayName("findMax 在并列时返回先出现的字符串 (6)")
    public void findMaxKeepsFirstTie() {
        assertMax("长度并列时返回第一个", new String[]{"ab", "cd", "ef"},
                (left, right) -> left.length() - right.length(), "ab");
        assertMax("x 的个数并列时返回第一个", new String[]{"xx", "x", "yyxx", "x"},
                (left, right) -> count(left, 'x') - count(right, 'x'), "xx");
        assertMax("比较器认为全部相等时返回第一个", new String[]{"one", "two", "three"},
                (left, right) -> 0, "one");
    }

    @Test
    @Order(17)
    @Graded(points = 6)
    @DisplayName("findMax 用循环，不用 Collections.max 或排序 (6)")
    public void findMaxUsesLoop() {
        String banned = bannedFindMaxCall();
        if (banned != null) {
            throw new AssertionError("findMax 要用循环自己找最大值。不要调用 " + banned
                    + "，也不要使用 Collections.max、Arrays.sort 或 Stream.max。");
        }
        if (!findMaxHasLoop()) {
            throw new AssertionError("findMax 要用循环遍历数组。并列时返回先出现的那个。");
        }
    }

    @Test
    @Order(18)
    @Graded(points = 5)
    @DisplayName("WordFinder.main 只打印小写元音最多的单词 (5)")
    public void mobyPrintsVowelWord() {
        requireLabDirectory();
        String expected = mostVowels();
        String output = captureMain("WordFinder.main", () -> WordFinder.main(new String[0]));
        List<String> lines = outputLines(output);
        if (lines.size() != 1 || !lines.get(0).equals(expected)) {
            throw new AssertionError("WordFinder.main 应该只打印小写元音 a e i o u 最多的单词。"
                    + "并列时打印文件里先出现的那个。\n应该是：" + expected
                    + "\n实际输出：\n" + preview(output));
        }
    }

    @Test
    @Order(19)
    @Graded(points = 3)
    @DisplayName("WordFinder.main 调用 findMax (3)")
    public void mobyUsesFindMax() {
        String live = liveSource(readSource("WordFinder.java"));
        if (!FIND_MAX_CALL.matcher(mainBody(live)).find()) {
            throw new AssertionError("在 WordFinder.main 里调用 findMax，打印小写元音最多的单词。");
        }
    }

    private static Star star(String name, double mass) {
        return new Star(name, 0.0, mass, 0.0);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int compareStars(Star left, Star right) {
        if (!(left instanceof Comparable)) {
            throw new AssertionError("Star 要实现 Comparable<Star>。compareTo 按 massMsun 比较。");
        }
        try {
            return ((Comparable) left).compareTo(right);
        } catch (ClassCastException e) {
            throw new AssertionError("compareTo 要能比较另一个 Star。");
        }
    }

    private static void sortStars(List<Star> stars) {
        try {
            Method sort = Collections.class.getMethod("sort", List.class);
            sort.invoke(null, stars);
        } catch (java.lang.reflect.InvocationTargetException wrapped) {
            Throwable cause = wrapped.getCause() == null ? wrapped : wrapped.getCause();
            if (cause instanceof ClassCastException cast) {
                throw cast;
            }
            if (cause instanceof IllegalArgumentException badOrder) {
                throw badOrder;
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new AssertionError("排序时抛了 " + describe(cause));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("无法调用 Collections.sort。");
        }
    }

    private static Star maxStar(List<Star> stars) {
        try {
            Method max = Collections.class.getMethod("max", Collection.class);
            return (Star) max.invoke(null, stars);
        } catch (java.lang.reflect.InvocationTargetException wrapped) {
            Throwable cause = wrapped.getCause() == null ? wrapped : wrapped.getCause();
            if (cause instanceof ClassCastException cast) {
                throw cast;
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new AssertionError("Collections.max 抛了 " + describe(cause));
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("无法调用 Collections.max。");
        }
    }

    private static void assertSign(String label, int actual, int expected) {
        if (expected == 0 && actual != 0) {
            throw new AssertionError(label + "：应该返回 0，实际是 " + actual + "。");
        }
        if (expected > 0 && actual <= 0) {
            throw new AssertionError(label + "：应该返回正数，实际是 " + actual + "。");
        }
        if (expected < 0 && actual >= 0) {
            throw new AssertionError(label + "：应该返回负数，实际是 " + actual + "。");
        }
    }

    private static Comparator<String> requireComparator(String name, Supplier<Comparator<String>> factory) {
        Comparator<String> cmp;
        try {
            cmp = factory.get();
        } catch (RuntimeException e) {
            throw new AssertionError(name + " 抛了 " + describe(e));
        }
        if (cmp == null) {
            throw new AssertionError(name + " 返回了 null，要返回一个 Comparator。");
        }
        return cmp;
    }

    private static Comparator<String> vowels() {
        return requireComparator(
                "getCharListComparator",
                () -> WordComparators.getCharListComparator(List.of('a', 'e', 'i', 'o', 'u')));
    }

    private static int compareText(String name, Comparator<String> cmp, String left, String right) {
        try {
            return cmp.compare(left, right);
        } catch (RuntimeException e) {
            throw new AssertionError(name + " 比较 \"" + left + "\" 和 \"" + right + "\" 时抛了 " + describe(e));
        }
    }

    private static void assertMax(String label, String[] words, Comparator<String> cmp, String expected) {
        String actual;
        try {
            actual = WordFinder.findMax(words, cmp);
        } catch (RuntimeException e) {
            throw new AssertionError(label + "：findMax 抛了 " + describe(e));
        }
        if (actual == null) {
            throw new AssertionError(label + "：findMax 返回了 null，应该返回 \"" + expected + "\"。");
        }
        if (!actual.equals(expected)) {
            throw new AssertionError(label + "：应该返回 \"" + expected + "\"，实际是 \"" + actual + "\"。"
                    + "并列时返回数组里先出现的那个。");
        }
    }

    private static int count(String word, char c) {
        int found = 0;
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) == c) {
                found++;
            }
        }
        return found;
    }

    private static int countAny(String word, String chars) {
        int found = 0;
        for (int i = 0; i < word.length(); i++) {
            if (chars.indexOf(word.charAt(i)) >= 0) {
                found++;
            }
        }
        return found;
    }

    private static int vowelsIn(String word) {
        return countAny(word, "aeiou");
    }

    private static double massOf(Star item) {
        try {
            Field field = Star.class.getDeclaredField("massMsun");
            field.setAccessible(true);
            return field.getDouble(item);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("没有读到 Star 的 massMsun。compareTo 用这个字段，不要改掉它。");
        }
    }

    private static Star heaviestInFile() {
        List<Star> stars = ParseUtils.readCsv(new In("data/stars20.txt"));
        if (stars.isEmpty()) {
            throw new AssertionError("data/stars20.txt 没有读到星。");
        }
        Star best = stars.get(0);
        double bestMass = massOf(best);
        for (int i = 1; i < stars.size(); i++) {
            double mass = massOf(stars.get(i));
            if (mass > bestMass) {
                best = stars.get(i);
                bestMass = mass;
            }
        }
        return best;
    }

    private static String mostVowels() {
        String[] words = new In("data/mobydick.txt").readAllStrings();
        if (words.length == 0) {
            throw new AssertionError("data/mobydick.txt 没有读到单词。");
        }
        String best = words[0];
        int bestCount = vowelsIn(best);
        for (int i = 1; i < words.length; i++) {
            int count = vowelsIn(words[i]);
            if (count > bestCount) {
                best = words[i];
                bestCount = count;
            }
        }
        return best;
    }

    private static void requireLabDirectory() {
        if (!Files.isRegularFile(Path.of("data/stars20.txt"))
                || !Files.isRegularFile(Path.of("data/mobydick.txt"))) {
            throw new AssertionError("请在 lab05 目录下运行。当前目录是 "
                    + Path.of("").toAbsolutePath()
                    + "。main 要读 data/stars20.txt 和 data/mobydick.txt。");
        }
    }

    private static String captureMain(String name, Runnable main) {
        try {
            return capture(main);
        } catch (RuntimeException e) {
            throw new AssertionError(name + " 抛了 " + describe(e));
        }
    }

    private static String capture(Runnable action) {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream captured = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        System.setOut(captured);
        try {
            action.run();
            captured.flush();
            return buffer.toString(StandardCharsets.UTF_8);
        } finally {
            System.setOut(original);
        }
    }

    private static List<String> outputLines(String output) {
        String text = output.replace("\r\n", "\n").replace('\r', '\n');
        if (text.endsWith("\n")) {
            text = text.substring(0, text.length() - 1);
        }
        if (text.isEmpty()) {
            return List.of();
        }
        return List.of(text.split("\n", -1));
    }

    private static String preview(String output) {
        List<String> lines = outputLines(output);
        if (lines.isEmpty()) {
            return "(没有输出)";
        }
        StringBuilder text = new StringBuilder();
        int shown = Math.min(lines.size(), 8);
        for (int i = 0; i < shown; i++) {
            String line = lines.get(i);
            if (line.length() > 200) {
                line = line.substring(0, 200) + "...";
            }
            text.append(line).append('\n');
        }
        if (lines.size() > shown) {
            text.append("... 共 ").append(lines.size()).append(" 行");
        }
        return text.toString().stripTrailing();
    }

    private static Path labRoot() {
        Path cwd = Path.of("").toAbsolutePath();
        for (Path dir = cwd; dir != null; dir = dir.getParent()) {
            if (isLab(dir)) {
                return dir;
            }
            if (isLab(dir.resolve("lab05"))) {
                return dir.resolve("lab05");
            }
        }
        throw new AssertionError("找不到 lab05。请在 lab05 目录下运行 Lab5GradeTest。");
    }

    private static boolean isLab(Path dir) {
        return Files.isRegularFile(dir.resolve("src/Star.java"))
                && Files.isRegularFile(dir.resolve("src/WordFinder.java"))
                && Files.isRegularFile(dir.resolve("data/stars20.txt"));
    }

    private static String readSource(String fileName) {
        Path path = labRoot().resolve("src").resolve(fileName);
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new AssertionError("读不到 " + path + "。");
        }
    }

    private static boolean usesCollectionsMax(String liveFile, String main) {
        if (COLLECTIONS_MAX.matcher(main).find()) {
            return true;
        }
        return STATIC_MAX_IMPORT.matcher(liveFile).find() && MAX_CALL.matcher(main).find();
    }

    private static String mainBody(String live) {
        int signature = indexOfMain(live);
        int open = live.indexOf('{', signature);
        if (open < 0) {
            throw new AssertionError("main 方法没有方法体。");
        }
        return live.substring(open + 1, matchBrace(live, open));
    }

    private static int indexOfMain(String live) {
        int from = 0;
        while (from < live.length()) {
            int found = live.indexOf("main", from);
            if (found < 0) {
                throw new AssertionError("找不到 main 方法。");
            }
            if (isMainSignature(live, found)) {
                return found;
            }
            from = found + 4;
        }
        throw new AssertionError("找不到 main 方法。");
    }

    private static boolean isMainSignature(String live, int mainAt) {
        int cursor = mainAt + 4;
        while (cursor < live.length() && Character.isWhitespace(live.charAt(cursor))) {
            cursor++;
        }
        if (cursor >= live.length() || live.charAt(cursor) != '(') {
            return false;
        }
        int before = mainAt - 1;
        while (before >= 0 && Character.isWhitespace(live.charAt(before))) {
            before--;
        }
        int voidAt = before - 3;
        if (voidAt < 0 || !live.regionMatches(voidAt, "void", 0, 4)) {
            return false;
        }
        return voidAt == 0 || !Character.isJavaIdentifierPart(live.charAt(voidAt - 1));
    }

    private static int matchBrace(String live, int open) {
        int depth = 0;
        for (int i = open; i < live.length(); i++) {
            char c = live.charAt(i);
            if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        throw new AssertionError("main 的大括号没有配平。");
    }

    private static String liveSource(String source) {
        StringBuilder out = new StringBuilder();
        int i = 0;
        int n = source.length();
        while (i < n) {
            char c = source.charAt(i);
            if (c == '/' && i + 1 < n && source.charAt(i + 1) == '/') {
                while (i < n && source.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < n && !(source.charAt(i) == '*' && source.charAt(i + 1) == '/')) {
                    if (source.charAt(i) == '\n') {
                        out.append('\n');
                    }
                    i++;
                }
                i = Math.min(n, i + 2);
                continue;
            }
            if (c == '"') {
                i = skipString(source, i);
                out.append("\"\"");
                continue;
            }
            if (c == '\'') {
                i = skipChar(source, i);
                out.append("' '");
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static int skipString(String source, int i) {
        i++;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '\\') {
                i = Math.min(source.length(), i + 2);
                continue;
            }
            i++;
            if (c == '"') {
                break;
            }
        }
        return i;
    }

    private static int skipChar(String source, int i) {
        i++;
        if (i < source.length() && source.charAt(i) == '\\') {
            i = Math.min(source.length(), i + 2);
        } else if (i < source.length()) {
            i++;
        }
        if (i < source.length() && source.charAt(i) == '\'') {
            i++;
        }
        return i;
    }

    private static ClassNode readWordFinder() {
        try (InputStream in = WordFinder.class.getResourceAsStream("WordFinder.class")) {
            if (in == null) {
                throw new AssertionError("找不到 WordFinder.class。");
            }
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, 0);
            return node;
        } catch (IOException e) {
            throw new AssertionError("读不到 WordFinder 的字节码。");
        }
    }

    private static List<MethodNode> findMaxMethods(ClassNode node) {
        Set<MethodNode> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        ArrayDeque<MethodNode> queue = new ArrayDeque<>();
        for (MethodNode method : node.methods) {
            if (method.name.equals("findMax") || method.name.contains("lambda$findMax")) {
                queue.add(method);
            }
        }
        List<MethodNode> reached = new ArrayList<>();
        while (!queue.isEmpty()) {
            MethodNode method = queue.removeFirst();
            if (!seen.add(method) || method.instructions == null) {
                continue;
            }
            reached.add(method);
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && call.owner.equals("WordFinder")) {
                    MethodNode next = findMethod(node, call.name, call.desc);
                    if (next != null) {
                        queue.add(next);
                    }
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (Object arg : indy.bsmArgs) {
                        if (arg instanceof Handle handle && handle.getOwner().equals("WordFinder")) {
                            MethodNode next = findMethod(node, handle.getName(), handle.getDesc());
                            if (next != null) {
                                queue.add(next);
                            }
                        }
                    }
                }
            }
        }
        return reached;
    }

    private static MethodNode findMethod(ClassNode node, String name, String desc) {
        for (MethodNode method : node.methods) {
            if (method.name.equals(name) && method.desc.equals(desc)) {
                return method;
            }
        }
        return null;
    }

    private static boolean findMaxHasLoop() {
        for (MethodNode method : findMaxMethods(readWordFinder())) {
            if (hasBackEdge(method)) {
                return true;
            }
        }
        return false;
    }

    private static String bannedFindMaxCall() {
        for (MethodNode method : findMaxMethods(readWordFinder())) {
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && banned(call.owner, call.name)) {
                    return pretty(call.owner, call.name);
                }
                if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (Object arg : indy.bsmArgs) {
                        if (arg instanceof Handle handle && banned(handle.getOwner(), handle.getName())) {
                            return pretty(handle.getOwner(), handle.getName());
                        }
                    }
                }
            }
        }
        return null;
    }

    private static String pretty(String owner, String name) {
        return owner.replace('/', '.') + "." + name;
    }

    private static boolean banned(String owner, String name) {
        if (owner == null || name == null) {
            return false;
        }
        if (owner.startsWith("java/util/stream/")) {
            return true;
        }
        if (owner.equals("java/util/Collections")
                && (name.equals("max") || name.equals("min") || name.equals("sort"))) {
            return true;
        }
        if (owner.equals("java/util/Arrays")
                && (name.equals("sort") || name.equals("parallelSort") || name.equals("stream"))) {
            return true;
        }
        return name.equals("sort") && (owner.equals("java/util/List")
                || owner.equals("java/util/ArrayList")
                || owner.equals("java/util/Vector"));
    }

    private static boolean hasBackEdge(MethodNode method) {
        Map<LabelNode, Integer> index = new IdentityHashMap<>();
        int position = 0;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof LabelNode label) {
                index.put(label, position);
            }
            position++;
        }
        position = 0;
        for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn instanceof JumpInsnNode jump) {
                if (backward(index, jump.label, position)) {
                    return true;
                }
            } else if (insn instanceof TableSwitchInsnNode table) {
                if (backward(index, table.dflt, position) || backwardAny(index, table.labels, position)) {
                    return true;
                }
            } else if (insn instanceof LookupSwitchInsnNode lookup) {
                if (backward(index, lookup.dflt, position) || backwardAny(index, lookup.labels, position)) {
                    return true;
                }
            }
            position++;
        }
        return false;
    }

    private static boolean backwardAny(Map<LabelNode, Integer> index, List<LabelNode> labels, int from) {
        for (LabelNode label : labels) {
            if (backward(index, label, from)) {
                return true;
            }
        }
        return false;
    }

    private static boolean backward(Map<LabelNode, Integer> index, LabelNode label, int from) {
        Integer target = index.get(label);
        return target != null && target <= from;
    }

    private static String describe(Throwable error) {
        String type = error.getClass().getSimpleName();
        if (error.getMessage() == null || error.getMessage().isBlank()) {
            return type;
        }
        return type + ": " + error.getMessage();
    }
}
