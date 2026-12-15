import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lab 6 本地评分，满分 100。
 *
 * <p>对照规格检查 {@code UnionFind}：一开始各自成组、非法下标、
 * 按大小合并、平局时把 v1 的根接到 v2 的根、{@code sizeOf}、{@code connected}，
 * 以及 {@code find} 和 {@code union} 里的路径压缩。
 *
 * <p>规格：https://fa26.datastructur.es/labs/lab06/
 *
 * <p>在 IntelliJ 里打开 {@code lab06}，运行 {@code Lab6GradeTest}。
 */
public class Lab6GradeTest {
    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        System.out.println("规格: https://fa26.datastructur.es/labs/lab06/");
        return GradeMain.run(Lab6GradeTest.class, "Lab 6 — Disjoint Sets");
    }

    @Test
    @Order(1)
    @Graded(points = 6)
    @DisplayName("一开始每个元素单独成组 (6)")
    public void initialState() {
        Trace sets = new Trace(4);
        for (int i = 0; i < 4; i++) {
            sets.expectParent(i, -1, "一开始每个元素单独成组。parent(" + i + ") 应该是 -1。");
            sets.expectSize(i, 1, "这一组只有它自己，sizeOf(" + i + ") 应该是 1。");
            sets.expectFind(i, i, "find(" + i + ") 应该返回它自己。");
        }
        for (int i = 0; i < 4; i++) {
            for (int j = i + 1; j < 4; j++) {
                sets.expectConnected(i, j, false, i + " 和 " + j + " 还没有 union，不应该连通。");
            }
        }

        Trace single = new Trace(1);
        single.expectParent(0, -1, "N 是 1 时，parent(0) 也是 -1。");
        single.expectSize(0, 1, "N 是 1 时，sizeOf(0) 是 1。");
        single.expectFind(0, 0, "N 是 1 时，find(0) 返回 0。");
        single.expectConnected(0, 0, true, "一个元素和自己连通。");
    }

    @Test
    @Order(2)
    @Graded(points = 4)
    @DisplayName("find 和 union 遇到非法下标要抛 IllegalArgumentException (4)")
    public void findAndUnionRejectBadIndexes() {
        UnionFind sets = newSet(4);
        List<String> problems = new ArrayList<>();
        checkThrows(problems, "find(-1)", () -> sets.find(-1));
        checkThrows(problems, "find(4)", () -> sets.find(4));
        checkThrows(problems, "find(10)", () -> sets.find(10));
        checkThrows(problems, "union(-1, 0)", () -> sets.union(-1, 0));
        checkThrows(problems, "union(0, -1)", () -> sets.union(0, -1));
        checkThrows(problems, "union(0, 4)", () -> sets.union(0, 4));
        checkThrows(problems, "union(4, 0)", () -> sets.union(4, 0));
        checkThrows(problems, "union(1, 10)", () -> sets.union(1, 10));
        if (!problems.isEmpty()) {
            throw new AssertionError("N = 4 时，合法下标只有 0 到 3。\n" + String.join("\n", problems));
        }
    }

    @Test
    @Order(3)
    @Graded(points = 2)
    @DisplayName("parent、sizeOf、connected 遇到非法下标也要抛 IllegalArgumentException (2)")
    public void otherMethodsRejectBadIndexes() {
        UnionFind sets = newSet(4);
        List<String> problems = new ArrayList<>();
        checkThrows(problems, "parent(-1)", () -> sets.parent(-1));
        checkThrows(problems, "parent(4)", () -> sets.parent(4));
        checkThrows(problems, "sizeOf(-1)", () -> sets.sizeOf(-1));
        checkThrows(problems, "sizeOf(4)", () -> sets.sizeOf(4));
        checkThrows(problems, "connected(-1, 0)", () -> sets.connected(-1, 0));
        checkThrows(problems, "connected(0, 4)", () -> sets.connected(0, 4));
        checkThrows(problems, "connected(-1, -1)", () -> sets.connected(-1, -1));
        if (!problems.isEmpty()) {
            throw new AssertionError("parent、sizeOf、connected 也要检查下标。\n" + String.join("\n", problems));
        }
    }

    @Test
    @Order(4)
    @Graded(points = 6)
    @DisplayName("一样大时，v1 的根接到 v2 的根 (6)")
    public void tieConnectsFirstRootToSecond() {
        Trace sets = new Trace(4);
        sets.union(0, 1);
        sets.expectParent(0, 1, "两组一样大时，把 v1 的根接到 v2 的根。union(0, 1) 之后 0 的 parent 是 1。");
        sets.expectParent(1, -2, "1 是根。根的 parent 写成这一组大小的相反数，现在是 -2。");
        sets.expectParent(2, -1, "2 还没参与 union，parent 仍是 -1。");
        sets.expectFind(0, 1, "0 的根是 1。");

        sets.union(2, 3);
        sets.expectParent(2, 3, "union(2, 3) 同样把 2 接到 3。");
        sets.expectParent(3, -2, "3 这一组的大小是 2。");

        sets.union(0, 2);
        sets.expectParent(1, 3, "两组都有 2 个元素，把 v1 的根 1 接到 v2 的根 3。");
        sets.expectParent(3, -4, "合并后的大小是 4，写在新根 3 上。");
        sets.expectParent(0, 1, "union 连接的是两个根。0 在 find 时已经指向 1，不要把它改挂到 3。");
        sets.expectFind(0, 3, "从 0 沿着 parent 能走到根 3。");
        sets.expectSize(2, 4, "2 所在的组有 4 个元素。");
    }

    @Test
    @Order(5)
    @Graded(points = 8)
    @DisplayName("按大小合并，较小的组接到较大的组下面 (8)")
    public void smallerSetJoinsLargerSet() {
        Trace sets = new Trace(6);
        sets.union(0, 1);
        sets.union(2, 3);
        sets.union(1, 3);
        sets.union(0, 4);
        sets.expectParent(4, 3, "union(0, 4) 时，0 这组有 4 个元素，根是 3；4 自己一组。把小的接到大的下面，4 的 parent 是 3。");
        sets.expectParent(3, -5, "合并后这一组有 5 个元素，写在根 3 上。");
        sets.expectParent(5, -1, "5 还是单独一组，parent 是 -1。");
        sets.expectFind(0, 3, "0 的根仍然是 3。");
        sets.expectFind(4, 3, "4 的根是 3。");
        sets.expectSize(0, 5, "这一组现在有 0、1、2、3、4，大小是 5。");
        sets.expectSize(5, 1, "5 还没被 union 进去。");

        sets.union(5, 0);
        sets.expectParent(5, 3, "union(5, 0) 时 5 只有 1 个元素，另一组有 5 个。5 接到根 3 下面。");
        sets.expectParent(3, -6, "六个元素都在根 3 上，parent(3) 是 -6。");
        sets.expectFind(0, 3, "较大的根 3 不要接到 5 下面。");
        sets.expectFind(5, 3, "5 的根是 3。");
        sets.expectSize(5, 6, "sizeOf(5) 是 6。");
    }

    @Test
    @Order(6)
    @Graded(points = 6)
    @DisplayName("sizeOf 返回整组的大小 (6)")
    public void sizeCoversWholeSet() {
        Trace sets = new Trace(5);
        sets.union(0, 1);
        sets.expectSize(0, 2, "0 和 1 连在一起之后，组里任何一个元素的 sizeOf 都是 2。");
        sets.expectSize(1, 2, "根的 sizeOf 也是 2。");
        sets.union(2, 3);
        sets.union(1, 3);
        sets.expectSize(0, 4, "0、1、2、3 在一组里。sizeOf 要先找到根，再把根上的负数取反。");
        sets.expectSize(2, 4, "2 不是这次 union 的根，sizeOf(2) 也是 4。");
        sets.expectSize(3, 4, "这一组里每个元素都返回同一个大小。");
        sets.expectSize(4, 1, "4 还是单独一组。");
    }

    @Test
    @Order(7)
    @Graded(points = 6)
    @DisplayName("connected 比较的是根 (6)")
    public void connectedUsesRoots() {
        Trace sets = new Trace(5);
        sets.union(0, 1);
        sets.expectConnected(0, 1, true, "刚 union(0, 1)，0 和 1 在同一组。");
        sets.expectConnected(1, 0, true, "connected(1, 0) 和 connected(0, 1) 一样。");
        sets.expectConnected(0, 0, true, "元素和自己连通。");
        sets.expectConnected(0, 2, false, "2 还没有 union。");

        sets.union(2, 3);
        sets.union(0, 2);
        sets.expectConnected(0, 2, true, "0 经过 1 连到根，2 连到同一个根。connected 比的是根，不是 parent 数组里相邻的那一格。");
        sets.expectConnected(1, 3, true, "1 和 3 也在同一组。");
        sets.expectConnected(0, 4, false, "4 还是单独一组。");
        sets.expectConnected(2, 2, true, "2 和自己连通。");
    }

    @Test
    @Order(8)
    @Graded(points = 6)
    @DisplayName("和自己 union、或 union 已经连通的元素，不改变集合 (6)")
    public void unionOfSameSetKeepsSize() {
        Trace alone = new Trace(4);
        alone.union(1, 1);
        for (int i = 0; i < 4; i++) {
            alone.expectParent(i, -1, "union(1, 1) 之后，每个元素仍然单独成组，parent(" + i + ") 仍是 -1。");
            alone.expectSize(i, 1, "sizeOf(" + i + ") 仍是 1。");
            alone.expectFind(i, i, "find(" + i + ") 仍是它自己。");
        }

        Trace sets = new Trace(4);
        sets.union(0, 1);
        sets.union(0, 1);
        sets.union(1, 0);
        sets.union(1, 1);
        sets.expectParent(1, -2, "0 和 1 已经连通。再 union 几次，大小仍然是 2，根仍然是 1。");
        sets.expectParent(0, 1, "0 的 parent 仍然是 1。");
        sets.expectSize(0, 2, "重复 union 不要把大小加成 4 或更大。");
        sets.expectSize(1, 2, "根上的大小也还是 2。");
        sets.expectFind(0, 1, "根仍然是 1。");
        sets.expectParent(2, -1, "2 没有参与这些 union。");
    }

    @Test
    @Order(9)
    @Graded(points = 8)
    @DisplayName("连续 union 之后根要正确 (8)")
    public void basicUnionSequence() {
        Trace sets = new Trace(10);
        sets.union(0, 1);
        sets.expectFind(0, 1, "union(0, 1) 之后根是 1。这串调用和 tests/UnionFindTest 的 Basic union test 一样。");
        sets.union(2, 3);
        sets.expectFind(2, 3, "union(2, 3) 之后根是 3。");
        sets.union(0, 2);
        sets.expectFind(1, 3, "两组都是 2 个元素，v1 的根 1 接到 v2 的根 3。");

        sets.union(4, 5);
        sets.union(6, 7);
        sets.union(8, 9);
        sets.union(4, 8);
        sets.union(4, 6);
        sets.expectFind(5, 9, "union(4, 8) 之后 {4, 5, 8, 9} 的根是 9，有 4 个元素。union(4, 6) 时另一组只有 2 个，接到 9 下面。");
        sets.expectFind(7, 9, "7 的根也是 9。");
        sets.expectFind(8, 9, "8 的根是 9。");

        sets.union(9, 2);
        sets.expectFind(3, 9, "9 这组有 6 个元素，3 这组有 4 个。小的接到 9 下面。");
        sets.expectFind(0, 9, "0 的根也是 9。");
        sets.expectSize(9, 10, "0 到 9 都在同一组，大小是 10。");
    }

    @Test
    @Order(10)
    @Graded(points = 8)
    @DisplayName("find 把走过的路径全部压到根上 (8)")
    public void findCompressesWholePath() {
        Trace sets = deepEight();
        sets.expectFind(0, 3, "find(0) 的根是 3。这串调用和 tests/UnionFindTest 的 Path compression test 一样。");
        sets.expectParent(0, 3, "路径是 0 → 1 → 3，0 要直接连到 3。");
        sets.expectParent(1, 3, "1 在这条路径上，也要直接连到 3。");
        sets.expectParent(4, 5, "还没 find(4)，4 的 parent 仍是 5。");

        sets.expectFind(4, 3, "find(4) 的根也是 3。");
        sets.expectFind(6, 3, "find(6) 的根也是 3。");
        sets.expectParents(new int[] {3, 3, 3, -8, 3, 3, 3, 3},
                "三次 find 之后，除了根 3，每个 parent 都是 3。根上仍是 -8。");
        sets.expectSize(3, 8, "路径压缩不改变这一组的大小。");
    }

    @Test
    @Order(11)
    @Graded(points = 8)
    @DisplayName("不在这条路径上的元素不要改 parent (8)")
    public void compressionTouchesOnlyThePath() {
        Trace sets = deepEight();
        sets.expectFind(4, 3, "find(4) 走过 4 → 5 → 7 → 3，返回根 3。");
        sets.expectParent(4, 3, "4 要直接连到根 3。");
        sets.expectParent(5, 3, "5 在这条路径上，也要直接连到 3。路径压缩不只改 find 的那个元素。");
        sets.expectParent(7, 3, "7 也在这条路径上，要直接连到 3。");
        sets.expectParent(6, 7, "6 不在 find(4) 走过的路径上，parent(6) 仍是 7。");
        sets.expectParent(0, 1, "0 不在这条路径上，parent(0) 仍是 1。");
        sets.expectParent(1, 3, "1 本来就连着 3。");
        sets.expectParent(2, 3, "2 本来就连着 3。");
        sets.expectParent(3, -8, "根 3 上的负数是整组的大小。压缩路径不会改大小。");
        sets.expectSize(6, 8, "6 的 parent 还是 7，但 7 已经连到根 3。sizeOf 要沿着 parent 找到根，再看大小。");
    }

    @Test
    @Order(12)
    @Graded(points = 8)
    @DisplayName("union 里的 find 也会压缩路径 (8)")
    public void unionCompressesPaths() {
        Trace sets = joinedEight();
        sets.expectParent(0, 3, "union(0, 4) 时 find(0) 把 0 压到当时的根 3，然后才把根 3 接到根 7。0 的 parent 是 3，不是 7。");
        sets.expectParent(1, 3, "1 在 union(0, 2) 时接到了 3，find(0) 之后仍然指向 3。");
        sets.expectParent(2, 3, "2 在 union(0, 2) 时已经指向 3。这次 find 没有经过 2。");
        sets.expectParent(3, 7, "两组一样大，v1 的根 3 接到 v2 的根 7。这串调用和 tests/UnionFindTest 的 Union path compression test 一样。");
        sets.expectParent(4, 7, "find(4) 把 4 压到当时的根 7。");
        sets.expectParent(5, 7, "5 在 find(4) 的路径上，也压到 7。");
        sets.expectParent(6, 7, "6 本来就指向 7。");
        sets.expectParent(7, -8, "根是 7，八个元素，parent(7) 是 -8。");

        sets.union(0, 4);
        sets.expectParent(0, 7, "已经连通后再 union(0, 4)。根和大小不变，但 find(0) 会把路径 0 → 3 → 7 压平，parent(0) 变成 7。");
        sets.expectParent(1, 3, "1 不在这条路径上，parent 仍是 3。");
        sets.expectParent(7, -8, "大小仍然是 8。");

        sets.union(1, 5);
        sets.expectParent(1, 7, "find(1) 走过 1 → 3 → 7，1 和 3 都改成指向 7。");

        sets.union(2, 6);
        sets.expectParent(2, 7, "find(2) 走过 2 → 3 → 7，2 改成指向 7。");
        sets.expectParent(7, -8, "这些 union 的两边本来就连通，根仍然是 7。");
        sets.expectSize(7, 8, "大小仍然是 8。");
    }

    @Test
    @Order(13)
    @Graded(points = 6)
    @DisplayName("union 自己也会压缩路径，但大小不变 (6)")
    public void unionWithSelfStillCompresses() {
        Trace sets = joinedEight();
        sets.union(0, 0);
        sets.expectParent(0, 7, "union(0, 0) 也要先 find。路径是 0 → 3 → 7，所以 0 直接连到 7。");
        sets.expectParent(3, 7, "3 在这条路径上，也改成指向 7。");
        sets.expectParent(1, 3, "1 不在这条路径上，parent(1) 仍是 3。");
        sets.expectParent(7, -8, "和自己 union 不要改根，也不要改大小。");
        sets.expectSize(0, 8, "sizeOf(0) 仍然是 8。");
        sets.expectFind(1, 7, "1 的根仍然是 7。");
    }

    @Test
    @Order(14)
    @Graded(points = 6)
    @DisplayName("多组并存，再按大小合并 (6)")
    public void severalComponentsThenWeightedUnion() {
        Trace sets = new Trace(9);
        sets.union(0, 1);
        sets.union(3, 2);
        sets.union(5, 4);
        sets.union(1, 2);
        sets.union(6, 7);
        sets.union(7, 8);
        sets.expectConnected(0, 3, true, "0、1、2、3 在同一组。");
        sets.expectConnected(0, 5, false, "4 和 5 是另一组。");
        sets.expectConnected(6, 8, true, "union(7, 8) 时 7 这组更大，8 接到 7 下面。");
        sets.expectConnected(8, 4, false, "8 还没有和 4 合并。");
        sets.expectFind(0, 2, "union(3, 2) 和 union(1, 2) 都把另一边接到 2，这组的根是 2。");
        sets.expectFind(5, 4, "union(5, 4) 之后根是 4。");
        sets.expectFind(8, 7, "6、7、8 的根是 7。");
        sets.expectSize(0, 4, "0 这组有 4 个元素。");
        sets.expectSize(5, 2, "4 和 5 这一组大小是 2。");
        sets.expectSize(8, 3, "6、7、8 这一组大小是 3。");

        sets.union(8, 5);
        sets.expectFind(8, 7, "union(8, 5) 时 8 这组有 3 个，5 这组有 2 个。小的接到大的下面，根仍然是 7。");
        sets.expectFind(5, 7, "5 的根变成 7。");
        sets.expectFind(0, 2, "0 那组还没有参与这次 union，根仍然是 2。");
        sets.expectSize(6, 5, "7 这组现在有 5 个元素。");
        sets.expectConnected(0, 8, false, "两组还没合并。");

        sets.union(2, 6);
        sets.expectFind(0, 7, "union(2, 6) 时 2 这组有 4 个，6 这组有 5 个。根变成 7。");
        sets.expectSize(4, 9, "9 个元素都在同一组。");
        sets.expectConnected(0, 5, true, "合并之后 0 和 5 连通。");
        sets.expectConnected(3, 8, true, "3 和 8 也连通。");
    }

    @Test
    @Order(15)
    @Graded(points = 6)
    @DisplayName("更长的一串 union 和 find 之后，parent 数组正确 (6)")
    public void longerParentArray() {
        Trace sets = new Trace(10);
        sets.union(0, 1);
        sets.union(2, 3);
        sets.union(4, 5);
        sets.union(6, 7);
        sets.union(8, 9);
        sets.union(0, 2);
        sets.union(4, 6);
        sets.expectParents(new int[] {1, 3, 3, -4, 5, 7, 7, -4, 9, -2},
                "先两两合并，再把大小相同的组合并。等大时 v1 的根接到 v2 的根。8 和 9 还是单独的一组。");

        sets.union(0, 4);
        sets.expectParents(new int[] {3, 3, 3, 7, 7, 7, 7, -8, 9, -2},
                "两边都是 4 个元素，v1 的根 3 接到 v2 的根 7。find(0) 把 0 和 1 压到 3，find(4) 把 4 和 5 压到 7。");

        sets.union(8, 0);
        sets.expectParents(new int[] {7, 3, 3, 7, 7, 7, 7, -10, 9, 7},
                "8 这组有 2 个，0 这组有 8 个，所以 9 接到 7 下面。find(0) 走过 0 → 3 → 7，1 不在这条路径上，parent(1) 仍是 3。find(8) 把 8 压到 9。");

        sets.expectFind(1, 7, "find(1) 沿着 1 → 3 → 7 走到根。");
        sets.expectParents(new int[] {7, 7, 3, 7, 7, 7, 7, -10, 9, 7},
                "1 和 3 在这条路径上，都改成直接连向 7。2 的 parent 仍是 3，8 的 parent 仍是 9。");

        sets.expectFind(2, 7, "find(2) 沿着 2 → 3 → 7 走到根。");
        sets.expectParents(new int[] {7, 7, 7, 7, 7, 7, 7, -10, 9, 7},
                "2 也改成直接连向 7。8 和 9 还没被这次 find 碰到。");

        sets.expectFind(8, 7, "find(8) 沿着 8 → 9 → 7 走到根。");
        sets.expectParents(new int[] {7, 7, 7, 7, 7, 7, 7, -10, 7, 7},
                "8 和 9 都改成直接连向 7。大小仍是 10。");
        sets.expectSize(0, 10, "十个元素都在根 7 上。");
    }

    @Test
    @Order(16)
    @Graded(points = 6)
    @DisplayName("合并过程中的中间 parent，以及最后全部连通 (6)")
    public void completeSequence() {
        Trace sets = new Trace(5);
        sets.union(0, 1);
        sets.expectFind(1, 1, "union(0, 1) 之后根是 1。这串调用和 tests/UnionFindTest 的 complete test 一样。");
        sets.expectFind(0, 1, "0 的根是 1。");
        sets.expectSize(1, 2, "这一组有 2 个元素。");
        sets.expectSize(0, 2, "sizeOf(0) 也是 2。");
        sets.expectConnected(0, 1, true, "0 和 1 已经连通。");
        sets.expectConnected(0, 2, false, "2 还没 union。");

        sets.union(3, 2);
        sets.expectFind(2, 2, "union(3, 2) 把 3 接到 2，根是 2。");
        sets.expectFind(3, 2, "3 的根是 2。");
        sets.expectSize(2, 2, "这一组大小是 2。");
        sets.expectSize(3, 2, "sizeOf(3) 也是 2。");
        sets.expectConnected(0, 1, true, "原来的一组还在。");
        sets.expectConnected(3, 2, true, "3 和 2 连通。");
        sets.expectConnected(0, 2, false, "两组还没有合并。");

        sets.union(2, 1);
        sets.expectParent(3, 2, "union(2, 1) 连接的是根 2 和根 1。3 不在这次 find 走过的路径上，parent(3) 还是 2。");
        sets.expectFind(3, 1, "find(3) 会走到根 1。");
        sets.expectParent(3, 1, "find(3) 之后，路径 3 → 2 → 1 被压平，parent(3) 变成 1。");
        sets.expectParent(2, 1, "2 接到了 1 上。");
        sets.expectFind(2, 1, "2 的根是 1。");
        sets.expectSize(2, 4, "0、1、2、3 在一组，大小是 4。");
        sets.expectSize(1, 4, "根上的大小是 4。");
        sets.expectSize(0, 4, "sizeOf(0) 也是 4。");
        sets.expectSize(3, 4, "sizeOf(3) 也是 4。");
        sets.expectConnected(0, 1, true, "0 和 1 连通。");
        sets.expectConnected(3, 2, true, "3 和 2 连通。");
        sets.expectConnected(0, 2, true, "两组合并之后 0 和 2 连通。");

        sets.union(0, 4);
        sets.union(4, 0);
        sets.expectFind(0, 1, "4 只有 1 个元素，接到较大的根 1 上。再 union(4, 0) 时已经连通，根不变。");
        sets.expectFind(4, 1, "4 的根是 1。");
        sets.expectFind(3, 1, "3 的根还是 1。");
        sets.expectSize(2, 5, "五个元素都在一组里。");
        sets.expectSize(4, 5, "sizeOf(4) 也是 5。");
        for (int i = 0; i < 5; i++) {
            for (int j = i; j < 5; j++) {
                sets.expectConnected(i, j, true, "全部合并之后，" + i + " 和 " + j + " 应该连通。");
            }
        }
    }

    private static Trace deepEight() {
        Trace sets = new Trace(8);
        sets.union(0, 1);
        sets.union(2, 3);
        sets.union(4, 5);
        sets.union(6, 7);
        sets.union(0, 2);
        sets.union(5, 7);
        sets.union(7, 3);
        return sets;
    }

    private static Trace joinedEight() {
        Trace sets = new Trace(8);
        sets.union(0, 1);
        sets.union(2, 3);
        sets.union(0, 2);
        sets.union(4, 5);
        sets.union(6, 7);
        sets.union(4, 6);
        sets.union(0, 4);
        return sets;
    }

    private static UnionFind newSet(int n) {
        try {
            return new UnionFind(n);
        } catch (RuntimeException e) {
            throw new AssertionError("new UnionFind(" + n + ") 抛了 " + describe(e)
                    + "。这里的 N 是元素个数，合法下标是 0 到 N - 1。");
        }
    }

    private static void checkThrows(List<String> problems, String call, Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        } catch (RuntimeException e) {
            problems.add(call + " 应该抛 IllegalArgumentException，实际抛了 " + describe(e) + "。");
            return;
        }
        problems.add(call + " 没有抛异常。");
    }

    private static String describe(Throwable error) {
        String type = error.getClass().getSimpleName();
        if (error.getMessage() == null || error.getMessage().isBlank()) {
            return type;
        }
        return type + ": " + error.getMessage();
    }

    private static String describeParent(int value) {
        if (value < 0) {
            return value + "（根，大小是 " + (-value) + "）";
        }
        return Integer.toString(value);
    }

    private static final class Trace {
        private final UnionFind sets;
        private final StringBuilder log = new StringBuilder();

        Trace(int n) {
            sets = newSet(n);
            log.append("new UnionFind(").append(n).append(")\n");
        }

        void union(int left, int right) {
            log.append("union(").append(left).append(", ").append(right).append(")\n");
            try {
                sets.union(left, right);
            } catch (RuntimeException e) {
                throw new AssertionError(done("union(" + left + ", " + right + ") 抛了 " + describe(e) + "。这两个下标合法。"));
            }
        }

        void expectFind(int item, int expected, String why) {
            int actual = find(item);
            if (actual != expected) {
                throw new AssertionError(done(why + "\nfind(" + item + ") 应该返回 " + expected + "，实际是 " + actual + "。"));
            }
        }

        void expectParent(int item, int expected, String why) {
            int actual = parent(item);
            if (actual != expected) {
                throw new AssertionError(done(why + "\nparent(" + item + ") 应该是 " + describeParent(expected)
                        + "，实际是 " + actual + "。"));
            }
        }

        void expectParents(int[] expected, String why) {
            for (int item = 0; item < expected.length; item++) {
                int actual = parent(item);
                if (actual != expected[item]) {
                    throw new AssertionError(done(why
                            + "\nparent(" + item + ") 应该是 " + describeParent(expected[item])
                            + "，实际是 " + actual + "。"
                            + "\n整个 parent 数组应该是 " + Arrays.toString(expected) + "。"));
                }
            }
        }

        void expectSize(int item, int expected, String why) {
            log.append("sizeOf(").append(item).append(")\n");
            int actual;
            try {
                actual = sets.sizeOf(item);
            } catch (RuntimeException e) {
                throw new AssertionError(done("sizeOf(" + item + ") 抛了 " + describe(e) + "。这个下标合法。"));
            }
            if (actual != expected) {
                throw new AssertionError(done(why + "\nsizeOf(" + item + ") 应该返回 " + expected + "，实际是 " + actual + "。"));
            }
        }

        void expectConnected(int left, int right, boolean expected, String why) {
            log.append("connected(").append(left).append(", ").append(right).append(")\n");
            boolean actual;
            try {
                actual = sets.connected(left, right);
            } catch (RuntimeException e) {
                throw new AssertionError(done("connected(" + left + ", " + right + ") 抛了 " + describe(e) + "。这两个下标合法。"));
            }
            if (actual != expected) {
                throw new AssertionError(done(why + "\nconnected(" + left + ", " + right + ") 应该是 "
                        + expected + "，实际是 " + actual + "。"));
            }
        }

        private int find(int item) {
            log.append("find(").append(item).append(")\n");
            try {
                return sets.find(item);
            } catch (RuntimeException e) {
                throw new AssertionError(done("find(" + item + ") 抛了 " + describe(e) + "。这个下标合法。"));
            }
        }

        private int parent(int item) {
            try {
                return sets.parent(item);
            } catch (RuntimeException e) {
                throw new AssertionError(done("parent(" + item + ") 抛了 " + describe(e) + "。这个下标合法。"));
            }
        }

        private String done(String message) {
            return message + "\n调用顺序：\n" + log.toString().stripTrailing();
        }
    }
}
