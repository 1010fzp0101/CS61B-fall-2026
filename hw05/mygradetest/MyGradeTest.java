import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.CodeSource;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/**
 * HW5 本地评分，必做满分 100。
 *
 * <p>对照规格和 {@code TestBSTMap} 检查 {@code BSTMap} 的
 * {@code put}、{@code get}、{@code containsKey}、{@code size}、{@code clear}。
 * {@code iterator}、{@code keySet}、{@code remove} 是选做，单独计分，不算进 100。
 *
 * <p>规格：https://fa26.datastructur.es/homeworks/hw05/
 *
 * <p>在 IntelliJ 里打开 {@code hw05}，运行 {@code MyGradeTest}。
 * 工作目录要是 {@code hw05} 这个模块目录。
 */
public class MyGradeTest {

    public static void main(String[] args) {
        System.out.println("规格: https://fa26.datastructur.es/homeworks/hw05/");
        System.out.println("Gradescope 上的分数来自 TestBSTMap。这里额外覆盖空 map、覆盖写入、null 值、瘦树和随机对照。");
        System.out.println();
        int required = GradeMain.run(MyGradeTest.class, "HW5 — BSTMap 必做", false, 100);
        System.out.println();
        System.out.println("选做：iterator、keySet、remove。不算进上面的 100。");
        System.out.println("没做的话，按规格抛 UnsupportedOperationException 即可。");
        System.out.println();
        GradeMain.run(MyGradeTest.class, "HW5 — BSTMap 选做", true, 40);
        System.out.println();
        checkSpeedTestResults();
        if (required != 100) {
            System.exit(1);
        }
    }

    private static void checkSpeedTestResults() {
        Path[] candidates = {
                Path.of("src/speedTestResults.txt"),
                Path.of("speedTestResults.txt"),
                Path.of("hw05/src/speedTestResults.txt")
        };
        Path found = null;
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                found = candidate;
                break;
            }
        }
        System.out.println("提交文件检查：speedTestResults.txt");
        if (found == null) {
            System.out.println("  还没找到 src/speedTestResults.txt。Task 2 要跑 InsertRandomSpeedTest，并写下你做了什么、观察到什么。");
            return;
        }
        try {
            String text = Files.readString(found, StandardCharsets.UTF_8).strip();
            if (text.isEmpty()) {
                System.out.println("  " + found + " 还是空的。至少写上你怎么跑的，以及 BSTMap、ULLMap、TreeMap、HashMap 的对比。");
            } else {
                System.out.println("  已找到 " + found + "，里面有内容。格式不限。");
            }
        } catch (Exception e) {
            System.out.println("  读不了 " + found + "：" + e.getMessage());
        }
    }

    @Test
    @Order(1)
    @Graded(points = 4)
    @DisplayName("类声明：BSTMap<K extends Comparable<K>, V> implements Map61B (4)")
    public void classShape() {
        TypeVariable<Class<BSTMap>>[] params = BSTMap.class.getTypeParameters();
        if (params.length != 2) {
            fail("BSTMap 要有两个类型参数 K 和 V。现在是 " + params.length + " 个。");
        }
        Type[] bounds = params[0].getBounds();
        boolean comparableK = false;
        for (Type bound : bounds) {
            if (bound instanceof ParameterizedType parameterized
                    && parameterized.getRawType() == Comparable.class
                    && parameterized.getActualTypeArguments().length == 1
                    && parameterized.getActualTypeArguments()[0].equals(params[0])) {
                comparableK = true;
            }
        }
        if (!comparableK) {
            fail("K 要写成 K extends Comparable<K>。现在的上界是 " + bounds[0].getTypeName() + "。");
        }
        boolean implementsMap = false;
        for (Type iface : BSTMap.class.getGenericInterfaces()) {
            if (iface.getTypeName().startsWith("Map61B")) {
                implementsMap = true;
            }
        }
        if (!implementsMap) {
            fail("BSTMap 要实现 Map61B<K, V>。");
        }
    }

    @Test
    @Order(2)
    @Graded(points = 3)
    @DisplayName("官方 sanityGenericsTest：String / Integer / Boolean 都能当键 (3)")
    public void sanityGenerics() {
        try {
            new BSTMap<String, String>();
            new BSTMap<String, Integer>();
            new BSTMap<Integer, String>();
            new BSTMap<Boolean, Integer>();
        } catch (RuntimeException e) {
            fail("这些类型都实现了 Comparable，应该能构造 BSTMap。抛了 " + describe(e) + "。");
        }
    }

    @Test
    @Order(3)
    @Graded(points = 5)
    @DisplayName("空 map：size 是 0，get 是 null，containsKey 是 false (5)")
    public void emptyMap() {
        BSTMap<String, Integer> map = new BSTMap<>();
        expectSize(map, 0, "刚创建的 map");
        expectGet(map, "missing", null, "空 map 上 get");
        expectContains(map, "missing", false, "空 map 上 containsKey");
        expectGet(map, "starChild", null, "官方 sanityGetTest 一开始 get(\"starChild\")");
    }

    @Test
    @Order(4)
    @Graded(points = 5)
    @DisplayName("官方 sanityPutTest：put 之后 containsKey 和 get 都能看到 (5)")
    public void sanityPut() {
        BSTMap<String, Integer> map = new BSTMap<>();
        put(map, "hi", 1);
        expectContains(map, "hi", true, "put(\"hi\", 1) 之后");
        expectGet(map, "hi", 1, "put(\"hi\", 1) 之后");
        expectSize(map, 1, "put 一个新键之后");
    }

    @Test
    @Order(5)
    @Graded(points = 6)
    @DisplayName("官方 sanityGetTest：找不到返回 null，找得到返回对应的值 (6)")
    public void sanityGet() {
        BSTMap<String, Integer> map = new BSTMap<>();
        expectGet(map, "starChild", null, "还没 put");
        expectSize(map, 0, "还没 put");
        put(map, "starChild", 5);
        expectGet(map, "starChild", 5, "put starChild 之后");
        expectSize(map, 1, "put starChild 之后");
        put(map, "KISS", 5);
        expectGet(map, "KISS", 5, "两个键的值可以相同");
        expectGet(map, "starChild", 5, "再 put 另一个键，原来的映射还在");
        expectSize(map, 2, "两个不同的键");
        expectGet(map, "nobody", null, "没有的键");
    }

    @Test
    @Order(6)
    @Graded(points = 5)
    @DisplayName("官方 sanityContainsKeyTest (5)")
    public void sanityContainsKey() {
        BSTMap<String, Integer> map = new BSTMap<>();
        expectContains(map, "waterYouDoingHere", false, "还没 put");
        put(map, "waterYouDoingHere", 0);
        expectContains(map, "waterYouDoingHere", true, "put 之后");
        expectContains(map, "somewhereElse", false, "另一个没放过的键");
    }

    @Test
    @Order(7)
    @Graded(points = 8)
    @DisplayName("官方 containsKeyNullTest：值是 null 时，containsKey 仍是 true (8)")
    public void containsKeyNullValue() {
        BSTMap<String, Integer> map = new BSTMap<>();
        put(map, "hi", null);
        expectGet(map, "hi", null, "值本身就是 null，get 也返回 null");
        expectContains(map, "hi", true, "containsKey 只看键在不在，不看值是不是 null");
        expectSize(map, 1, "put 了一个值为 null 的键");
        expectContains(map, "other", false, "没放过的键");

        BSTMap<String, String> tree = new BSTMap<>();
        put(tree, "d", "parmesan");
        put(tree, "a", null);
        put(tree, "c", "swiss");
        expectContains(tree, "a", true, "树中间某个键的值是 null");
        expectGet(tree, "a", null, "这个键的值是 null");
        expectGet(tree, "d", "parmesan", "旁边的键不受影响");
        expectSize(tree, 3, "三个键，其中一个值是 null");
    }

    @Test
    @Order(8)
    @Graded(points = 8)
    @DisplayName("官方 sanitySizeTest：重复 put 同一个键，size 不变 (8)")
    public void sanitySize() {
        BSTMap<String, Integer> map = new BSTMap<>();
        expectSize(map, 0, "空 map");
        put(map, "hi", 1);
        expectSize(map, 1, "put hi");
        put(map, "hi", 2);
        expectSize(map, 1, "再次 put hi，只是改值");
        expectGet(map, "hi", 2, "后一次 put 覆盖前一次的值");
        for (int i = 0; i < 455; i++) {
            put(map, "hi" + i, 1);
        }
        expectSize(map, 456, "hi 加上 hi0 到 hi454");
        for (int i = 0; i < 455; i++) {
            put(map, "hi" + i, 99);
        }
        expectSize(map, 456, "把 hi0 到 hi454 全部再 put 一遍");
    }

    @Test
    @Order(9)
    @Graded(points = 8)
    @DisplayName("官方 treeTest：五个键，再覆盖其中一个 (8)")
    public void treeTest() {
        BSTMap<String, String> map = new BSTMap<>();
        put(map, "d", "parmesan");
        put(map, "a", "mozzarella");
        put(map, "c", "swiss");
        put(map, "b", "pepper jack");
        put(map, "e", "gouda");

        expectSize(map, 5, "treeTest 放了 5 个键。如果这里是 6，多半是覆盖写入时 size 也加了 1");
        expectGet(map, "d", "parmesan", "treeTest");
        expectGet(map, "a", "mozzarella", "treeTest");
        expectGet(map, "c", "swiss", "treeTest");
        expectGet(map, "b", "pepper jack", "treeTest");
        expectGet(map, "e", "gouda", "treeTest");

        put(map, "b", "provolone");
        expectSize(map, 5, "覆盖 b 之后 size 仍是 5");
        expectGet(map, "b", "provolone", "覆盖后的 b");
        expectGet(map, "a", "mozzarella", "覆盖 b 不应改掉 a");
        expectGet(map, "c", "swiss", "覆盖 b 不应改掉 c");
        expectContains(map, "e", true, "e 还在");
        expectContains(map, "z", false, "没放过 z");
    }

    @Test
    @Order(10)
    @Graded(points = 8)
    @DisplayName("官方 sanityClearTest：455 个键，clear 之后全部消失 (8)")
    public void sanityClear() {
        BSTMap<String, Integer> map = new BSTMap<>();
        for (int i = 0; i < 455; i++) {
            put(map, "hi" + i, 1 + i);
            expectGet(map, "hi" + i, 1 + i, "clear 之前");
            expectContains(map, "hi" + i, true, "clear 之前");
        }
        expectSize(map, 455, "clear 之前");
        clear(map);
        expectSize(map, 0, "clear 之后");
        for (int i = 0; i < 455; i++) {
            expectGet(map, "hi" + i, null, "clear 之后");
            expectContains(map, "hi" + i, false, "clear 之后");
        }
    }

    @Test
    @Order(11)
    @Graded(points = 6)
    @DisplayName("Integer 键，包括 MIN_VALUE 和 MAX_VALUE (6)")
    public void integerKeys() {
        BSTMap<Integer, String> map = new BSTMap<>();
        put(map, 0, "zero");
        put(map, -1, "neg");
        put(map, Integer.MIN_VALUE, "min");
        put(map, Integer.MAX_VALUE, "max");
        put(map, 1, "one");
        expectSize(map, 5, "五个 Integer 键");
        expectGet(map, Integer.MIN_VALUE, "min", "Integer.MIN_VALUE");
        expectGet(map, Integer.MAX_VALUE, "max", "Integer.MAX_VALUE");
        expectGet(map, -1, "neg", "-1");
        expectGet(map, 0, "zero", "0");
        expectGet(map, 1, "one", "1");
        expectGet(map, 2, null, "没有 2");
        expectContains(map, Integer.MIN_VALUE, true, "containsKey MIN_VALUE");
        put(map, Integer.MIN_VALUE, "still-min");
        expectSize(map, 5, "覆盖 MIN_VALUE");
        expectGet(map, Integer.MIN_VALUE, "still-min", "覆盖后的 MIN_VALUE");
    }

    @Test
    @Order(12)
    @Graded(points = 5)
    @DisplayName("树上没有的键：左边、右边、中间都要能判定不存在 (5)")
    public void missingKeys() {
        BSTMap<String, Integer> map = new BSTMap<>();
        put(map, "d", 1);
        put(map, "b", 2);
        put(map, "f", 3);
        put(map, "a", 4);
        put(map, "c", 5);
        put(map, "e", 6);
        put(map, "g", 7);
        expectGet(map, "aa", null, "比 a 大、比 b 小");
        expectGet(map, "h", null, "比 g 大");
        expectGet(map, "A", null, "比 a 小");
        expectContains(map, "bb", false, "没有 bb");
        expectContains(map, "c", true, "c 在");
        expectSize(map, 7, "七个键");
        expectGet(map, "a", 4, "叶子 a");
        expectGet(map, "g", 7, "叶子 g");
        expectGet(map, "d", 1, "根附近的 d");
    }

    @Test
    @Order(13)
    @Graded(points = 6)
    @DisplayName("覆盖写入：改成 null，再改回普通值 (6)")
    public void overwriteIncludingNull() {
        BSTMap<String, Integer> map = new BSTMap<>();
        put(map, "k", 1);
        put(map, "k", 2);
        put(map, "k", 3);
        expectSize(map, 1, "同一个键 put 三次");
        expectGet(map, "k", 3, "最后一次写入的值");
        put(map, "k", null);
        expectSize(map, 1, "覆盖成 null，键还在");
        expectContains(map, "k", true, "值是 null，键仍在");
        expectGet(map, "k", null, "值已被改成 null");
        put(map, "k", 8);
        expectGet(map, "k", 8, "从 null 再改回 8");
        expectSize(map, 1, "还是一个键");
    }

    @Test
    @Order(14)
    @Graded(points = 4)
    @DisplayName("clear 之后可以重新 put (4)")
    public void clearThenReuse() {
        BSTMap<String, Integer> map = new BSTMap<>();
        put(map, "a", 1);
        put(map, "b", 2);
        clear(map);
        expectSize(map, 0, "第一次 clear");
        put(map, "c", 3);
        expectSize(map, 1, "clear 后再 put");
        expectGet(map, "c", 3, "新键");
        expectGet(map, "a", null, "clear 掉的旧键");
        expectContains(map, "b", false, "clear 掉的旧键");
        clear(map);
        clear(map);
        expectSize(map, 0, "连续 clear 两次");
        put(map, "a", 9);
        expectGet(map, "a", 9, "第二次 clear 之后再放回 a");
    }

    @Test
    @Order(15)
    @Graded(points = 6)
    @DisplayName("递增、递减插入形成瘦树，查找仍然正确 (6)")
    public void spindlyInserts() {
        BSTMap<Integer, Integer> ascending = new BSTMap<>();
        for (int i = 0; i < 80; i++) {
            put(ascending, i, i * 10);
        }
        expectSize(ascending, 80, "0 到 79 递增插入");
        for (int i = 0; i < 80; i++) {
            expectGet(ascending, i, i * 10, "递增瘦树");
            expectContains(ascending, i, true, "递增瘦树");
        }
        expectGet(ascending, -1, null, "递增瘦树左边没有的键");
        expectGet(ascending, 80, null, "递增瘦树右边没有的键");

        BSTMap<Integer, Integer> descending = new BSTMap<>();
        for (int i = 79; i >= 0; i--) {
            put(descending, i, i + 1);
        }
        expectSize(descending, 80, "79 到 0 递减插入");
        for (int i = 0; i < 80; i++) {
            expectGet(descending, i, i + 1, "递减瘦树");
        }
        expectContains(descending, 100, false, "递减瘦树没有 100");
    }

    @Test
    @Order(16)
    @Graded(points = 8)
    @DisplayName("随机插入、覆盖，对照 TreeMap (8)")
    public void randomAgainstTreeMap() {
        Random random = new Random(61);
        BSTMap<String, Integer> map = new BSTMap<>();
        TreeMap<String, Integer> oracle = new TreeMap<>();
        for (int i = 0; i < 800; i++) {
            String key = randomKey(random, 1 + random.nextInt(6));
            Integer value = random.nextBoolean() ? null : random.nextInt();
            put(map, key, value);
            oracle.put(key, value);
            if (i % 17 == 0) {
                expectAgrees(map, oracle, "随机第 " + i + " 次 put 之后");
            }
        }
        expectAgrees(map, oracle, "800 次随机 put 之后");
        for (int i = 0; i < 200; i++) {
            String key = randomKey(random, 1 + random.nextInt(6));
            expectGet(map, key, oracle.get(key), "随机查找 " + key);
            expectContains(map, key, oracle.containsKey(key), "随机 containsKey " + key);
        }
        expectGet(map, "this-key-is-long-and-absent", null, "一个肯定没放过的长键");
    }

    @Test
    @Order(17)
    @Graded(points = 3)
    @DisplayName("两个 BSTMap 互不影响 (3)")
    public void independentMaps() {
        BSTMap<String, Integer> left = new BSTMap<>();
        BSTMap<String, Integer> right = new BSTMap<>();
        put(left, "x", 1);
        put(right, "x", 2);
        put(left, "y", 3);
        expectGet(left, "x", 1, "左边的 x");
        expectGet(right, "x", 2, "右边的 x");
        expectContains(right, "y", false, "右边没有 y");
        expectSize(left, 2, "左边");
        expectSize(right, 1, "右边");
        clear(left);
        expectSize(left, 0, "只 clear 左边");
        expectGet(right, "x", 2, "clear 左边之后右边还在");
        expectSize(right, 1, "右边 size");
    }

    @Test
    @Order(18)
    @Graded(points = 2)
    @DisplayName("BSTMap 用 compareTo 比较键 (2)")
    public void usesCompareTo() {
        String bytecode = disassembleBstMap();
        if (!bytecode.contains("compareTo")) {
            fail("在 BSTMap 的字节码里没有看到 compareTo。键实现了 Comparable，查找和插入要靠比较大小决定往左还是往右。");
        }
    }

    @Test
    @Order(19)
    @Graded(points = 8, optional = true)
    @DisplayName("选做 iterator：按键从小到大 (8)")
    public void optionalIterator() {
        BSTMap<String, Integer> empty = new BSTMap<>();
        Iterator<String> emptyIter = iteratorOf(empty);
        if (emptyIter.hasNext()) {
            fail("空 map 的 iterator 一开始 hasNext 应该是 false。");
        }
        try {
            emptyIter.next();
            fail("空 iterator 再 next 应该抛 NoSuchElementException。");
        } catch (NoSuchElementException expected) {
            // Spec-compliant.
        } catch (RuntimeException e) {
            fail("空 iterator 的 next 抛了 " + describe(e) + "。");
        }

        BSTMap<String, String> map = new BSTMap<>();
        put(map, "d", "parmesan");
        put(map, "a", "mozzarella");
        put(map, "c", "swiss");
        put(map, "b", "pepper jack");
        put(map, "e", "gouda");
        put(map, "b", "provolone");
        expectKeys(map, List.of("a", "b", "c", "d", "e"), "treeTest 那棵树");

        BSTMap<Integer, String> numbers = new BSTMap<>();
        put(numbers, 3, "c");
        put(numbers, 1, "a");
        put(numbers, 2, "b");
        put(numbers, Integer.MIN_VALUE, "min");
        expectKeys(numbers, List.of(Integer.MIN_VALUE, 1, 2, 3), "Integer 键");
    }

    @Test
    @Order(20)
    @Graded(points = 8, optional = true)
    @DisplayName("选做 keySet：官方 sanityKeySetTest，并且按顺序 (8)")
    public void optionalKeySet() {
        BSTMap<String, Integer> map = new BSTMap<>();
        TreeSet<String> expected = new TreeSet<>();
        for (int i = 0; i < 455; i++) {
            put(map, "hi" + i, 1);
            expected.add("hi" + i);
        }
        expectSize(map, 455, "keySet 之前");
        Set<String> keySet = keySetOf(map);
        if (keySet == null) {
            fail("keySet() 返回了 null。");
        }
        if (keySet.size() != expected.size()) {
            fail("keySet 的大小应该是 455，实际是 " + keySet.size() + "。");
        }
        if (!expected.containsAll(keySet) || !keySet.containsAll(expected)) {
            fail("keySet 里的键和放进去的 455 个键不一致。");
        }
        List<String> ordered = new ArrayList<>(keySet);
        List<String> sorted = new ArrayList<>(expected);
        if (!ordered.equals(sorted)) {
            fail("官方 TestBSTMapExtra 要求 keySet 按顺序给出键。\n前几个期望："
                    + preview(sorted) + "\n前几个实际：" + preview(ordered));
        }
        put(map, "hi0", 2);
        Set<String> again = keySetOf(map);
        if (again.size() != 455) {
            fail("覆盖写入之后 keySet 大小仍应是 455，实际是 " + again.size() + "。");
        }
    }

    @Test
    @Order(21)
    @Graded(points = 4, optional = true)
    @DisplayName("选做 remove：没有的键返回 null (4)")
    public void optionalRemoveMissing() {
        BSTMap<String, String> map = new BSTMap<>();
        expectRemove(map, "c", null, "空 map 上 remove");
        put(map, "c", "a");
        put(map, "b", "a");
        expectRemove(map, "z", null, "没有 z");
        expectSize(map, 2, "remove 缺失键之后 size 不变");
        expectGet(map, "c", "a", "c 还在");
        expectGet(map, "b", "a", "b 还在");
    }

    @Test
    @Order(22)
    @Graded(points = 5, optional = true)
    @DisplayName("选做 remove：官方 testRemoveRoot (5)")
    public void optionalRemoveRoot() {
        BSTMap<String, String> map = new BSTMap<>();
        put(map, "c", "a");
        put(map, "b", "a");
        put(map, "a", "a");
        put(map, "d", "a");
        put(map, "e", "a");
        expectRemove(map, "c", "a", "删掉根 c");
        expectContains(map, "c", false, "c 已经删掉");
        expectRemove(map, "c", null, "再删一次 c");
        expectContains(map, "a", true, "a 还在");
        expectContains(map, "b", true, "b 还在");
        expectContains(map, "d", true, "d 还在");
        expectContains(map, "e", true, "e 还在");
        expectSize(map, 4, "删掉根之后");
        expectGet(map, "a", "a", "删根之后还能 get a");
        expectGet(map, "e", "a", "删根之后还能 get e");
    }

    @Test
    @Order(23)
    @Graded(points = 5, optional = true)
    @DisplayName("选做 remove：官方 testRemoveThreeCases (5)")
    public void optionalRemoveThreeCases() {
        BSTMap<String, String> map = new BSTMap<>();
        put(map, "c", "a");
        put(map, "b", "a");
        put(map, "a", "a");
        put(map, "d", "a");
        put(map, "e", "a");
        if (remove(map, "e") == null) {
            fail("remove(\"e\") 应该返回原来的值，不能是 null。");
        }
        expectContains(map, "a", true, "删叶子 e 之后");
        expectContains(map, "b", true, "删叶子 e 之后");
        expectContains(map, "c", true, "删叶子 e 之后");
        expectContains(map, "d", true, "删叶子 e 之后");
        expectContains(map, "e", false, "e 已删");
        if (remove(map, "c") == null) {
            fail("remove(\"c\") 应该返回原来的值。");
        }
        expectContains(map, "a", true, "删两个孩子的 c 之后");
        expectContains(map, "b", true, "删两个孩子的 c 之后");
        expectContains(map, "d", true, "删两个孩子的 c 之后");
        expectContains(map, "c", false, "c 已删");
        put(map, "f", "a");
        if (remove(map, "d") == null) {
            fail("remove(\"d\") 应该返回原来的值。");
        }
        expectContains(map, "a", true, "删只有一个孩子的 d 之后");
        expectContains(map, "b", true, "删只有一个孩子的 d 之后");
        expectContains(map, "f", true, "删只有一个孩子的 d 之后");
        expectContains(map, "d", false, "d 已删");
        expectSize(map, 3, "最后剩下 a b f");
    }

    @Test
    @Order(24)
    @Graded(points = 5, optional = true)
    @DisplayName("选做 remove：官方 testRemoveRootEdge (5)")
    public void optionalRemoveRootEdge() {
        BSTMap<Character, Integer> rightChild = new BSTMap<>();
        put(rightChild, 'A', 1);
        put(rightChild, 'B', 2);
        expectRemove(rightChild, 'A', 1, "根只有右孩子");
        for (int i = 0; i < 10; i++) {
            put(rightChild, (char) ('C' + i), 3 + i);
        }
        put(rightChild, 'A', 100);
        expectRemove(rightChild, 'D', 4, "删 D");
        expectRemove(rightChild, 'G', 7, "删 G");
        expectRemove(rightChild, 'A', 100, "再删根 A");
        expectSize(rightChild, 9, "testRemoveRootEdge 右子树");

        BSTMap<Character, Integer> leftChild = new BSTMap<>();
        put(leftChild, 'B', 1);
        put(leftChild, 'A', 2);
        expectRemove(leftChild, 'B', 1, "根只有左孩子");
        expectSize(leftChild, 1, "只剩 A");
        expectGet(leftChild, 'B', null, "B 已删");
        expectGet(leftChild, 'A', 2, "A 还在");

        BSTMap<Character, Integer> noChild = new BSTMap<>();
        put(noChild, 'Z', 15);
        expectRemove(noChild, 'Z', 15, "只有一个节点");
        expectSize(noChild, 0, "删光之后");
        expectGet(noChild, 'Z', null, "Z 已删");
    }

    @Test
    @Order(25)
    @Graded(points = 5, optional = true)
    @DisplayName("选做 remove 之后还能查找、再插入，iterator 仍有序 (5)")
    public void optionalRemoveThenReuse() {
        BSTMap<Integer, String> map = new BSTMap<>();
        for (int key : new int[] {8, 3, 10, 1, 6, 14, 4, 7, 13}) {
            put(map, key, "v" + key);
        }
        expectRemove(map, 3, "v3", "删有两个孩子的 3");
        expectRemove(map, 14, "v14", "删叶子 14");
        expectRemove(map, 10, "v10", "删有一个孩子的 10");
        expectSize(map, 6, "删了三个键");
        expectGet(map, 3, null, "3 已删");
        expectGet(map, 4, "v4", "4 还在");
        expectGet(map, 7, "v7", "7 还在");
        expectGet(map, 13, "v13", "13 还在");
        expectGet(map, 8, "v8", "8 还在");
        put(map, 3, "again");
        expectSize(map, 7, "删掉后再把 3 放回去");
        expectGet(map, 3, "again", "重新插入的 3");
        expectKeys(map, List.of(1, 3, 4, 6, 7, 8, 13), "remove 之后的 iterator");
        expectRemove(map, 8, "v8", "再删根");
        expectKeys(map, List.of(1, 3, 4, 6, 7, 13), "删根之后的 iterator");
        clear(map);
        expectSize(map, 0, "remove 练习之后 clear");
        put(map, 5, "five");
        expectGet(map, 5, "five", "clear 之后重新开始");
    }

    private static void expectAgrees(BSTMap<String, Integer> map, TreeMap<String, Integer> oracle, String when) {
        expectSize(map, oracle.size(), when);
        for (String key : oracle.keySet()) {
            expectGet(map, key, oracle.get(key), when + "，键 " + key);
            expectContains(map, key, true, when + "，键 " + key);
        }
    }

    private static <K extends Comparable<K>, V> void expectKeys(BSTMap<K, V> map, List<K> expected, String when) {
        List<K> actual = new ArrayList<>();
        Iterator<K> iterator = iteratorOf(map);
        int guard = 0;
        while (iterator.hasNext()) {
            actual.add(iterator.next());
            guard++;
            if (guard > expected.size() + 5) {
                fail(when + "：iterator 给出的键比 map 里的还多。实际已经看到 " + actual);
            }
        }
        if (!actual.equals(expected)) {
            fail(when + "：iterator 要按键从小到大。\n期望 " + expected + "\n实际 " + actual);
        }
        List<K> foreach = new ArrayList<>();
        for (K key : map) {
            foreach.add(key);
        }
        if (!foreach.equals(expected)) {
            fail(when + "：for-each 走的也是 iterator，顺序应该一样。\n期望 " + expected + "\n实际 " + foreach);
        }
    }

    private static <K extends Comparable<K>, V> void put(BSTMap<K, V> map, K key, V value) {
        try {
            map.put(key, value);
        } catch (RuntimeException e) {
            fail("put(" + quote(key) + ", " + quote(value) + ") 抛了 " + describe(e) + "。");
        }
    }

    private static <K extends Comparable<K>, V> V get(BSTMap<K, V> map, K key) {
        try {
            return map.get(key);
        } catch (RuntimeException e) {
            fail("get(" + quote(key) + ") 抛了 " + describe(e) + "。没有这个键时应该返回 null。");
            return null;
        }
    }

    private static <K extends Comparable<K>, V> boolean contains(BSTMap<K, V> map, K key) {
        try {
            return map.containsKey(key);
        } catch (RuntimeException e) {
            fail("containsKey(" + quote(key) + ") 抛了 " + describe(e) + "。");
            return false;
        }
    }

    private static <K extends Comparable<K>, V> int size(BSTMap<K, V> map) {
        try {
            return map.size();
        } catch (RuntimeException e) {
            fail("size() 抛了 " + describe(e) + "。");
            return -1;
        }
    }

    private static <K extends Comparable<K>, V> void clear(BSTMap<K, V> map) {
        try {
            map.clear();
        } catch (RuntimeException e) {
            fail("clear() 抛了 " + describe(e) + "。");
        }
    }

    private static <K extends Comparable<K>, V> V remove(BSTMap<K, V> map, K key) {
        try {
            return map.remove(key);
        } catch (UnsupportedOperationException e) {
            fail("remove(" + quote(key) + ") 抛了 UnsupportedOperationException。选做没做可以这样，这一项不算进必做 100。");
            return null;
        } catch (RuntimeException e) {
            fail("remove(" + quote(key) + ") 抛了 " + describe(e) + "。");
            return null;
        }
    }

    private static <K extends Comparable<K>, V> Iterator<K> iteratorOf(BSTMap<K, V> map) {
        Iterator<K> iterator;
        try {
            iterator = map.iterator();
        } catch (UnsupportedOperationException e) {
            fail("iterator() 抛了 UnsupportedOperationException。选做没做可以这样，这一项不算进必做 100。");
            return null;
        } catch (RuntimeException e) {
            fail("iterator() 抛了 " + describe(e) + "。");
            return null;
        }
        if (iterator == null) {
            fail("iterator() 返回了 null。选做没做的话，抛 UnsupportedOperationException。");
        }
        return iterator;
    }

    private static <K extends Comparable<K>, V> Set<K> keySetOf(BSTMap<K, V> map) {
        try {
            return map.keySet();
        } catch (UnsupportedOperationException e) {
            fail("keySet() 抛了 UnsupportedOperationException。选做没做可以这样，这一项不算进必做 100。");
            return null;
        } catch (RuntimeException e) {
            fail("keySet() 抛了 " + describe(e) + "。");
            return null;
        }
    }

    private static <K extends Comparable<K>, V> void expectGet(BSTMap<K, V> map, K key, V expected, String when) {
        V actual = get(map, key);
        if (!Objects.equals(actual, expected)) {
            fail(when + "：get(" + quote(key) + ") 应该是 " + quote(expected) + "，实际是 " + quote(actual) + "。");
        }
    }

    private static <K extends Comparable<K>, V> void expectContains(
            BSTMap<K, V> map, K key, boolean expected, String when) {
        boolean actual = contains(map, key);
        if (actual != expected) {
            fail(when + "：containsKey(" + quote(key) + ") 应该是 " + expected + "，实际是 " + actual + "。");
        }
    }

    private static <K extends Comparable<K>, V> void expectSize(BSTMap<K, V> map, int expected, String when) {
        int actual = size(map);
        if (actual != expected) {
            fail(when + "：size() 应该是 " + expected + "，实际是 " + actual + "。");
        }
    }

    private static <K extends Comparable<K>, V> void expectRemove(
            BSTMap<K, V> map, K key, V expected, String when) {
        V actual = remove(map, key);
        if (!Objects.equals(actual, expected)) {
            fail(when + "：remove(" + quote(key) + ") 应该返回 " + quote(expected) + "，实际是 " + quote(actual) + "。");
        }
    }

    private static String randomKey(Random random, int length) {
        char[] chars = new char[length];
        for (int i = 0; i < length; i++) {
            chars[i] = (char) ('a' + random.nextInt(26));
        }
        return new String(chars);
    }

    private static String preview(List<String> keys) {
        int limit = Math.min(keys.size(), 8);
        return keys.subList(0, limit) + (keys.size() > limit ? " ..." : "");
    }

    private static String quote(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof String string) {
            return "\"" + string + "\"";
        }
        if (value instanceof Character character) {
            return "'" + character + "'";
        }
        return String.valueOf(value);
    }

    private static String describe(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            return error.getClass().getSimpleName();
        }
        return error.getClass().getSimpleName() + ": " + message;
    }

    private static void fail(String message) {
        throw new AssertionError(message);
    }

    private static String disassembleBstMap() {
        try {
            Path javap = Path.of(System.getProperty("java.home"), "bin", "javap");
            Path classpath = classpathRoot();
            List<String> classNames = new ArrayList<>();
            try (var stream = Files.list(classpath)) {
                stream.map(path -> path.getFileName().toString())
                        .filter(name -> name.equals("BSTMap.class") || name.startsWith("BSTMap$"))
                        .filter(name -> name.endsWith(".class"))
                        .map(name -> name.substring(0, name.length() - ".class".length()))
                        .sorted()
                        .forEach(classNames::add);
            }
            if (classNames.isEmpty()) {
                fail("找不到 BSTMap.class。先编译 BSTMap。");
            }
            StringBuilder all = new StringBuilder();
            for (String className : classNames) {
                Process process = new ProcessBuilder(
                        javap.toString(), "-c", "-p", "-classpath", classpath.toString(), className)
                        .redirectErrorStream(true)
                        .start();
                byte[] output = process.getInputStream().readAllBytes();
                if (!process.waitFor(10, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    fail("javap 超时，没读完 " + className + "。");
                }
                String text = new String(output, StandardCharsets.UTF_8);
                if (process.exitValue() != 0) {
                    fail("javap 没法反汇编 " + className + "：\n" + text);
                }
                all.append(text).append('\n');
            }
            return all.toString();
        } catch (AssertionError failed) {
            throw failed;
        } catch (Exception e) {
            fail("没法反汇编 BSTMap：" + e);
            return "";
        }
    }

    private static Path classpathRoot() throws URISyntaxException {
        CodeSource source = BSTMap.class.getProtectionDomain().getCodeSource();
        if (source != null && source.getLocation() != null) {
            return Path.of(source.getLocation().toURI());
        }
        URL resource = BSTMap.class.getResource("/BSTMap.class");
        if (resource == null) {
            fail("BSTMap.class 不在 classpath 上。");
        }
        return Path.of(resource.toURI()).getParent();
    }
}
