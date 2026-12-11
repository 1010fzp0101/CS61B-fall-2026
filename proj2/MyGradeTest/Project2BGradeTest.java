import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Project 2 实现本地评分，满分 100。
 *
 * <p>对照规格检查 {@code ArrayDeque61B}：环形数组、从长度 8 开始、按倍数放大、
 * 长度大于等于 16 时占用率至少 25%、删掉的元素不再留在数组里、
 * {@code get} 等是常数时间、{@code iterator} / {@code equals} / {@code toString}
 * 不调用 {@code toList}。
 *
 * <p>规格：https://fa26.datastructur.es/projects/proj2/
 *
 * <p>在 IntelliJ 里打开 {@code proj2}，运行 {@code Project2BGradeTest}。
 */
public class Project2BGradeTest {
    private static final long SPEED_BUDGET_NANOS = 1_500_000_000L;
    private static final Set<String> PREFERRED_ARRAY_NAMES = Set.of(
            "items", "array", "data", "elems", "elements", "buffer");

    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        System.out.println("规格: https://fa26.datastructur.es/projects/proj2/");
        return GradeMain.run(Project2BGradeTest.class, "Project 2 — ArrayDeque61B 的实现");
    }

    @Test
    @Order(1)
    @Graded(points = 2)
    @DisplayName("类声明：ArrayDeque61B<T> implements Deque61B<T>，以及 public 无参构造器 (2)")
    public void classShape() {
        Class<?> clazz = loadClass();
        if (!Modifier.isPublic(clazz.getModifiers()) || clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
            fail("ArrayDeque61B 必须是 public 的具体类。");
        }
        if (clazz.getTypeParameters().length != 1) {
            fail("类要写成 ArrayDeque61B<T>，带一个类型参数。");
        }
        boolean genericDeque = false;
        for (Type iface : clazz.getGenericInterfaces()) {
            if (iface.getTypeName().startsWith("Deque61B<")) {
                genericDeque = true;
            }
        }
        if (!genericDeque || !Deque61B.class.isAssignableFrom(clazz)) {
            fail("要写成 implements Deque61B<T>。");
        }
        try {
            if (!Modifier.isPublic(clazz.getDeclaredConstructor().getModifiers())) {
                fail("无参构造器必须是 public。");
            }
        } catch (NoSuchMethodException e) {
            fail("需要一个无参构造器 public ArrayDeque61B()。");
        }
        new ArrayDeque61B<>();
    }

    @Test
    @Order(2)
    @Graded(points = 2)
    @DisplayName("构造完成后，底层数组长度是 8 (2)")
    public void initialCapacity() {
        ArrayDeque61B<String> deque = new ArrayDeque61B<>();
        int length = lengthOf(deque);
        if (length != 8) {
            fail("构造完成后底层数组长度必须是 8，现在是 " + length
                    + "。用 (T[]) new Object[8]，不能写 new T[8]。");
        }
    }

    @Test
    @Order(3)
    @Graded(points = 8)
    @DisplayName("Adding: addFirst 插到最前面，空 deque 的 toList 是空列表 (8)")
    public void addFirstOrder() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        assertSequence("空 deque", deque, List.of());
        deque.addFirst("back");
        assertSequence("addFirst 一次", deque, List.of("back"));
        deque.addFirst("middle");
        assertSequence("addFirst 两次", deque, List.of("middle", "back"));
        deque.addFirst("front");
        assertSequence("addFirst 三次", deque, List.of("front", "middle", "back"));
    }

    @Test
    @Order(4)
    @Graded(points = 8)
    @DisplayName("Adding: addLast 插到最后面，重复元素也要留着 (8)")
    public void addLastOrder() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("a");
        assertSequence("addLast 一次", deque, List.of("a"));
        deque.addLast("b");
        assertSequence("addLast 两次", deque, List.of("a", "b"));
        deque.addLast("a");
        assertSequence("重复元素", deque, List.of("a", "b", "a"));
    }

    @Test
    @Order(5)
    @Graded(points = 8)
    @DisplayName("Adding: addFirst 和 addLast 混用，toList 是独立副本 (8)")
    public void mixedAddsAndCopy() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("b");
        deque.addFirst("a");
        deque.addLast("c");
        deque.addFirst("z");
        assertSequence("混合插入", deque, List.of("z", "a", "b", "c"));

        List<String> first = deque.toList();
        if (first == null) {
            fail("toList() 返回了 null。");
        }
        deque.addLast("d");
        assertWithMessage("后来的 addLast 不能改掉已经返回的列表")
                .that(first).containsExactly("z", "a", "b", "c").inOrder();
        try {
            first.add("nope");
        } catch (UnsupportedOperationException ignored) {
            // 返回不可变列表也可以，只要 deque 自己没被改掉。
        }
        assertSequence("改 toList 的结果不能改掉 deque", deque, List.of("z", "a", "b", "c", "d"));
    }

    @Test
    @Order(6)
    @Graded(points = 2)
    @DisplayName("isEmpty: 新建为 true，有元素为 false，删空后又为 true (2)")
    public void isEmptyTransitions() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        assertWithMessage("新建的 deque 应该是空的").that(deque.isEmpty()).isTrue();
        deque.addLast("x");
        assertWithMessage("addLast 之后不应该是空的").that(deque.isEmpty()).isFalse();
        deque.addFirst("y");
        assertWithMessage("还有元素时 isEmpty 应该是 false").that(deque.isEmpty()).isFalse();
        deque.removeLast();
        deque.removeFirst();
        assertWithMessage("元素都删掉之后应该重新变成空的").that(deque.isEmpty()).isTrue();
    }

    @Test
    @Order(7)
    @Graded(points = 2)
    @DisplayName("size: 空、插入、删除、对空 deque 再删 (2)")
    public void sizeTracks() {
        Deque61B<Integer> deque = new ArrayDeque61B<>();
        assertThat(deque.size()).isEqualTo(0);
        deque.addLast(1);
        assertThat(deque.size()).isEqualTo(1);
        deque.addFirst(2);
        assertThat(deque.size()).isEqualTo(2);
        deque.removeLast();
        assertThat(deque.size()).isEqualTo(1);
        deque.removeFirst();
        assertThat(deque.size()).isEqualTo(0);
        deque.removeFirst();
        deque.removeLast();
        assertWithMessage("对空 deque 删除，size 仍然是 0").that(deque.size()).isEqualTo(0);
    }

    @Test
    @Order(8)
    @Graded(points = 2)
    @DisplayName("get: 空 deque 的 getFirst/getLast 是 null，读取不删除 (2)")
    public void getFirstAndLast() {
        Deque61B<String> empty = new ArrayDeque61B<>();
        assertThat(empty.getFirst()).isNull();
        assertThat(empty.getLast()).isNull();
        assertThat(empty.size()).isEqualTo(0);

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("only");
        assertThat(deque.getFirst()).isEqualTo("only");
        assertThat(deque.getLast()).isEqualTo("only");
        deque.addFirst("head");
        deque.addLast("tail");
        assertThat(deque.getFirst()).isEqualTo("head");
        assertThat(deque.getLast()).isEqualTo("tail");
        assertSequence("getFirst/getLast 不能把元素删掉", deque, List.of("head", "only", "tail"));
    }

    @Test
    @Order(9)
    @Graded(points = 2)
    @DisplayName("get: 合法下标取到元素，负数、size、很大的下标都是 null (2)")
    public void getIndexes() {
        Deque61B<String> empty = new ArrayDeque61B<>();
        assertThat(empty.get(0)).isNull();
        assertThat(empty.get(-1)).isNull();
        assertThat(empty.get(1)).isNull();

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        assertThat(deque.get(0)).isEqualTo("a");
        assertThat(deque.get(1)).isEqualTo("b");
        assertThat(deque.get(2)).isEqualTo("c");
        assertThat(deque.get(-1)).isNull();
        assertThat(deque.get(3)).isNull();
        assertThat(deque.get(1000)).isNull();
        assertSequence("get 不能改 deque", deque, List.of("a", "b", "c"));
    }

    @Test
    @Order(10)
    @Graded(points = 8)
    @DisplayName("Removing: removeFirst 从前面删，空 deque 返回 null (8)")
    public void removeFirstOrder() {
        Deque61B<String> empty = new ArrayDeque61B<>();
        assertThat(empty.removeFirst()).isNull();
        assertThat(empty.removeFirst()).isNull();
        assertSequence("空 removeFirst 之后", empty, List.of());

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        assertThat(deque.removeFirst()).isEqualTo("a");
        assertSequence("删掉头", deque, List.of("b", "c", "d"));
        assertThat(deque.removeFirst()).isEqualTo("b");
        assertThat(deque.removeFirst()).isEqualTo("c");
        assertSequence("还剩一个", deque, List.of("d"));
        assertThat(deque.getFirst()).isEqualTo("d");
        assertThat(deque.getLast()).isEqualTo("d");
        assertThat(deque.removeFirst()).isEqualTo("d");
        assertSequence("删空", deque, List.of());
        deque.addLast("next");
        assertSequence("删空后再加", deque, List.of("next"));

        Deque61B<Integer> wrapped = new ArrayDeque61B<>();
        for (int i = 0; i < 8; i++) {
            wrapped.addFirst(i);
        }
        List<Integer> expect = new ArrayList<>();
        for (int i = 7; i >= 0; i--) {
            expect.add(i);
        }
        assertSequence("addFirst 八次，头应该绕到数组另一头", wrapped, expect);
        for (int i = 7; i >= 0; i--) {
            assertWithMessage("第 " + (7 - i) + " 次 removeFirst").that(wrapped.removeFirst()).isEqualTo(i);
        }
        assertSequence("绕一圈之后删空", wrapped, List.of());
    }

    @Test
    @Order(11)
    @Graded(points = 8)
    @DisplayName("Removing: removeLast 从后面删，空 deque 返回 null (8)")
    public void removeLastOrder() {
        Deque61B<String> empty = new ArrayDeque61B<>();
        assertThat(empty.removeLast()).isNull();
        assertSequence("空 removeLast 之后", empty, List.of());

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        assertThat(deque.removeLast()).isEqualTo("d");
        assertSequence("删掉尾", deque, List.of("a", "b", "c"));
        assertThat(deque.removeLast()).isEqualTo("c");
        assertThat(deque.removeLast()).isEqualTo("b");
        assertSequence("还剩一个", deque, List.of("a"));
        assertThat(deque.removeLast()).isEqualTo("a");
        assertSequence("删空", deque, List.of());
        deque.addFirst("z");
        assertSequence("删空后 addFirst", deque, List.of("z"));

        Deque61B<Integer> wrapped = new ArrayDeque61B<>();
        for (int i = 0; i < 8; i++) {
            wrapped.addLast(i);
        }
        for (int i = 7; i >= 0; i--) {
            assertWithMessage("removeLast 应得到 " + i).that(wrapped.removeLast()).isEqualTo(i);
        }
        assertSequence("从尾删空", wrapped, List.of());
        wrapped.addFirst(5);
        wrapped.addLast(6);
        assertSequence("删空后两端再加", wrapped, List.of(5, 6));
    }

    @Test
    @Order(12)
    @Graded(points = 6)
    @DisplayName("Removing: 删掉的引用要清掉，删空后还能再用，随机混合操作 (6)")
    public void drainReuseAndNull() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        String[] values = new String[6];
        for (int i = 0; i < values.length; i++) {
            values[i] = new String("keep-" + i);
            deque.addLast(values[i]);
        }
        for (int i = 0; i < values.length; i++) {
            assertThat(deque.removeFirst()).isSameInstanceAs(values[i]);
            assertNotRetained("removeFirst " + values[i], deque, values[i]);
        }
        assertSequence("六个都删掉", deque, List.of());
        deque.addFirst("again");
        assertSequence("删空后重新使用", deque, List.of("again"));
        randomMix();
    }

    @Test
    @Order(13)
    @Graded(points = 8)
    @DisplayName("Memory: 超过 8 个元素后按倍数放大，顺序仍然对 (8)")
    public void resizeUp() {
        grow("addLast", false);
        grow("addFirst", true);
    }

    @Test
    @Order(14)
    @Graded(points = 8)
    @DisplayName("Memory: 长度 >= 16 时占用率至少 25%，删光后不能留着大数组 (8)")
    public void resizeDown() {
        shrink("removeLast", false);
        shrink("removeFirst", true);
    }

    @Test
    @Order(15)
    @Graded(points = 4)
    @DisplayName("常数时间，且除了 toList 里的 ArrayList 之外不用 java.util 的数据结构 (4)")
    public void speedAndRestrictions() {
        List<String> problems = Bytecode.problems(loadClass());
        if (!problems.isEmpty()) {
            fail(String.join("\n", problems));
        }
        Deque61B<Integer> probe = new ArrayDeque61B<>();
        probe.addLast(1);
        probe.addFirst(0);
        if (probe.size() != 2 || !Objects.equals(probe.get(0), 0) || !Objects.equals(probe.get(1), 1)) {
            fail("addFirst、addLast 或 get 还不对。这一项同时检查功能和时间。");
        }

        int count = 20_000;
        Deque61B<Integer> deque = new ArrayDeque61B<>();
        long start = System.nanoTime();
        for (int i = 0; i < count; i++) {
            deque.addLast(i);
            if ((i & 511) == 0) {
                checkTime(start, "addLast");
            }
        }
        if (deque.size() != count || !Objects.equals(deque.getFirst(), 0) || !Objects.equals(deque.get(count - 1), count - 1)) {
            fail("连续 addLast " + count + " 次之后，size 应是 " + count + "，两头应是 0 和 " + (count - 1) + "。");
        }
        for (int i = 0; i < count; i++) {
            Object got = deque.removeFirst();
            if (!Objects.equals(got, i)) {
                fail("第 " + i + " 次 removeFirst 应返回 " + i + "，实际是 " + got + "。");
            }
            if ((i & 511) == 0) {
                checkTime(start, "removeFirst");
            }
        }
        if (!deque.isEmpty() || deque.size() != 0) {
            fail("全部 removeFirst 之后 deque 应该是空的。");
        }

        Deque61B<Integer> readable = new ArrayDeque61B<>();
        int width = 4_000;
        for (int i = 0; i < width; i++) {
            readable.addLast(i);
        }
        for (int i = 0; i < 100_000; i++) {
            int index = i % width;
            Object got = readable.get(index);
            if (!Objects.equals(got, index)) {
                fail("get(" + index + ") 应返回 " + index + "，实际是 " + got + "。get 必须是常数时间。");
            }
            if (i % 2 == 0 && !Objects.equals(readable.getFirst(), 0)) {
                fail("getFirst 应返回 0。");
            }
            if (i % 2 == 1 && !Objects.equals(readable.getLast(), width - 1)) {
                fail("getLast 应返回 " + (width - 1) + "。");
            }
            if ((i & 1023) == 0) {
                checkTime(start, "get");
            }
        }
    }

    @Test
    @Order(16)
    @Graded(points = 2)
    @DisplayName("getRecursive 按规格抛出 UnsupportedOperationException (2)")
    public void getRecursiveThrows() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("item");
        try {
            deque.getRecursive(0);
            fail("getRecursive 应该抛出 UnsupportedOperationException。"
                    + "规格要求直接 throw，不用真的写成递归。");
        } catch (UnsupportedOperationException expected) {
            assertSequence("抛异常不能把 deque 弄坏", deque, List.of("item"));
        }
    }

    @Test
    @Order(17)
    @Graded(points = 7)
    @DisplayName("Object methods: iterator 按从前到后的顺序，Deque61B 实现 Iterable (7)")
    public void iteratorOrder() {
        if (!Iterable.class.isAssignableFrom(Deque61B.class)) {
            fail("把 Deque61B 改成 public interface Deque61B<T> extends Iterable<T>。"
                    + "这是规格里唯一要改 Deque61B.java 的地方。");
        }
        Deque61B<String> empty = new ArrayDeque61B<>();
        Iterator<String> none = iterate(empty);
        if (none.hasNext()) {
            fail("空 deque 的 iterator.hasNext() 应该是 false。");
        }

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("b");
        deque.addLast("c");
        deque.addFirst("a");
        deque.removeFirst();
        deque.addLast("d");
        // a 被删掉，剩下 b, c, d。addFirst 会让头不在数组下标 0。
        assertIteration("addFirst 之后再删掉头", deque, List.of("b", "c", "d"));

        Deque61B<Integer> wrapped = new ArrayDeque61B<>();
        List<Integer> expect = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            wrapped.addFirst(i);
            expect.add(0, i);
        }
        assertIteration("放大并且头在数组中间时", wrapped, expect);

        Iterator<String> first = iterate(deque);
        Iterator<String> second = iterate(deque);
        assertThat(first.next()).isEqualTo("b");
        assertWithMessage("一个 iterator 往前走，不能把另一个 iterator 也往前带").that(second.next()).isEqualTo("b");
        assertSequence("遍历不能删元素", deque, List.of("b", "c", "d"));
    }

    @Test
    @Order(18)
    @Graded(points = 7)
    @DisplayName("Object methods: equals 比元素和顺序，空引用和别的类型返回 false (7)")
    public void equalsContract() {
        Deque61B<String> frontBuilt = new ArrayDeque61B<>();
        frontBuilt.addFirst("back");
        frontBuilt.addFirst("middle");
        frontBuilt.addFirst("front");
        Deque61B<String> backBuilt = new ArrayDeque61B<>();
        backBuilt.addLast("front");
        backBuilt.addLast("middle");
        backBuilt.addLast("back");
        if (!frontBuilt.equals(frontBuilt)) {
            fail("deque 应该等于它自己。");
        }
        if (!frontBuilt.equals(backBuilt) || !backBuilt.equals(frontBuilt)) {
            fail("两个 deque 的元素和顺序都是 [front, middle, back] 时，equals 应该是 true。"
                    + "一个用 addFirst 建成，一个用 addLast 建成，也要相等。");
        }
        try {
            if (frontBuilt.equals(null)) {
                fail("equals(null) 必须返回 false。");
            }
        } catch (NullPointerException e) {
            fail("equals(null) 必须返回 false，不能抛 NullPointerException。");
        }
        try {
            if (frontBuilt.equals("front")) {
                fail("和其他类型比较必须返回 false。");
            }
        } catch (ClassCastException e) {
            fail("equals 要先判断类型。直接强转会抛 ClassCastException。");
        }
        Deque61B<String> different = new ArrayDeque61B<>();
        different.addLast("front");
        different.addLast("back");
        different.addLast("middle");
        if (frontBuilt.equals(different)) {
            fail("顺序不同的时候 equals 必须是 false。");
        }
        backBuilt.addLast("tail");
        if (frontBuilt.equals(backBuilt)) {
            fail("长度不同的时候 equals 必须是 false。");
        }

        Deque61B<String> resized = new ArrayDeque61B<>();
        for (int i = 0; i < 20; i++) {
            resized.addLast("n" + i);
        }
        while (resized.size() > 3) {
            resized.removeLast();
        }
        Deque61B<String> small = new ArrayDeque61B<>();
        small.addLast("n0");
        small.addLast("n1");
        small.addLast("n2");
        if (!resized.equals(small)) {
            fail("元素都是 [n0, n1, n2] 时应该相等，和数组容量、头尾下标无关。");
        }
    }

    @Test
    @Order(19)
    @Graded(points = 6)
    @DisplayName("Object methods: toString 打印成 [front, middle, back] (6)")
    public void toStringFormat() {
        Deque61B<String> empty = new ArrayDeque61B<>();
        assertWithMessage("空 deque 的 toString").that(empty.toString()).isEqualTo("[]");

        Deque61B<String> one = new ArrayDeque61B<>();
        one.addLast("only");
        assertWithMessage("一个元素的 toString").that(one.toString()).isEqualTo("[only]");

        Deque61B<String> deque = new ArrayDeque61B<>();
        deque.addLast("front");
        deque.addLast("middle");
        deque.addLast("back");
        assertWithMessage("三个元素的 toString").that(deque.toString()).isEqualTo("[front, middle, back]");
    }

    private static void grow(String how, boolean front) {
        Deque61B<Integer> deque = new ArrayDeque61B<>();
        int prev = lengthOf(deque);
        if (prev != 8) {
            fail("构造完成后数组长度必须是 8，现在是 " + prev + "。");
        }
        boolean grew = false;
        List<Integer> expect = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            if (front) {
                deque.addFirst(i);
                expect.add(0, i);
            } else {
                deque.addLast(i);
                expect.add(i);
            }
            int now = lengthOf(deque);
            if (now > prev) {
                if (now * 2L < prev * 3L) {
                    fail(how + ": 数组从 " + prev + " 变成 " + now + "。请按倍数放大，例如每次变成 2 倍。");
                }
                grew = true;
            } else if (now < prev) {
                fail(how + " 的时候数组变短了。");
            }
            prev = now;
            assertUsage(how, deque);
        }
        if (!grew) {
            fail(how + " 加了 40 个元素，数组还没有放大。");
        }
        assertSequence(how + " 放大之后", deque, expect);
    }

    private static void shrink(String how, boolean front) {
        Deque61B<String> deque = new ArrayDeque61B<>();
        List<String> mirror = new ArrayList<>();
        int maxLength = 0;
        for (int i = 0; i < 40; i++) {
            String value = new String("v" + i);
            deque.addLast(value);
            mirror.add(value);
            maxLength = Math.max(maxLength, lengthOf(deque));
            assertUsage(how, deque);
        }
        if (maxLength < 16) {
            fail(how + ": 加到 40 个以后，数组长度应该至少是 16，现在是 " + maxLength + "。");
        }
        while (!mirror.isEmpty()) {
            String expect = front ? mirror.remove(0) : mirror.remove(mirror.size() - 1);
            String got = front ? deque.removeFirst() : deque.removeLast();
            if (!expect.equals(got)) {
                fail(how + " 应返回 " + expect + "，实际返回了 " + got + "。");
            }
            assertNotRetained(how, deque, expect);
            assertUsage(how, deque);
        }
        int left = lengthOf(deque);
        if (left >= 16 || left >= maxLength) {
            fail(how + ": 40 个元素删光后，数组长度仍是 " + left
                    + "。长度 >= 16 时占用率至少要有 25%，所以最后应该缩到 16 以下。");
        }
        assertSequence(how + " 删光之后", deque, List.of());
    }

    private static void randomMix() {
        Deque61B<String> deque = new ArrayDeque61B<>();
        ArrayList<String> mirror = new ArrayList<>();
        Random random = new Random(0x61B);
        for (int step = 0; step < 800; step++) {
            int op = random.nextInt(5);
            if (mirror.isEmpty() || op == 0) {
                String value = "s" + step;
                if (random.nextBoolean()) {
                    deque.addFirst(value);
                    mirror.add(0, value);
                } else {
                    deque.addLast(value);
                    mirror.add(value);
                }
            } else if (op == 1) {
                String got = deque.removeFirst();
                String expect = mirror.remove(0);
                if (!expect.equals(got)) {
                    fail("第 " + step + " 步 removeFirst 得到 " + got + "，期望 " + expect + "。");
                }
            } else if (op == 2) {
                String got = deque.removeLast();
                String expect = mirror.remove(mirror.size() - 1);
                if (!expect.equals(got)) {
                    fail("第 " + step + " 步 removeLast 得到 " + got + "，期望 " + expect + "。");
                }
            } else if (op == 3) {
                int index = random.nextInt(mirror.size());
                if (!mirror.get(index).equals(deque.get(index))) {
                    fail("第 " + step + " 步 get(" + index + ") 得到 " + deque.get(index)
                            + "，期望 " + mirror.get(index) + "。");
                }
            } else if (!mirror.get(0).equals(deque.getFirst())
                    || !mirror.get(mirror.size() - 1).equals(deque.getLast())) {
                fail("第 " + step + " 步 getFirst/getLast 和当前内容不一致。");
            }
            if (deque.size() != mirror.size() || !deque.toList().equals(mirror)) {
                fail("第 " + step + " 步之后内容不对。\n期望 " + mirror + "\n实际 " + deque.toList());
            }
        }
        if (mirror.isEmpty()) {
            assertThat(deque.removeFirst()).isNull();
            assertThat(deque.removeLast()).isNull();
        }
    }

    private static void assertSequence(String what, Deque61B<?> deque, List<?> expected) {
        List<?> actual = deque.toList();
        if (actual == null) {
            fail(what + ": toList() 返回了 null。空 deque 也要返回一个空列表。");
        }
        assertWithMessage(what + " 的 toList()").that(actual).containsExactlyElementsIn(expected).inOrder();
        assertWithMessage(what + " 的 size()").that(deque.size()).isEqualTo(expected.size());
        for (int i = 0; i < expected.size(); i++) {
            assertWithMessage(what + " 的 get(" + i + ")").that(deque.get(i)).isEqualTo(expected.get(i));
        }
        if (expected.isEmpty()) {
            assertWithMessage(what + " 的 getFirst()").that(deque.getFirst()).isNull();
            assertWithMessage(what + " 的 getLast()").that(deque.getLast()).isNull();
        } else {
            assertWithMessage(what + " 的 getFirst()").that(deque.getFirst()).isEqualTo(expected.get(0));
            assertWithMessage(what + " 的 getLast()").that(deque.getLast()).isEqualTo(expected.get(expected.size() - 1));
        }
    }

    private static void assertUsage(String what, Deque61B<?> deque) {
        int size = deque.size();
        int length = lengthOf(deque);
        if (length < size) {
            fail(what + ": 数组长度 " + length + " 比元素个数 " + size + " 还小。");
        }
        if (length >= 16 && size * 4L < length) {
            fail(what + ": 数组长度 " + length + "，元素 " + size
                    + " 个，占用率低于 25%。长度 >= 16 时，元素个数至少要达到长度的 25%。");
        }
    }

    private static void assertNotRetained(String what, Object deque, Object removed) {
        for (Object slot : backing(deque)) {
            if (slot == removed) {
                fail(what + ": 删掉的元素还留在数组里。remove 之后要把那个格子设成 null。");
            }
        }
    }

    private static void checkTime(long start, String what) {
        if (System.nanoTime() - start > SPEED_BUDGET_NANOS) {
            fail(what + " 太慢。只有数组放大或缩小时才能把元素扫一遍；"
                    + "get、getFirst、getLast、size、isEmpty 必须是常数时间。放大要按倍数，不能每次加一格。");
        }
    }

    private static void assertIteration(String what, Deque61B<?> deque, List<?> expected) {
        List<Object> got = new ArrayList<>();
        Iterator<?> iterator = iterate(deque);
        while (iterator.hasNext()) {
            got.add(iterator.next());
            if (got.size() > expected.size()) {
                fail(what + ": iterator 的元素比 deque 还多。");
            }
        }
        assertWithMessage(what + " 的 iterator").that(got).containsExactlyElementsIn(expected).inOrder();
    }

    @SuppressWarnings("unchecked")
    private static <T> Iterator<T> iterate(Deque61B<T> deque) {
        try {
            Method method = deque.getClass().getMethod("iterator");
            Object value = method.invoke(deque);
            if (!(value instanceof Iterator<?>)) {
                fail("iterator() 应该返回 Iterator。");
            }
            return (Iterator<T>) value;
        } catch (NoSuchMethodException e) {
            fail("ArrayDeque61B 要实现 public Iterator<T> iterator()。");
            return null;
        } catch (ReflectiveOperationException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            fail("iterator() 抛出了 " + cause);
            return null;
        }
    }

    private static int lengthOf(Object deque) {
        return backing(deque).length;
    }

    private static Object[] backing(Object deque) {
        List<Field> arrays = new ArrayList<>();
        ArrayDeque<Object> queue = new ArrayDeque<>();
        Set<Object> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        queue.add(deque);
        while (!queue.isEmpty()) {
            Object current = queue.remove();
            if (current == null || !seen.add(current)) {
                continue;
            }
            Class<?> type = current.getClass();
            if (current != deque && !type.getName().startsWith(deque.getClass().getName())) {
                continue;
            }
            for (Field field : instanceFields(type)) {
                if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
                    continue;
                }
                Object value = read(field, current);
                if (value == null) {
                    continue;
                }
                if (value instanceof Object[] array) {
                    arrays.add(field);
                    field.setAccessible(true);
                    stash(field, array);
                } else if (value.getClass().getName().startsWith(deque.getClass().getName())) {
                    queue.add(value);
                }
            }
        }
        if (arrays.isEmpty()) {
            fail("没有找到存放元素的对象数组。构造器里写 (T[]) new Object[8]，并放进实例变量。");
        }
        Field named = null;
        Field largest = arrays.get(0);
        int largestLength = -1;
        for (Field field : arrays) {
            Object[] array = cached(field);
            if (array == null) {
                continue;
            }
            if (PREFERRED_ARRAY_NAMES.contains(field.getName()) && named == null) {
                named = field;
            }
            if (array.length > largestLength) {
                largest = field;
                largestLength = array.length;
            }
        }
        Field chosen = named == null ? largest : named;
        Object[] array = cached(chosen);
        if (array == null) {
            fail("字段 " + chosen.getName() + " 现在不是数组。构造时要 new Object[8]。");
        }
        ARRAYS.remove();
        return array;
    }

    private static final ThreadLocal<Map<Field, Object[]>> ARRAYS = ThreadLocal.withInitial(IdentityHashMap::new);

    private static void stash(Field field, Object[] array) {
        ARRAYS.get().put(field, array);
    }

    private static Object[] cached(Field field) {
        return ARRAYS.get().get(field);
    }

    private static List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                fields.add(field);
            }
        }
        return fields;
    }

    private static Object read(Field field, Object target) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            fail("读不到字段 " + field.getName() + ": " + e.getMessage());
            return null;
        }
    }

    private static Class<?> loadClass() {
        try {
            return Class.forName("ArrayDeque61B");
        } catch (ClassNotFoundException e) {
            fail("没有找到 ArrayDeque61B。");
            return null;
        }
    }

    /** The rules come from the Project 2 spec: constant time, no toList outside itself, ArrayList only in toList. */
    private static final class Bytecode {
        private static final Map<String, String> DESC = Map.ofEntries(
                Map.entry("addFirst", "(Ljava/lang/Object;)V"),
                Map.entry("addLast", "(Ljava/lang/Object;)V"),
                Map.entry("removeFirst", "()Ljava/lang/Object;"),
                Map.entry("removeLast", "()Ljava/lang/Object;"),
                Map.entry("getFirst", "()Ljava/lang/Object;"),
                Map.entry("getLast", "()Ljava/lang/Object;"),
                Map.entry("get", "(I)Ljava/lang/Object;"),
                Map.entry("getRecursive", "(I)Ljava/lang/Object;"),
                Map.entry("size", "()I"),
                Map.entry("isEmpty", "()Z"),
                Map.entry("toList", "()Ljava/util/List;"),
                Map.entry("iterator", "()Ljava/util/Iterator;"));
        private static final Set<String> BANNED_TYPES = Set.of(
                "java/util/ArrayList", "java/util/LinkedList", "java/util/ArrayDeque",
                "java/util/HashMap", "java/util/LinkedHashMap", "java/util/TreeMap",
                "java/util/HashSet", "java/util/LinkedHashSet", "java/util/TreeSet",
                "java/util/Vector", "java/util/Stack", "java/util/PriorityQueue", "java/util/Hashtable");
        private static final List<String> CONSTANT_TIME = List.of(
                "get", "getFirst", "getLast", "size", "isEmpty");
        private static final List<String> NO_RECURSION = List.of(
                "addFirst", "addLast", "removeFirst", "removeLast",
                "get", "getFirst", "getLast", "size", "isEmpty");

        private final ClassNode outer;
        private final Map<String, MethodNode> methods = new HashMap<>();
        private final Map<String, List<String>> edges = new HashMap<>();

        private Bytecode(List<ClassNode> nodes) {
            this.outer = nodes.get(0);
            for (ClassNode node : nodes) {
                for (MethodNode method : node.methods) {
                    methods.put(key(node.name, method), method);
                }
            }
            for (ClassNode node : nodes) {
                for (MethodNode method : node.methods) {
                    edges.put(key(node.name, method), callees(method));
                }
            }
        }

        static List<String> problems(Class<?> clazz) {
            List<ClassNode> nodes = loadFamily(clazz);
            if (nodes.isEmpty()) {
                return List.of("读不到 ArrayDeque61B.class。");
            }
            Bytecode code = new Bytecode(nodes);
            List<String> problems = new ArrayList<>();
            for (String name : CONSTANT_TIME) {
                if (code.roots(name).isEmpty()) {
                    problems.add("找不到 " + name + " 的实现。");
                } else if (code.reachesLoop(name)) {
                    problems.add(name + " 必须是常数时间，不能循环。数组下标可以直接算出来。");
                }
            }
            for (String name : NO_RECURSION) {
                if (!code.roots(name).isEmpty() && code.reachesRecursion(name)) {
                    problems.add(name + " 不能递归。");
                }
            }
            for (Map.Entry<String, MethodNode> entry : code.methods.entrySet()) {
                MethodNode method = entry.getValue();
                for (MethodInsnNode call : invokes(method)) {
                    if (call.name.equals("toList") && isDequeOwner(call.owner)) {
                        problems.add(pretty(method) + " 不能调用 toList。规格禁止在 ArrayDeque61B 里面调用 toList。");
                        break;
                    }
                }
            }
            Set<String> fromToList = code.reachable("toList");
            List<String> otherRoots = new ArrayList<>();
            for (String name : List.of(
                    "addFirst", "addLast", "removeFirst", "removeLast", "get", "getRecursive",
                    "getFirst", "getLast", "size", "isEmpty", "iterator", "equals", "toString",
                    "main", "<init>", "<clinit>")) {
                otherRoots.addAll(code.roots(name));
            }
            Set<String> fromOther = code.reachableFrom(otherRoots);
            for (Map.Entry<String, MethodNode> entry : code.methods.entrySet()) {
                boolean allowArrayList = fromToList.contains(entry.getKey()) && !fromOther.contains(entry.getKey());
                String banned = bannedUse(entry.getValue(), allowArrayList);
                if (banned != null) {
                problems.add(pretty(entry.getValue()) + " 用了 " + banned
                        + "。实现里不能用 java.util 的数据结构；只有 toList 可以 new ArrayList。");
                }
            }
            return problems;
        }

        private static List<ClassNode> loadFamily(Class<?> clazz) {
            List<ClassNode> nodes = new ArrayList<>();
            ClassNode outer = readResource(clazz, clazz.getSimpleName() + ".class");
            if (outer == null) {
                return nodes;
            }
            nodes.add(outer);
            Path dir = codeDir(clazz);
            if (dir == null) {
                return nodes;
            }
            try (var stream = Files.newDirectoryStream(dir, clazz.getSimpleName() + "$*.class")) {
                for (Path file : stream) {
                    try (InputStream in = Files.newInputStream(file)) {
                        nodes.add(read(in));
                    }
                }
            } catch (Exception ignored) {
                // The outer class is enough when there is no inner class.
            }
            return nodes;
        }

        private static ClassNode readResource(Class<?> clazz, String name) {
            try (InputStream in = clazz.getResourceAsStream(name)) {
                if (in == null) {
                    return null;
                }
                return read(in);
            } catch (Exception e) {
                return null;
            }
        }

        private static ClassNode read(InputStream in) throws java.io.IOException {
            ClassReader reader = new ClassReader(in);
            ClassNode node = new ClassNode();
            reader.accept(node, 0);
            return node;
        }

        private static Path codeDir(Class<?> clazz) {
            try {
                var source = clazz.getProtectionDomain().getCodeSource();
                if (source == null || source.getLocation() == null) {
                    return null;
                }
                Path path = Path.of(source.getLocation().toURI());
                return Files.isDirectory(path) ? path : null;
            } catch (Exception e) {
                return null;
            }
        }

        private List<String> callees(MethodNode method) {
            List<String> out = new ArrayList<>();
            for (MethodInsnNode call : invokes(method)) {
                if (call.name.equals("<init>") || call.name.equals("<clinit>")) {
                    continue;
                }
                String direct = call.owner + "." + call.name + call.desc;
                if (methods.containsKey(direct)) {
                    out.add(direct);
                    continue;
                }
                if (call.owner.equals("Deque61B")) {
                    String mapped = outer.name + "." + call.name + call.desc;
                    if (methods.containsKey(mapped)) {
                        out.add(mapped);
                    }
                }
            }
            return out;
        }

        private boolean reachesLoop(String name) {
            for (String methodKey : reachable(name)) {
                MethodNode method = methods.get(methodKey);
                if (method != null && hasBackEdge(method)) {
                    return true;
                }
            }
            return false;
        }

        private boolean reachesRecursion(String name) {
            Set<String> stack = new HashSet<>();
            Set<String> seen = new HashSet<>();
            for (String root : roots(name)) {
                if (cycle(root, stack, seen)) {
                    return true;
                }
            }
            return false;
        }

        private boolean cycle(String key, Set<String> stack, Set<String> seen) {
            if (!stack.add(key)) {
                return true;
            }
            if (!seen.add(key)) {
                stack.remove(key);
                return false;
            }
            for (String next : edges.getOrDefault(key, List.of())) {
                if (cycle(next, stack, seen)) {
                    return true;
                }
            }
            stack.remove(key);
            return false;
        }

        private Set<String> reachable(String name) {
            return reachableFrom(roots(name));
        }

        private Set<String> reachableFrom(List<String> roots) {
            ArrayDeque<String> queue = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            queue.addAll(roots);
            while (!queue.isEmpty()) {
                String key = queue.remove();
                if (!seen.add(key)) {
                    continue;
                }
                queue.addAll(edges.getOrDefault(key, List.of()));
            }
            return seen;
        }

        private List<String> roots(String name) {
            String descriptor = DESC.get(name);
            List<String> all = new ArrayList<>();
            List<String> real = new ArrayList<>();
            for (MethodNode method : outer.methods) {
                if (!method.name.equals(name)) {
                    continue;
                }
                if (descriptor != null && !method.desc.equals(descriptor)) {
                    continue;
                }
                String key = key(outer.name, method);
                all.add(key);
                boolean bridge = (method.access & Opcodes.ACC_BRIDGE) != 0;
                boolean synthetic = (method.access & Opcodes.ACC_SYNTHETIC) != 0;
                if (!bridge && !synthetic) {
                    real.add(key);
                }
            }
            return real.isEmpty() ? all : real;
        }

        private static List<MethodInsnNode> invokes(MethodNode method) {
            List<MethodInsnNode> calls = new ArrayList<>();
            if (method.instructions == null) {
                return calls;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call) {
                    calls.add(call);
                }
            }
            return calls;
        }

        private static boolean hasBackEdge(MethodNode method) {
            if (method.instructions == null) {
                return false;
            }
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

        private static String bannedUse(MethodNode method, boolean allowArrayList) {
            if (method.instructions == null) {
                return null;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                String owner = null;
                String name = null;
                if (insn instanceof MethodInsnNode call) {
                    owner = call.owner;
                    name = call.name;
                } else if (insn instanceof TypeInsnNode type && type.getOpcode() == Opcodes.NEW) {
                    owner = type.desc;
                } else if (insn instanceof FieldInsnNode field) {
                    owner = field.owner;
                }
                if (owner == null) {
                    continue;
                }
                if (allowArrayList && owner.equals("java/util/ArrayList")) {
                    continue;
                }
                if (BANNED_TYPES.contains(owner) || owner.startsWith("java/util/concurrent/")) {
                    return owner;
                }
                if ((owner.equals("java/util/List") || owner.equals("java/util/Set") || owner.equals("java/util/Map"))
                        && name != null
                        && (name.equals("of") || name.equals("copyOf") || name.equals("ofEntries"))) {
                    return owner + "." + name;
                }
                if (owner.equals("java/util/Arrays") && "asList".equals(name)) {
                    return "java/util/Arrays.asList";
                }
                if (owner.equals("java/util/Collections") && name != null) {
                    return "java/util/Collections." + name;
                }
            }
            return null;
        }

        private static boolean isDequeOwner(String owner) {
            return owner.equals("Deque61B") || owner.equals("ArrayDeque61B") || owner.endsWith("/ArrayDeque61B");
        }

        private static String key(String owner, MethodNode method) {
            return owner + "." + method.name + method.desc;
        }

        private static String pretty(MethodNode method) {
            return method.name + method.desc;
        }
    }
}
