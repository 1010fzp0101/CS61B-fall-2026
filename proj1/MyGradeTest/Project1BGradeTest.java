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
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Project 1B 本地评分，满分 100。
 *
 * <p>检查 {@code LinkedListDeque61B} 是否按规格实现：循环哨兵双向链表、
 * {@link Deque61B} 的行为，以及 add/remove/size/isEmpty/getFirst/getLast 为常数时间、
 * {@code get} 用迭代、{@code getRecursive} 用递归。
 *
 * <p>规格：https://fa26.datastructur.es/projects/proj1/proj1b/
 */
public class Project1BGradeTest {
    private static final List<String> CONSTANT_TIME = List.of(
            "addFirst", "addLast", "removeFirst", "removeLast",
            "getFirst", "getLast", "size", "isEmpty");
    private static final Set<String> BANNED_TYPES = Set.of(
            "java/util/ArrayList", "java/util/LinkedList", "java/util/ArrayDeque",
            "java/util/HashMap", "java/util/LinkedHashMap", "java/util/TreeMap",
            "java/util/HashSet", "java/util/LinkedHashSet", "java/util/TreeSet",
            "java/util/Vector", "java/util/Stack", "java/util/PriorityQueue", "java/util/Hashtable");

    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        return GradeMain.run(Project1BGradeTest.class,
                "Project 1B — LinkedListDeque61B 的实现");
    }

    @Test
    @Order(1)
    @Graded(points = 4)
    @DisplayName("类声明、类型参数、唯一的无参构造器和 main (4)")
    public void classShape() {
        Class<?> clazz = loadClass();
        if (!Modifier.isPublic(clazz.getModifiers()) || clazz.isInterface() || Modifier.isAbstract(clazz.getModifiers())) {
            fail("LinkedListDeque61B 必须是 public 的具体类。");
        }
        if (clazz.getTypeParameters().length != 1) {
            fail("类要写成 LinkedListDeque61B<T>，带一个类型参数。");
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
        List<Constructor<?>> constructors = new ArrayList<>();
        for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
            if (!constructor.isSynthetic()) {
                constructors.add(constructor);
            }
        }
        if (constructors.size() != 1 || constructors.get(0).getParameterCount() != 0) {
            fail("只能有一个无参构造器。规格不允许再写别的构造器。现在有 " + constructors.size() + " 个。");
        }
        if (!Modifier.isPublic(constructors.get(0).getModifiers())) {
            fail("无参构造器必须是 public。");
        }
        if (!hasMain(clazz)) {
            fail("需要 void main() 或 void main(String[] args)。不必是 public static。");
        }
        newDeque();
    }

    @Test
    @Order(2)
    @Graded(points = 6)
    @DisplayName("空 deque：toList 为空列表，sentinel 自己连成环 (6)")
    public void emptyDeque() {
        Deque61B<String> deque = newDeque();
        assertItems("空 deque", deque);
        assertTopology("空 deque", deque, List.of());
    }

    @Test
    @Order(3)
    @Graded(points = 8)
    @DisplayName("addFirst 插到最前面 (8)")
    public void addFirstOrder() {
        Deque61B<String> deque = newDeque();
        deque.addFirst("back");
        assertState("addFirst 一次", deque, "back");
        deque.addFirst("middle");
        assertState("addFirst 两次", deque, "middle", "back");
        deque.addFirst("front");
        assertState("addFirst 三次", deque, "front", "middle", "back");
        List<String> copy = deque.toList();
        deque.addFirst("newer");
        assertWithMessage("toList 返回后，deque 再 addFirst，之前那份列表不能跟着变")
                .that(copy).containsExactly("front", "middle", "back").inOrder();
        assertState("再次 addFirst", deque, "newer", "front", "middle", "back");
    }

    @Test
    @Order(4)
    @Graded(points = 8)
    @DisplayName("addLast 插到最后面 (8)")
    public void addLastOrder() {
        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        assertState("addLast 一次", deque, "a");
        deque.addLast("b");
        assertState("addLast 两次", deque, "a", "b");
        deque.addLast("a");
        assertState("重复元素", deque, "a", "b", "a");
    }

    @Test
    @Order(5)
    @Graded(points = 6)
    @DisplayName("addFirst 和 addLast 混用，toList 是独立副本 (6)")
    public void mixedAddsAndCopy() {
        Deque61B<String> deque = newDeque();
        deque.addLast("b");
        deque.addFirst("a");
        deque.addLast("c");
        deque.addFirst("z");
        assertState("混合插入", deque, "z", "a", "b", "c");

        List<String> first = deque.toList();
        if (first == null) {
            fail("toList() 返回了 null。");
        }
        deque.addLast("d");
        assertWithMessage("后来的 addLast 不能改掉已经返回的列表").that(first)
                .containsExactly("z", "a", "b", "c").inOrder();
        try {
            first.add("nope");
            assertWithMessage("改 toList 返回的列表，不能改掉 deque")
                    .that(deque.toList()).containsExactly("z", "a", "b", "c", "d").inOrder();
        } catch (UnsupportedOperationException ignored) {
            assertThat(deque.toList()).containsExactly("z", "a", "b", "c", "d").inOrder();
        }
        assertState("混合插入之后", deque, "z", "a", "b", "c", "d");
    }

    @Test
    @Order(6)
    @Graded(points = 6)
    @DisplayName("isEmpty：新建为 true，有元素为 false，删空后又为 true (6)")
    public void isEmptyTransitions() {
        Deque61B<String> deque = newDeque();
        assertWithMessage("新建的 deque 应该是空的").that(deque.isEmpty()).isTrue();
        deque.addLast("x");
        assertWithMessage("addLast 之后不应该是空的").that(deque.isEmpty()).isFalse();
        deque.addFirst("y");
        assertWithMessage("还有元素时 isEmpty 应该是 false").that(deque.isEmpty()).isFalse();
        deque.removeLast();
        deque.removeFirst();
        assertWithMessage("元素都删掉之后应该重新变成空的").that(deque.isEmpty()).isTrue();
        assertState("删空", deque);
    }

    @Test
    @Order(7)
    @Graded(points = 6)
    @DisplayName("size：空、插入、删空、对空 deque 删除 (6)")
    public void sizeTracksElements() {
        Deque61B<Integer> deque = newDeque();
        assertWithMessage("空 deque 的 size").that(deque.size()).isEqualTo(0);
        eq("空 deque 上 removeFirst", deque.removeFirst(), null);
        eq("空 deque 上 removeLast", deque.removeLast(), null);
        assertWithMessage("对空 deque 删除之后 size 仍要是 0，不能变成负数").that(deque.size()).isEqualTo(0);

        deque.addLast(1);
        deque.addLast(2);
        deque.addFirst(0);
        assertWithMessage("三次插入后的 size").that(deque.size()).isEqualTo(3);
        eq("removeFirst", deque.removeFirst(), 0);
        assertWithMessage("删掉一个之后的 size").that(deque.size()).isEqualTo(2);
        eq("removeLast", deque.removeLast(), 2);
        eq("removeFirst 最后一个", deque.removeFirst(), 1);
        assertWithMessage("全部删完的 size").that(deque.size()).isEqualTo(0);
        assertWithMessage("全部删完后 isEmpty").that(deque.isEmpty()).isTrue();
        assertState("size 测完", deque);
    }

    @Test
    @Order(8)
    @Graded(points = 8)
    @DisplayName("getFirst 和 getLast，空 deque 返回 null，并且不删除元素 (8)")
    public void getFirstAndLast() {
        Deque61B<String> empty = newDeque();
        eq("空 deque getFirst", empty.getFirst(), null);
        eq("空 deque getLast", empty.getLast(), null);
        assertWithMessage("getFirst(空) 之后 size").that(empty.size()).isEqualTo(0);

        Deque61B<String> deque = newDeque();
        deque.addLast("only");
        eq("只有一个元素时 getFirst", deque.getFirst(), "only");
        eq("只有一个元素时 getLast", deque.getLast(), "only");
        assertState("读完仍在", deque, "only");

        deque.addLast("tail");
        deque.addFirst("head");
        eq("getFirst", deque.getFirst(), "head");
        eq("getLast", deque.getLast(), "tail");
        eq("再读一次 getFirst，元素还在", deque.getFirst(), "head");
        assertState("get 不删除", deque, "head", "only", "tail");
    }

    @Test
    @Order(9)
    @Graded(points = 6)
    @DisplayName("get 用下标读取，不改 deque (6)")
    public void getValidIndexes() {
        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        for (int i = 0; i < 4; i++) {
            eq("get(" + i + ")", deque.get(i), List.of("a", "b", "c", "d").get(i));
        }
        eq("反复 get(2)", deque.get(2), "c");
        assertState("get 之后", deque, "a", "b", "c", "d");
    }

    @Test
    @Order(10)
    @Graded(points = 6)
    @DisplayName("get 越界：负数、size、很大的下标都返回 null (6)")
    public void getOutOfBounds() {
        Deque61B<String> empty = newDeque();
        eq("空 get(0)", empty.get(0), null);
        eq("空 get(-1)", empty.get(-1), null);
        eq("空 get(28723)", empty.get(28723), null);

        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        deque.addLast("b");
        eq("get(-1)", deque.get(-1), null);
        eq("get(Integer.MIN_VALUE)", deque.get(Integer.MIN_VALUE), null);
        eq("get(size)", deque.get(deque.size()), null);
        eq("get(size + 1)", deque.get(deque.size() + 1), null);
        eq("get(28723)", deque.get(28723), null);
        eq("get(Integer.MAX_VALUE)", deque.get(Integer.MAX_VALUE), null);
        assertState("越界 get 不能改内容", deque, "a", "b");
        assertWithMessage("越界 get 不能改 size").that(deque.size()).isEqualTo(2);
    }

    @Test
    @Order(11)
    @Graded(points = 8)
    @DisplayName("getRecursive 和 get 一样，包括空表和越界 (8)")
    public void getRecursiveMatches() {
        Deque61B<String> empty = newDeque();
        eq("空 getRecursive(0)", empty.getRecursive(0), null);
        eq("空 getRecursive(-1)", empty.getRecursive(-1), null);

        Deque61B<Integer> deque = newDeque();
        for (int i = 0; i < 32; i++) {
            deque.addLast(i * 10);
        }
        for (int i = 0; i < 32; i++) {
            eq("getRecursive(" + i + ")", deque.getRecursive(i), i * 10);
            eq("get(" + i + ") 作为对照", deque.get(i), i * 10);
        }
        eq("getRecursive(-1)", deque.getRecursive(-1), null);
        eq("getRecursive(32)", deque.getRecursive(32), null);
        eq("getRecursive(28723)", deque.getRecursive(28723), null);
        assertWithMessage("getRecursive 不能改 size").that(deque.size()).isEqualTo(32);
        assertWithMessage("getRecursive 之后第一个元素还在").that(deque.getFirst()).isEqualTo(0);
    }

    @Test
    @Order(12)
    @Graded(points = 8)
    @DisplayName("removeFirst：空表返回 null，否则按前面的顺序删 (8)")
    public void removeFirstOrder() {
        Deque61B<String> empty = newDeque();
        eq("空 removeFirst", empty.removeFirst(), null);
        assertState("空 removeFirst 之后", empty);

        Deque61B<String> one = newDeque();
        one.addFirst("solo");
        eq("删掉唯一的元素", one.removeFirst(), "solo");
        assertState("删成空", one);
        one.addLast("next");
        assertState("删空后再加", one, "next");

        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        eq("removeFirst", deque.removeFirst(), "a");
        assertState("删掉头", deque, "b", "c", "d");
        eq("再 removeFirst", deque.removeFirst(), "b");
        eq("再 removeFirst", deque.removeFirst(), "c");
        assertState("还剩一个", deque, "d");
        eq("getFirst 仍是 d", deque.getFirst(), "d");
        eq("getLast 仍是 d", deque.getLast(), "d");
    }

    @Test
    @Order(13)
    @Graded(points = 8)
    @DisplayName("removeLast：空表返回 null，否则从末尾删 (8)")
    public void removeLastOrder() {
        Deque61B<String> empty = newDeque();
        eq("空 removeLast", empty.removeLast(), null);
        assertWithMessage("空 removeLast 后的 size").that(empty.size()).isEqualTo(0);

        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        eq("removeLast", deque.removeLast(), "d");
        assertState("删掉尾", deque, "a", "b", "c");
        eq("再 removeLast", deque.removeLast(), "c");
        eq("再 removeLast", deque.removeLast(), "b");
        eq("最后一个", deque.removeLast(), "a");
        assertState("删空", deque);
        eq("已经空了再删", deque.removeLast(), null);
        deque.addFirst("z");
        assertState("删空后 addFirst", deque, "z");
    }

    @Test
    @Order(14)
    @Graded(points = 8)
    @DisplayName("删到剩一个、删空、再使用；丢掉的节点不能还连着 (8)")
    public void drainReuseAndStress() {
        Deque61B<String> deque = newDeque();
        deque.addLast("a");
        deque.addLast("b");
        deque.addLast("c");
        deque.addLast("d");
        deque.addLast("e");
        eq("removeLast 到剩 4 个", deque.removeLast(), "e");
        eq("removeFirst 到剩 3 个", deque.removeFirst(), "a");
        assertState("剩三个", deque, "b", "c", "d");
        eq("removeLast 到剩 2 个", deque.removeLast(), "d");
        assertState("剩两个", deque, "b", "c");
        eq("removeFirst 到剩 1 个", deque.removeFirst(), "b");
        assertState("剩一个", deque, "c");
        eq("这个元素既是头也是尾", deque.getFirst(), "c");
        eq("getLast", deque.getLast(), "c");
        eq("removeLast 删空", deque.removeLast(), "c");
        assertState("空了", deque);
        deque.addLast("n");
        deque.addFirst("m");
        assertState("空了之后重新加", deque, "m", "n");

        Deque61B<String> leak = newDeque();
        for (int i = 0; i < 30; i++) {
            leak.addLast("n" + i);
        }
        for (int i = 0; i < 29; i++) {
            eq("删掉 n" + i, leak.removeFirst(), "n" + i);
        }
        assertState("30 个删到剩 1 个", leak, "n29");

        stress();
    }

    @Test
    @Order(15)
    @Graded(points = 4)
    @DisplayName("常数时间、get 用循环、getRecursive 用递归、别处不能用 toList 或 java.util 的表 (4)")
    public void constantTimeAndRestrictions() {
        List<String> problems = Bytecode.problems(loadClass());
        if (!problems.isEmpty()) {
            fail(String.join("\n", problems));
        }
    }

    private static void stress() {
        Deque61B<String> deque = newDeque();
        ArrayList<String> mirror = new ArrayList<>();
        Random random = new Random(0x61B);
        for (int step = 0; step < 200; step++) {
            int op = random.nextInt(4);
            if (op >= 2 && mirror.isEmpty()) {
                if (random.nextBoolean()) {
                    eq("第 " + step + " 步对空 deque removeFirst", deque.removeFirst(), null);
                } else {
                    eq("第 " + step + " 步对空 deque removeLast", deque.removeLast(), null);
                }
            } else if (op == 0 || mirror.isEmpty()) {
                String value = "s" + step;
                if (random.nextBoolean()) {
                    deque.addFirst(value);
                    mirror.add(0, value);
                } else {
                    deque.addLast(value);
                    mirror.add(value);
                }
            } else if (op == 2) {
                eq("第 " + step + " 步 removeFirst", deque.removeFirst(), mirror.remove(0));
            } else {
                eq("第 " + step + " 步 removeLast", deque.removeLast(), mirror.remove(mirror.size() - 1));
            }
            if (!deque.toList().equals(mirror) || deque.size() != mirror.size()) {
                fail("第 " + step + " 步之后 deque 和期望不一致。\n期望 " + mirror + "\n实际 " + deque.toList()
                        + "\nsize=" + deque.size());
            }
        }
        assertState("随机操作结束", deque, mirror.toArray());
    }

    private static void assertState(String what, Deque61B<?> deque, Object... expected) {
        assertItems(what, deque, expected);
        assertTopology(what, deque, Arrays.asList(expected));
    }

    private static void assertItems(String what, Deque61B<?> deque, Object... expected) {
        List<?> actual = deque.toList();
        if (actual == null) {
            fail(what + ": toList() 返回了 null。空 deque 也要返回一个空列表。");
        }
        assertWithMessage(what + " 的 toList()").that(actual).containsExactlyElementsIn(Arrays.asList(expected)).inOrder();
    }

    private static void eq(String what, Object actual, Object expected) {
        if (expected == null) {
            assertWithMessage(what).that(actual).isNull();
        } else {
            assertWithMessage(what).that(actual).isEqualTo(expected);
        }
    }

    /** Classic {@code main(String[])} and the compact {@code void main()} are both fine. */
    private static boolean hasMain(Class<?> clazz) {
        for (Method method : clazz.getDeclaredMethods()) {
            if (!method.getName().equals("main") || method.getReturnType() != void.class) {
                continue;
            }
            Class<?>[] params = method.getParameterTypes();
            if (params.length == 0 || (params.length == 1 && params[0] == String[].class)) {
                return true;
            }
        }
        return false;
    }

    private static Class<?> loadClass() {
        try {
            return Class.forName("LinkedListDeque61B");
        } catch (ClassNotFoundException e) {
            fail("没有找到 LinkedListDeque61B。请在 proj1/src 创建 public class LinkedListDeque61B<T> implements Deque61B<T>。");
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> Deque61B<T> newDeque() {
        Class<?> clazz = loadClass();
        if (!Deque61B.class.isAssignableFrom(clazz)) {
            fail("LinkedListDeque61B 必须 implements Deque61B。");
        }
        try {
            Constructor<?> constructor = clazz.getDeclaredConstructor();
            constructor.setAccessible(true);
            return (Deque61B<T>) constructor.newInstance();
        } catch (java.lang.reflect.InvocationTargetException e) {
            Throwable cause = e.getCause() == null ? e : e.getCause();
            fail("new LinkedListDeque61B<>() 抛出了 " + cause);
            return null;
        } catch (NoSuchMethodException e) {
            fail("LinkedListDeque61B 需要一个无参构造器。");
            return null;
        } catch (ReflectiveOperationException e) {
            fail("没法调用无参构造器: " + e);
            return null;
        }
    }

    private static void assertTopology(String what, Object deque, List<?> expected) {
        try {
            Field sentinelField = findField(deque.getClass(), "sentinel");
            if (sentinelField == null) {
                fail(what + ": 需要一个名为 sentinel 的实例变量。空表用一个指向自己的哨兵节点表示。");
            }
            if (Modifier.isStatic(sentinelField.getModifiers())) {
                fail(what + ": sentinel 要是每个 deque 自己的实例变量，不能是 static。");
            }
            Object sentinel = read(sentinelField, deque);
            if (sentinel == null) {
                fail(what + ": sentinel 现在是 null。构造器里要创建哨兵，并让它的 next、prev 指向自己。");
            }
            Class<?> nodeType = sentinel.getClass();
            List<Field> links = linkFields(nodeType);
            if (links.size() != 2) {
                fail(what + ": 哨兵节点需要两个指向节点的字段（next 和 prev），构成双向链表。实际找到 "
                        + links.size() + " 个: " + names(links));
            }
            Field itemField = findItemField(sentinel, links, expected);
            List<Object> oneWay = walk(what, sentinel, links.get(0), itemField);
            List<Object> otherWay = walk(what, sentinel, links.get(1), itemField);
            if (!oneWay.equals(expected) && !otherWay.equals(expected)) {
                fail(what + ": 从 sentinel 绕一圈读到的元素，和 toList 应有的顺序不一致。\n期望 " + expected
                        + "\n沿 " + links.get(0).getName() + ": " + oneWay
                        + "\n沿 " + links.get(1).getName() + ": " + otherWay);
            }
            Field forward = oneWay.equals(expected) ? links.get(0) : links.get(1);
            Field backward = forward == links.get(0) ? links.get(1) : links.get(0);
            assertDoublyLinked(what, sentinel, forward, backward);
            int reachable = countNodes(deque, nodeType);
            int want = expected.size() + 1;
            if (reachable != want) {
                fail(what + ": 从 deque 还能碰到 " + reachable + " 个节点，应该是 " + want
                        + "（1 个哨兵 + " + expected.size() + " 个元素）。删掉的元素不能再被 deque 引用。");
            }
        } catch (RuntimeException e) {
            fail(what + ": 检查 sentinel 拓扑时出错: " + e);
        }
    }

    private static void assertDoublyLinked(String what, Object sentinel, Field forward, Field backward) {
        Object node = sentinel;
        int guard = 0;
        do {
            Object next = read(forward, node);
            Object prev = read(backward, node);
            if (next == null || prev == null) {
                fail(what + ": 链表里出现了 null。next 和 prev 都应该绕回 sentinel，而不是 null。");
            }
            if (read(backward, next) != node || read(forward, prev) != node) {
                fail(what + ": 节点的 next/prev 没有互相指向对方，还不是双向循环链表。");
            }
            node = next;
            guard++;
            if (guard > 100000) {
                fail(what + ": 沿 next 走了太久，没有回到 sentinel。");
            }
        } while (node != sentinel);
    }

    private static List<Object> walk(String what, Object sentinel, Field next, Field itemField) {
        Object node = read(next, sentinel);
        List<Object> items = new ArrayList<>();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        int guard = 0;
        while (node != sentinel) {
            if (node == null) {
                fail(what + ": " + next.getName() + " 走到了 null。循环链表应该走回 sentinel。");
            }
            if (!seen.add(node) || ++guard > 100000) {
                fail(what + ": " + next.getName() + " 形成了回不到 sentinel 的圈。");
            }
            items.add(itemField == null ? null : read(itemField, node));
            node = read(next, node);
        }
        return items;
    }

    private static Field findItemField(Object sentinel, List<Field> links, List<?> expected) {
        if (expected.isEmpty()) {
            return null;
        }
        Object sample = null;
        for (Field link : links) {
            Object next = read(link, sentinel);
            if (next != null && next != sentinel) {
                sample = next;
                break;
            }
        }
        if (sample == null) {
            fail("sentinel 没有连到任何元素，但 deque 里应该有 " + expected + "。");
        }
        Field match = null;
        for (Field field : instanceFields(sample.getClass())) {
            if (links.contains(field) || field.getType().isPrimitive() || field.getName().startsWith("this$")) {
                continue;
            }
            Object value = read(field, sample);
            if (expected.contains(value)) {
                match = field;
                break;
            }
        }
        if (match == null) {
            fail("在节点里找不到保存元素的字段。第一个元素应该是 " + expected.get(0) + "。");
        }
        return match;
    }

    private static List<Field> linkFields(Class<?> nodeType) {
        List<Field> links = new ArrayList<>();
        for (Field field : instanceFields(nodeType)) {
            if (field.getName().startsWith("this$") || field.getType().isPrimitive()) {
                continue;
            }
            if (field.getType() != Object.class && field.getType().isAssignableFrom(nodeType)) {
                links.add(field);
            }
        }
        if (links.size() > 2) {
            List<Field> named = new ArrayList<>();
            for (Field field : links) {
                String name = field.getName();
                if (name.equals("next") || name.equals("prev") || name.equals("previous") || name.equals("prior")) {
                    named.add(field);
                }
            }
            if (named.size() == 2) {
                return named;
            }
        }
        return links;
    }

    private static int countNodes(Object deque, Class<?> nodeType) {
        ArrayDeque<Object> queue = new ArrayDeque<>();
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        queue.add(deque);
        int nodes = 0;
        while (!queue.isEmpty()) {
            Object current = queue.remove();
            if (current == null || !seen.add(current)) {
                continue;
            }
            if (nodeType.isInstance(current)) {
                nodes++;
            }
            Class<?> type = current.getClass();
            if (type.isArray()) {
                if (!type.getComponentType().isPrimitive()) {
                    int length = Math.min(java.lang.reflect.Array.getLength(current), 100000);
                    for (int i = 0; i < length; i++) {
                        Object element = java.lang.reflect.Array.get(current, i);
                        if (element != null && (nodeType.isInstance(element) || element.getClass().isArray())) {
                            queue.add(element);
                        }
                    }
                }
                continue;
            }
            if (!(current == deque || nodeType.isInstance(current)
                    || type.getName().startsWith(deque.getClass().getName() + "$"))) {
                continue;
            }
            for (Field field : instanceFields(type)) {
                if (field.getType().isPrimitive()) {
                    continue;
                }
                Object value = read(field, current);
                if (value == null) {
                    continue;
                }
                Class<?> valueType = value.getClass();
                if (nodeType.isInstance(value) || value == deque || valueType.isArray()
                        || valueType.getName().startsWith(deque.getClass().getName())) {
                    queue.add(value);
                }
            }
        }
        return nodes;
    }

    private static Field findField(Class<?> type, String name) {
        for (Field field : instanceFields(type)) {
            if (field.getName().equals(name)) {
                return field;
            }
        }
        return null;
    }

    private static List<Field> instanceFields(Class<?> type) {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            for (Field field : current.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    fields.add(field);
                }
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

    private static String names(List<Field> fields) {
        List<String> names = new ArrayList<>();
        for (Field field : fields) {
            names.add(field.getName());
        }
        return names.toString();
    }

    /** Reads LinkedListDeque61B.class. The rules come from the Project 1B spec. */
    private static final class Bytecode {
        private final ClassNode klass;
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
                Map.entry("<init>", "()V"));
        private final Map<String, MethodNode> methods = new HashMap<>();
        private final Map<String, List<String>> edges = new HashMap<>();

        private Bytecode(ClassNode klass) {
            this.klass = klass;
            for (MethodNode method : klass.methods) {
                methods.put(key(method), method);
            }
            for (MethodNode method : klass.methods) {
                edges.put(key(method), callees(method));
            }
        }

        static List<String> problems(Class<?> clazz) {
            ClassNode node = read(clazz);
            if (node == null) {
                return List.of("读不到 LinkedListDeque61B.class。");
            }
            Bytecode code = new Bytecode(node);
            List<String> problems = new ArrayList<>();
            for (String name : CONSTANT_TIME) {
                if (code.roots(name).isEmpty()) {
                    problems.add(name + " 没有在 LinkedListDeque61B 里实现。");
                    continue;
                }
                if (code.reachesLoop(name)) {
                    problems.add(name + " 必须是常数时间，不能沿链表循环或递归。");
                } else if (code.reachesRecursion(name)) {
                    problems.add(name + " 必须是常数时间，不能递归。");
                }
            }
            if (code.roots("get").isEmpty()) {
                problems.add("找不到 get 的实现。");
            } else if (code.reaches("get", "getRecursive")) {
                problems.add("get 必须自己迭代，不能调用 getRecursive。");
            } else if (code.reachesRecursion("get")) {
                problems.add("get 必须用循环，不能写成递归。");
            } else if (!code.reachesLoop("get")) {
                problems.add("get 必须用迭代。在 get（或它调用的私有辅助方法）里应该有一个循环。");
            }
            if (code.roots("getRecursive").isEmpty()) {
                problems.add("找不到 getRecursive 的实现。");
            } else if (!code.reachesRecursion("getRecursive")) {
                problems.add("getRecursive 必须递归。自己调用自己，或者调用一个会递归的私有辅助方法。");
            }
            Set<String> outsideToList = code.reachableFrom(List.of(
                    "addFirst", "addLast", "removeFirst", "removeLast", "get", "getRecursive",
                    "getFirst", "getLast", "size", "isEmpty", "main", "<init>"));
            for (String methodKey : outsideToList) {
                MethodNode method = code.methods.get(methodKey);
                if (method == null) {
                    continue;
                }
                if (method.name.equals("toList")) {
                    problems.add("除了 toList 自己，其他方法不能调用 toList。");
                    break;
                }
                String banned = bannedUse(method, false);
                if (banned != null) {
                    problems.add(pretty(method) + " 用了 " + banned
                            + "。实现里不能用 java.util 的数据结构；只有 toList 可以 new ArrayList。");
                }
            }
            for (String methodKey : code.reachable("toList")) {
                MethodNode method = code.methods.get(methodKey);
                if (method == null) {
                    continue;
                }
                String banned = bannedUse(method, true);
                if (banned != null) {
                    problems.add("toList 只允许使用 ArrayList，不能用 " + banned + "。");
                }
            }
            return problems;
        }

        private static ClassNode read(Class<?> clazz) {
            String resource = clazz.getSimpleName() + ".class";
            try (InputStream in = clazz.getResourceAsStream(resource)) {
                if (in == null) {
                    return null;
                }
                ClassReader reader = new ClassReader(in);
                ClassNode node = new ClassNode();
                reader.accept(node, 0);
                return node;
            } catch (Exception e) {
                return null;
            }
        }

        private List<String> callees(MethodNode method) {
            List<String> out = new ArrayList<>();
            if (method.instructions == null) {
                return out;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (!(insn instanceof MethodInsnNode call)) {
                    continue;
                }
                if (call.name.equals("<init>") || call.name.equals("<clinit>")) {
                    continue;
                }
                String target = call.name + call.desc;
                boolean own = call.owner.equals(klass.name) || call.owner.equals("Deque61B");
                if (own && methods.containsKey(target)) {
                    out.add(target);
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
            for (String root : rootKeys(name)) {
                if (cycle(root, stack, seen)) {
                    return true;
                }
            }
            return false;
        }

        private boolean reaches(String from, String toName) {
            for (String methodKey : reachable(from)) {
                MethodNode method = methods.get(methodKey);
                if (method != null && method.name.equals(toName)) {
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
            return reachableFrom(List.of(name));
        }

        private Set<String> reachableFrom(List<String> names) {
            ArrayDeque<String> queue = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            for (String name : names) {
                queue.addAll(rootKeys(name));
            }
            while (!queue.isEmpty()) {
                String key = queue.remove();
                if (!seen.add(key)) {
                    continue;
                }
                for (String next : edges.getOrDefault(key, List.of())) {
                    queue.add(next);
                }
            }
            return seen;
        }

        private List<MethodNode> roots(String name) {
            String descriptor = DESC.get(name);
            List<MethodNode> all = new ArrayList<>();
            List<MethodNode> real = new ArrayList<>();
            for (MethodNode method : klass.methods) {
                if (!method.name.equals(name)) {
                    continue;
                }
                if (name.equals("main")) {
                    if (!method.desc.equals("()V") && !method.desc.equals("([Ljava/lang/String;)V")) {
                        continue;
                    }
                } else if (descriptor != null && !method.desc.equals(descriptor)) {
                    continue;
                }
                all.add(method);
                boolean bridge = (method.access & Opcodes.ACC_BRIDGE) != 0;
                boolean synthetic = (method.access & Opcodes.ACC_SYNTHETIC) != 0;
                if (!bridge && !synthetic) {
                    real.add(method);
                }
            }
            return real.isEmpty() ? all : real;
        }

        private List<String> rootKeys(String name) {
            List<String> keys = new ArrayList<>();
            for (MethodNode method : roots(name)) {
                keys.add(key(method));
            }
            return keys;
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
                    if (backward(index, table.dflt, position)) {
                        return true;
                    }
                    for (LabelNode label : table.labels) {
                        if (backward(index, label, position)) {
                            return true;
                        }
                    }
                } else if (insn instanceof LookupSwitchInsnNode lookup) {
                    if (backward(index, lookup.dflt, position)) {
                        return true;
                    }
                    for (LabelNode label : lookup.labels) {
                        if (backward(index, label, position)) {
                            return true;
                        }
                    }
                }
                position++;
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

        private static String key(MethodNode method) {
            return method.name + method.desc;
        }

        private static String pretty(MethodNode method) {
            return method.name + method.desc;
        }
    }
}
