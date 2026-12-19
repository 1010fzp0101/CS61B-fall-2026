import edu.princeton.cs.algs4.In;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Project 3 本地评分，满分 100。
 *
 * <p>对照规格检查 {@code Percolation}：非法输入、开格子和计数、满与渗透、
 * 打开顺序、backwash、{@code inputFiles} 里的样例、随机网格，
 * 以及 {@code WeightedQuickUnionUF} 和常数时间。
 *
 * <p>{@code PercolationStats} 规格里不记分，这里不评。
 *
 * <p>规格：https://fa26.datastructur.es/projects/proj3/
 *
 * <p>在 IntelliJ 里打开 {@code proj3}，运行 {@code Project3GradeTest}。
 * 工作目录用模块目录，这样找得到 {@code inputFiles}。
 */
public class Project3GradeTest {
    private static final String UNION_FIND = "edu/princeton/cs/algs4/WeightedQuickUnionUF";
    private static final int[][] DIRECTIONS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private volatile int sink;

    public static void main(String[] args) {
        if (score() != 100) {
            System.exit(1);
        }
    }

    public static int score() {
        Model.verify();
        System.out.println("规格: https://fa26.datastructur.es/projects/proj3/");
        return GradeMain.run(Project3GradeTest.class, "Project 3 — Percolation");
    }

    @Test
    @Order(1)
    @Graded(points = 4)
    @DisplayName("N ≤ 0 时构造函数抛 IllegalArgumentException (4)")
    public void constructorRejectsNonPositiveN() {
        List<String> problems = new ArrayList<>();
        for (int n : new int[]{0, -1, -8}) {
            String problem = expectThrows(
                    "new Percolation(" + n + ")",
                    IllegalArgumentException.class,
                    () -> new Percolation(n));
            if (problem != null) {
                problems.add(problem);
            }
        }
        try {
            Percolation ok = new Percolation(1);
            if (ok.numberOfOpenSites() != 0 || ok.percolates() || ok.isOpen(0, 0) || ok.isFull(0, 0)) {
                problems.add("new Percolation(1) 应该是一张堵住的网格，不渗透。");
            }
        } catch (Throwable thrown) {
            problems.add("new Percolation(1) 不应该抛异常，实际是 " + describe(thrown) + "。");
        }
        finish(problems);
    }

    @Test
    @Order(2)
    @Graded(points = 4)
    @DisplayName("一开始全部堵住，开着的格子数是 0，也不渗透 (4)")
    public void startsBlocked() {
        for (int n : new int[]{1, 2, 5}) {
            compare("new Percolation(" + n + ")", grid(n), new Model(n));
        }
    }

    @Test
    @Order(3)
    @Graded(points = 4)
    @DisplayName("越界的 row、col 抛 IndexOutOfBoundsException (4)")
    public void rejectsBadIndexes() {
        List<String> problems = new ArrayList<>();
        checkBounds(problems, 4, new int[][]{
                {-1, 0}, {0, -1}, {4, 0}, {0, 4}, {4, 4}, {-1, -1}, {10, 2}, {2, 10}
        });
        checkBounds(problems, 1, new int[][]{
                {-1, 0}, {0, -1}, {1, 0}, {0, 1}, {1, 1}
        });
        Percolation perc = grid(4);
        String broken = "越界调用之后，网格应该还是空的。";
        openSite(perc, 0, 0, broken);
        openSite(perc, 3, 3, broken);
        openSite(perc, 0, 3, broken);
        openSite(perc, 3, 0, broken);
        if (countOpen(perc, broken) != 4) {
            problems.add(broken + "四个角都打开之后，numberOfOpenSites 应该是 4，你的是 "
                    + countOpen(perc, broken) + "。");
        }
        finish(problems);
    }

    @Test
    @Order(4)
    @Graded(points = 6)
    @DisplayName("打开格子要计数，重复打开不能多算 (6)")
    public void openCountAndRepeat() {
        follow("重复打开顶行的 (0, 1)", 3, true, sites(0, 1, 0, 1, 0, 1));
        follow("水路中间的格子再打开一次", 3, true, sites(0, 0, 1, 0, 1, 0, 2, 0, 1, 0));
        int[][] twice = new int[18][];
        int index = 0;
        for (int round = 0; round < 2; round++) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    twice[index++] = new int[]{row, col};
                }
            }
        }
        follow("3×3 每个格子打开两次", 3, true, twice);
    }

    @Test
    @Order(5)
    @Graded(points = 8)
    @DisplayName("满格子必须是开的，并且能沿上下左右走到顶行 (8)")
    public void fullMeansConnectedToTop() {
        follow("只打开不在顶行的 (1, 0)", 3, true, sites(1, 0));
        follow("顶行打开的格子是满的，旁边堵住的不是", 3, true, sites(0, 2));
        follow("从顶行沿一列往下", 4, true, sites(0, 0, 1, 0, 2, 0, 3, 0));
        follow("打开桥之后，桥两边原来分开的开格子都变满", 3, true, sites(0, 2, 1, 2, 1, 0, 1, 1));
        follow("课程样例：右边还没有连到顶", 5, true, sites(
                0, 1,
                2, 0,
                3, 1,
                4, 1,
                1, 0,
                1, 1));
    }

    @Test
    @Order(6)
    @Graded(points = 6)
    @DisplayName("只和上下左右连通，斜对角不算 (6)")
    public void noDiagonal() {
        follow("三条斜对角互不相连", 3, true, sites(0, 0, 1, 1, 2, 2));
        follow("补上正上方的邻居之后才能连到顶", 3, true, sites(0, 0, 1, 1, 2, 2, 0, 1));
        follow("再补上 (2, 1)，底行才连上去", 3, true, sites(0, 0, 1, 1, 2, 2, 0, 1, 2, 1));
        follow("只从右边连上来", 3, true, sites(0, 2, 1, 2, 1, 1));
        follow("只从左边连上来", 3, true, sites(0, 0, 1, 0, 1, 1));
    }

    @Test
    @Order(7)
    @Graded(points = 8)
    @DisplayName("底行有满格子，系统才渗透 (8)")
    public void percolatesThroughBottom() {
        follow("只有底行打开了几格", 4, true, sites(3, 0, 3, 1, 3, 3));
        follow("差最底下一格", 4, true, sites(0, 1, 1, 1, 2, 1));
        follow("补上最底下一格", 4, true, sites(0, 1, 1, 1, 2, 1, 3, 1));
        follow("只有顶行打开", 3, true, sites(0, 0, 0, 1, 0, 2));
        follow("左列已经通到底", 5, true, sites(0, 0, 1, 0, 2, 0, 3, 0, 4, 0));
        follow("样例补上 (3, 0) 之后，水能从顶流到底", 5, false, sites(
                4, 1,
                3, 1,
                3, 0,
                2, 0,
                0, 1,
                1, 1,
                1, 0));
    }

    @Test
    @Order(8)
    @Graded(points = 8)
    @DisplayName("同一批格子，打开顺序不能改变结果 (8)")
    public void orderDoesNotMatter() {
        int[][] connectFromBelow = sites(
                0, 3,
                1, 3,
                2, 3,
                3, 3,
                3, 2,
                3, 1,
                3, 0,
                2, 0);
        follow("先把底边接通，再打开它上面的 (2, 0)。这一格只能从下边连上已经通到顶的水路", 4, true, connectFromBelow);
        follow("先打开 (2, 0)，再打开下面把它接通的那一格", 4, true, sites(
                0, 3,
                1, 3,
                2, 3,
                3, 3,
                3, 2,
                3, 1,
                2, 0,
                3, 0));
        follow("同一批格子倒着开", 4, true, reverse(connectFromBelow));
        follow("同一批格子打乱开", 4, true, shuffled(connectFromBelow, 11));
    }

    @Test
    @Order(9)
    @Graded(points = 6)
    @DisplayName("1×1，以及一条绕到底的窄通道 (6)")
    public void singleCellAndNarrowPath() {
        compare("1×1 还没打开", grid(1), new Model(1));
        follow("1×1 打开唯一的格子", 1, true, sites(0, 0));
        follow("一条从左上绕到左下的窄通道，旁边的格子不要跟着变满", 5, true, sites(
                0, 0,
                0, 1,
                0, 2,
                1, 2,
                2, 2,
                2, 1,
                2, 0,
                3, 0,
                4, 0));
        follow("最右一列从上通到底", 6, false, sites(0, 5, 1, 5, 2, 5, 3, 5, 4, 5, 5, 5));
    }

    @Test
    @Order(10)
    @Graded(points = 10)
    @DisplayName("渗透之后，不连着顶的格子不能变满 (10)")
    public void noBackwash() {
        String[] notes = {
                "刚打开的 (2, 2) 在底行，上面没有水路，不能是满的",
                "顶行 (0, 0) 是满的。(2, 2) 仍然走不到它",
                "(1, 0) 连着顶，是满的",
                "左列通到底，系统渗透。(2, 2) 和左列隔着一格，不能变满",
                "(1, 2) 只连着 (2, 2)，走不到顶行。渗透之后把这种格子标成满，就是 backwash"
        };
        playNoted(3, sites(2, 2, 0, 0, 1, 0, 2, 0, 1, 2), notes);

        Percolation perc = grid(10);
        Model model = new Model(10);
        for (int row = 0; row < 10; row++) {
            model.open(row, 0);
            openSite(perc, row, 0, "10×10 的第 0 列");
        }
        model.open(9, 9);
        openSite(perc, 9, 9, "10×10");
        model.open(8, 9);
        openSite(perc, 8, 9, "10×10");
        compare("左列已经渗透。(9, 9) 和 (8, 9) 没有连到这列，不能是满的。别让虚拟底把水倒灌回去", perc, model);
    }

    @Test
    @Order(11)
    @Graded(points = 8)
    @DisplayName("inputFiles 里的样例，打开之后和规格一致 (8)")
    public void sampleFiles() throws IOException {
        Path dir = inputDir();
        List<Path> files;
        try (Stream<Path> stream = Files.list(dir)) {
            files = stream
                    .filter(path -> path.getFileName().toString().endsWith(".txt"))
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .toList();
        }
        if (files.isEmpty()) {
            throw new AssertionError("inputFiles 里没有 .txt 样例。");
        }
        for (Path file : files) {
            playFile(file);
        }
    }

    @Test
    @Order(12)
    @Graded(points = 8)
    @DisplayName("随机打开，每一步都和规格模型一致 (8)")
    public void randomAgreesWithModel() {
        Random random = new Random(20261217L);
        for (int n : new int[]{1, 2, 3, 5, 8, 15}) {
            int trials = n <= 3 ? 8 : 3;
            for (int trial = 1; trial <= trials; trial++) {
                long seed = random.nextLong();
                List<int[]> sites = allSites(n);
                Collections.shuffle(sites, new Random(seed));
                playRandom("N=" + n + " 第 " + trial + " 次，只开 " + n + " 个，种子 " + seed,
                        n, sites, n, -1);
                Collections.shuffle(sites, new Random(seed ^ 0x5DEECE66DL));
                playRandom("N=" + n + " 第 " + trial + " 次，开到渗透后再多开 4 个，种子 " + seed,
                        n, sites, sites.size(), 4);
            }
        }
    }

    @Test
    @Order(13)
    @Graded(points = 6)
    @DisplayName("用 WeightedQuickUnionUF 连通格子 (6)")
    public void usesWeightedQuickUnion() throws IOException {
        boolean[] seen = unionFindUses();
        List<String> problems = new ArrayList<>();
        if (!seen[0]) {
            problems.add("Percolation 没有用 edu.princeton.cs.algs4.WeightedQuickUnionUF。"
                    + "规格要求用它表示格子的连通，不要自己再写一套并查集，也不要只做洪水填充。");
        }
        if (seen[0] && !seen[1]) {
            problems.add("有 WeightedQuickUnionUF，但没有调用 union。"
                    + "格子打开时，和上下左右已经打开的邻居 union 一次。顶行还要连上一个代表顶的虚拟格子。");
        }
        if (seen[0] && !seen[2]) {
            problems.add("有 WeightedQuickUnionUF，但没有调用 find 或 connected。"
                    + "isFull 和 percolates 要查并查集，不要每次把网格再搜一遍。");
        }
        finish(problems);
    }

    @Test
    @Order(14)
    @Graded(points = 6)
    @DisplayName("numberOfOpenSites 要接近常数时间 (6)")
    public void numberOfOpenSitesIsFast() {
        int n = 220;
        Percolation perc = grid(n);
        for (int i = 0; i < n; i += 3) {
            openSite(perc, i, i, "计时前");
        }
        int expected = countOpen(perc, "计时前");
        mustBeFast("numberOfOpenSites()", 20_000, 70, () -> touch(countOpen(perc, "numberOfOpenSites")));
        int after = countOpen(perc, "计时之后");
        if (after != expected) {
            throw new AssertionError("反复调用 numberOfOpenSites 不应该改变开着的格子数。");
        }
    }

    @Test
    @Order(15)
    @Graded(points = 4)
    @DisplayName("isFull 和 percolates 要接近常数时间 (4)")
    public void queriesAreFast() {
        int n = 80;
        Percolation perc = grid(n);
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                openSite(perc, row, col, "把 " + n + "×" + n + " 全部打开");
            }
        }
        mustBeFast("格子都打开之后的 isFull", 12_000, 80,
                () -> touch(isFull(perc, n - 1, n - 1, "isFull") ? 1 : 0));

        Percolation wide = grid(5000);
        mustBeFast("percolates()", 200_000, 90,
                () -> touch(percolates(wide, "percolates") ? 1 : 0));
        holdSink();
    }

    @Test
    @Order(16)
    @Graded(points = 4)
    @DisplayName("open 不能每开一个格子就扫整张网格 (4)")
    public void openIsFast() {
        int n = 140;
        Percolation perc = grid(n);
        List<int[]> sites = allSites(n);
        Collections.shuffle(sites, new Random(7));
        long budget = 900_000_000L;
        long start = System.nanoTime();
        for (int i = 0; i < sites.size(); i++) {
            openSite(perc, sites.get(i)[0], sites.get(i)[1], "连续 open");
            if ((i & 255) == 0 && System.nanoTime() - start > budget) {
                throw new AssertionError("open 太慢了。开了 " + (i + 1) + " 个格子就超过 900 毫秒。"
                        + "每个 open 只做常数次 union，不能把整张网格扫一遍。");
            }
        }
        long spent = (System.nanoTime() - start) / 1_000_000L;
        if (spent > 900) {
            throw new AssertionError("把 " + n + "×" + n + " 全部打开用了 " + spent
                    + " 毫秒，上限是 900 毫秒。");
        }
        int open = countOpen(perc, "全部打开之后");
        if (open != n * n || !percolates(perc, "全部打开之后")) {
            throw new AssertionError("把 " + n + "×" + n + " 全部打开之后，开着的格子应该是 "
                    + (n * n) + "，而且应该渗透。你的 numberOfOpenSites 是 " + open
                    + "，percolates 是 " + percolates(perc, "全部打开之后") + "。");
        }
    }

    private void playNoted(int n, int[][] opened, String[] notes) {
        if (opened.length != notes.length) {
            throw new AssertionError("评分用例写错了。");
        }
        Percolation perc = grid(n);
        Model model = new Model(n);
        for (int i = 0; i < opened.length; i++) {
            model.open(opened[i][0], opened[i][1]);
            openSite(perc, opened[i][0], opened[i][1], notes[i]);
            compare(notes[i], perc, model);
        }
    }

    private void playFile(Path file) {
        String name = file.getFileName().toString();
        In in = new In(file.toString());
        if (!in.exists()) {
            throw new AssertionError("读不到 " + name + "。");
        }
        int n = in.readInt();
        Percolation perc = grid(n);
        Model model = new Model(n);
        int steps = 0;
        while (!in.isEmpty()) {
            int row = in.readInt();
            int col = in.readInt();
            if (row < 0 || col < 0 || row >= n || col >= n) {
                throw new AssertionError(name + " 的坐标 (" + row + ", " + col + ") 超出 " + n + "×" + n + "。");
            }
            model.open(row, col);
            openSite(perc, row, col, name);
            steps++;
            if (n <= 10) {
                compare(name + " 打开第 " + steps + " 个坐标 (" + row + ", " + col + ") 之后", perc, model);
            }
        }
        if (n > 10) {
            compare(name + " 全部打开之后", perc, model);
        }
    }

    private void playRandom(String label, int n, List<int[]> sites, int maxOpens, int extrasAfterPercolation) {
        Percolation perc = grid(n);
        Model model = new Model(n);
        int limit = Math.min(maxOpens, sites.size());
        int sincePercolation = -1;
        for (int i = 0; i < limit; i++) {
            int row = sites.get(i)[0];
            int col = sites.get(i)[1];
            model.open(row, col);
            openSite(perc, row, col, label);
            int opened = i + 1;
            if (sincePercolation >= 0) {
                sincePercolation++;
            } else if (model.percolates()) {
                sincePercolation = 0;
            }
            boolean stop = opened == limit
                    || (extrasAfterPercolation >= 0 && sincePercolation >= extrasAfterPercolation);
            boolean check = stop || n <= 4 || opened % 5 == 0 || sincePercolation == 0;
            if (check) {
                compare(label + "，开了 " + opened + " 格 " + tail(sites, opened), perc, model);
            }
            if (stop) {
                return;
            }
        }
    }

    private void follow(String label, int n, boolean eachStep, int[][] opened) {
        Percolation perc = grid(n);
        Model model = new Model(n);
        for (int i = 0; i < opened.length; i++) {
            int row = opened[i][0];
            int col = opened[i][1];
            model.open(row, col);
            openSite(perc, row, col, label);
            if (eachStep || i == opened.length - 1) {
                compare(label + "，打开 (" + row + ", " + col + ") 之后", perc, model);
            }
        }
    }

    private void compare(String where, Percolation perc, Model model) {
        List<String> problems = new ArrayList<>();
        int open = countOpen(perc, where);
        if (open != model.openSites) {
            problems.add(where + "：numberOfOpenSites 应该是 " + model.openSites + "，你的是 " + open
                    + "。重复打开同一个格子不能多计。");
        }
        boolean[][] full = model.full();
        boolean modelPercolates = false;
        for (int col = 0; col < model.n; col++) {
            if (full[model.n - 1][col]) {
                modelPercolates = true;
                break;
            }
        }
        boolean studentPercolates = percolates(perc, where);
        if (studentPercolates != modelPercolates) {
            problems.add(where + "：percolates 应该是 " + modelPercolates + "，你的是 " + studentPercolates
                    + "。底行有能走到顶行的开格子，系统才渗透。");
        }
        int shown = 0;
        for (int row = 0; row < model.n && shown < 4; row++) {
            for (int col = 0; col < model.n && shown < 4; col++) {
                boolean studentOpen = isOpen(perc, row, col, where);
                boolean studentFull = isFull(perc, row, col, where);
                if (studentOpen != model.open[row][col]) {
                    problems.add(where + "：(" + row + ", " + col + ") isOpen 应该是 "
                            + model.open[row][col] + "，你的是 " + studentOpen + "。");
                    shown++;
                }
                if (studentFull != full[row][col]) {
                    problems.add(where + "：(" + row + ", " + col + ") isFull 应该是 " + full[row][col]
                            + "，你的是 " + studentFull + "。" + fullReason(model, full, row, col));
                    shown++;
                }
            }
        }
        if (!problems.isEmpty() && model.n <= 6) {
            problems.add("F 是满的，o 是开但不满，. 是堵住的。");
            problems.add("期望：\n" + model.picture(full));
            problems.add("你的：\n" + picture(perc, model.n, where));
        }
        finish(problems);
    }

    private static String fullReason(Model model, boolean[][] full, int row, int col) {
        if (!model.open[row][col]) {
            return "堵住的格子不能是满的。";
        }
        if (full[row][col]) {
            return "它是开的，并且能沿上下左右走到顶行。";
        }
        return "它是开的，但走不到顶行，不能算满。";
    }

    private String picture(Percolation perc, int n, String where) {
        StringBuilder out = new StringBuilder();
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                boolean open = isOpen(perc, row, col, where);
                boolean full = isFull(perc, row, col, where);
                if (!open && full) {
                    out.append('!');
                } else if (full) {
                    out.append('F');
                } else if (open) {
                    out.append('o');
                } else {
                    out.append('.');
                }
            }
            if (row + 1 < n) {
                out.append('\n');
            }
        }
        return out.toString();
    }

    private void checkBounds(List<String> problems, int n, int[][] indexes) {
        Percolation perc = grid(n);
        for (int[] index : indexes) {
            int row = index[0];
            int col = index[1];
            String open = "open(" + row + ", " + col + ")，N = " + n;
            String isOpen = "isOpen(" + row + ", " + col + ")，N = " + n;
            String isFull = "isFull(" + row + ", " + col + ")，N = " + n;
            add(problems, expectThrows(open, IndexOutOfBoundsException.class, () -> perc.open(row, col)));
            add(problems, expectThrows(isOpen, IndexOutOfBoundsException.class, () -> perc.isOpen(row, col)));
            add(problems, expectThrows(isFull, IndexOutOfBoundsException.class, () -> perc.isFull(row, col)));
        }
        if (countOpen(perc, "越界调用之后") != 0) {
            problems.add("N = " + n + " 时，越界的 open 不应该把格子打开。numberOfOpenSites 应该还是 0。");
        }
    }

    private void mustBeFast(String action, int times, long budgetMs, Runnable once) {
        int warmup = Math.min(400, times / 10);
        for (int i = 0; i < warmup; i++) {
            once.run();
        }
        long budget = budgetMs * 1_000_000L;
        long start = System.nanoTime();
        for (int i = 1; i <= times; i++) {
            once.run();
            if ((i & 255) == 0 && System.nanoTime() - start > budget) {
                throw new AssertionError(action + " 太慢了。规格要求它是常数时间，再加常数次并查集操作。"
                        + "跑了 " + i + " 次就超过 " + budgetMs + " 毫秒，像是在扫网格。");
            }
        }
        long spent = (System.nanoTime() - start) / 1_000_000L;
        if (spent > budgetMs) {
            throw new AssertionError(action + " 太慢了。跑了 " + times + " 次，用了 " + spent
                    + " 毫秒，上限是 " + budgetMs + " 毫秒。");
        }
    }

    private void touch(int value) {
        sink += value;
    }

    private void holdSink() {
        if (sink == 0x5a5a5a5a) {
            throw new AssertionError("计时结果异常：" + sink);
        }
    }

    private static void finish(List<String> problems) {
        if (!problems.isEmpty()) {
            throw new AssertionError(String.join("\n", problems));
        }
    }

    private static void add(List<String> problems, String problem) {
        if (problem != null) {
            problems.add(problem);
        }
    }

    private static String expectThrows(String label, Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable caught) {
            if (type.isInstance(caught)) {
                return null;
            }
            return label + " 应该抛 " + type.getSimpleName() + "，实际抛了 " + describe(caught) + "。";
        }
        return label + " 应该抛 " + type.getSimpleName() + "，但是没有抛。";
    }

    private static Percolation grid(int n) {
        try {
            return new Percolation(n);
        } catch (Throwable thrown) {
            throw new AssertionError("new Percolation(" + n + ") 抛了 " + describe(thrown)
                    + "。N > 0 时应该得到一张全部堵住的网格。");
        }
    }

    private static void openSite(Percolation perc, int row, int col, String where) {
        try {
            perc.open(row, col);
        } catch (StackOverflowError overflow) {
            throw new AssertionError(where + "：open(" + row + ", " + col + ") 栈溢出了。"
                    + "不要递归着把整片区域重新标一遍。用 WeightedQuickUnionUF，把刚打开的格子和上下左右已经打开的格子 union 起来。");
        } catch (RuntimeException thrown) {
            throw new AssertionError(where + "：open(" + row + ", " + col + ") 抛了 " + describe(thrown)
                    + "。这个位置在网格里面。");
        }
    }

    private static boolean isOpen(Percolation perc, int row, int col, String where) {
        try {
            return perc.isOpen(row, col);
        } catch (RuntimeException thrown) {
            throw new AssertionError(where + "：isOpen(" + row + ", " + col + ") 抛了 " + describe(thrown) + "。");
        }
    }

    private static boolean isFull(Percolation perc, int row, int col, String where) {
        try {
            return perc.isFull(row, col);
        } catch (StackOverflowError overflow) {
            throw new AssertionError(where + "：isFull(" + row + ", " + col + ") 栈溢出了。"
                    + "isFull 应该是常数时间：这个格子是否和顶在同一个并查集里。");
        } catch (RuntimeException thrown) {
            throw new AssertionError(where + "：isFull(" + row + ", " + col + ") 抛了 " + describe(thrown) + "。");
        }
    }

    private static int countOpen(Percolation perc, String where) {
        try {
            return perc.numberOfOpenSites();
        } catch (RuntimeException thrown) {
            throw new AssertionError(where + "：numberOfOpenSites 抛了 " + describe(thrown) + "。");
        }
    }

    private static boolean percolates(Percolation perc, String where) {
        try {
            return perc.percolates();
        } catch (StackOverflowError overflow) {
            throw new AssertionError(where + "：percolates 栈溢出了。它应该是常数时间，查虚拟顶和虚拟底是否连通。");
        } catch (RuntimeException thrown) {
            throw new AssertionError(where + "：percolates 抛了 " + describe(thrown) + "。");
        }
    }

    private static String describe(Throwable thrown) {
        String name = thrown.getClass().getSimpleName();
        String message = thrown.getMessage();
        if (message == null || message.isBlank()) {
            return name;
        }
        String oneLine = message.replace('\n', ' ').strip();
        if (oneLine.length() > 120) {
            oneLine = oneLine.substring(0, 120) + "...";
        }
        return name + "（" + oneLine + "）";
    }

    private static Path inputDir() {
        Path direct = Path.of("inputFiles");
        if (Files.isDirectory(direct)) {
            return direct;
        }
        Path nested = Path.of("proj3", "inputFiles");
        if (Files.isDirectory(nested)) {
            return nested;
        }
        throw new AssertionError("找不到 inputFiles。运行时的工作目录要是 proj3。");
    }

    private static int[][] sites(int... coordinates) {
        if (coordinates.length % 2 != 0) {
            throw new AssertionError("评分用例的坐标不是成对的。");
        }
        int[][] opened = new int[coordinates.length / 2][];
        for (int i = 0; i < opened.length; i++) {
            opened[i] = new int[]{coordinates[2 * i], coordinates[2 * i + 1]};
        }
        return opened;
    }

    private static int[][] reverse(int[][] opened) {
        int[][] copy = new int[opened.length][];
        for (int i = 0; i < opened.length; i++) {
            copy[i] = opened[opened.length - 1 - i];
        }
        return copy;
    }

    private static int[][] shuffled(int[][] opened, long seed) {
        List<int[]> list = new ArrayList<>();
        Collections.addAll(list, opened);
        Collections.shuffle(list, new Random(seed));
        return list.toArray(int[][]::new);
    }

    private static List<int[]> allSites(int n) {
        List<int[]> sites = new ArrayList<>(n * n);
        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                sites.add(new int[]{row, col});
            }
        }
        return sites;
    }

    private static String tail(List<int[]> sites, int count) {
        int from = Math.max(0, count - 6);
        StringBuilder out = new StringBuilder();
        for (int i = from; i < count; i++) {
            if (i > from) {
                out.append(' ');
            }
            out.append('(').append(sites.get(i)[0]).append(',').append(sites.get(i)[1]).append(')');
        }
        if (from > 0) {
            return "… " + out;
        }
        return out.toString();
    }

    private static boolean[] unionFindUses() throws IOException {
        boolean[] seen = new boolean[3];
        URL url = Percolation.class.getResource("Percolation.class");
        if (url == null) {
            throw new AssertionError("找不到 Percolation.class。");
        }
        if ("file".equals(url.getProtocol())) {
            Path dir;
            try {
                dir = Path.of(url.toURI()).getParent();
            } catch (java.net.URISyntaxException bad) {
                throw new AssertionError("找不到 Percolation.class 所在的目录。");
            }
            try (Stream<Path> stream = Files.list(dir)) {
                List<Path> files = stream
                        .filter(path -> path.getFileName().toString().endsWith(".class"))
                        .filter(path -> !path.getFileName().toString().startsWith("Project3GradeTest"))
                        .filter(path -> !path.getFileName().toString().startsWith("GradeMain"))
                        .filter(path -> !path.getFileName().toString().startsWith("Graded"))
                        .toList();
                if (files.isEmpty()) {
                    throw new AssertionError("找不到 Percolation.class。");
                }
                for (Path file : files) {
                    noteUnionFind(new ClassReader(Files.readAllBytes(file)), seen);
                }
            }
            return seen;
        }
        try (InputStream in = url.openStream()) {
            noteUnionFind(new ClassReader(in), seen);
        }
        return seen;
    }

    private static void noteUnionFind(ClassReader reader, boolean[] seen) {
        ClassNode node = new ClassNode();
        reader.accept(node, ClassReader.SKIP_DEBUG);
        for (FieldNode field : node.fields) {
            if (field.desc != null && field.desc.contains(UNION_FIND)) {
                seen[0] = true;
            }
        }
        for (MethodNode method : node.methods) {
            if (method.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn = method.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && UNION_FIND.equals(call.owner)) {
                    seen[0] = true;
                    if ("union".equals(call.name)) {
                        seen[1] = true;
                    }
                    if ("find".equals(call.name) || "connected".equals(call.name)) {
                        seen[2] = true;
                    }
                } else if (insn instanceof FieldInsnNode field
                        && ((field.desc != null && field.desc.contains(UNION_FIND))
                        || UNION_FIND.equals(field.owner))) {
                    seen[0] = true;
                } else if (insn instanceof TypeInsnNode type && UNION_FIND.equals(type.desc)) {
                    seen[0] = true;
                }
            }
        }
    }

    /**
     * 规格的独立对照：满 = 开着，并且沿上下左右能走到顶行。
     * 渗透 = 底行有满格子。重复打开不计数。
     */
    private static final class Model {
        final int n;
        final boolean[][] open;
        int openSites;

        Model(int n) {
            this.n = n;
            open = new boolean[n][n];
        }

        void open(int row, int col) {
            if (!open[row][col]) {
                open[row][col] = true;
                openSites++;
            }
        }

        boolean percolates() {
            boolean[][] full = full();
            for (int col = 0; col < n; col++) {
                if (full[n - 1][col]) {
                    return true;
                }
            }
            return false;
        }

        boolean[][] full() {
            boolean[][] full = new boolean[n][n];
            ArrayDeque<int[]> queue = new ArrayDeque<>();
            for (int col = 0; col < n; col++) {
                if (open[0][col]) {
                    full[0][col] = true;
                    queue.add(new int[]{0, col});
                }
            }
            while (!queue.isEmpty()) {
                int[] site = queue.removeFirst();
                for (int[] direction : DIRECTIONS) {
                    int row = site[0] + direction[0];
                    int col = site[1] + direction[1];
                    if (row < 0 || col < 0 || row >= n || col >= n || !open[row][col] || full[row][col]) {
                        continue;
                    }
                    full[row][col] = true;
                    queue.add(new int[]{row, col});
                }
            }
            return full;
        }

        String picture(boolean[][] full) {
            StringBuilder out = new StringBuilder();
            for (int row = 0; row < n; row++) {
                for (int col = 0; col < n; col++) {
                    if (!open[row][col]) {
                        out.append('.');
                    } else if (full[row][col]) {
                        out.append('F');
                    } else {
                        out.append('o');
                    }
                }
                if (row + 1 < n) {
                    out.append('\n');
                }
            }
            return out.toString();
        }

        static void verify() {
            expect("1×1 堵住", 1, false, new String[]{"."}, new int[]{});
            expect("1×1 打开", 1, true, new String[]{"F"}, new int[]{0, 0});
            expect("斜对角不通", 2, false, new String[]{"F.", ".o"}, new int[]{0, 0, 1, 1});
            expect("补上正下方之后渗透", 2, true, new String[]{"F.", "FF"}, new int[]{0, 0, 1, 1, 1, 0});
            expect("补上右边邻居", 2, true, new String[]{"FF", ".F"}, new int[]{0, 0, 1, 1, 0, 1});
            expect("顶行只开右边", 2, false, new String[]{".F", ".."}, new int[]{0, 1});
            expect("backwash 口袋", 3, true, new String[]{"..F", "o.F", "o.F"},
                    new int[]{0, 2, 1, 2, 2, 2, 2, 0, 1, 0});
            expect("课程样例不渗透", 5, false,
                    new String[]{".F...", "FF...", "F....", ".o...", ".o..."},
                    new int[]{0, 1, 2, 0, 3, 1, 4, 1, 1, 0, 1, 1});
            expect("从下边连上顶", 4, true,
                    new String[]{"...F", "...F", "F..F", "FFFF"},
                    new int[]{0, 3, 1, 3, 2, 3, 3, 3, 3, 2, 3, 1, 3, 0, 2, 0});
        }

        private static void expect(String label, int n, boolean percolates, String[] rows, int[] coordinates) {
            if (rows.length != n || coordinates.length % 2 != 0) {
                throw new AssertionError("对照模型用例写错了：" + label);
            }
            Model model = new Model(n);
            for (int i = 0; i < coordinates.length; i += 2) {
                model.open(coordinates[i], coordinates[i + 1]);
            }
            boolean[][] full = model.full();
            for (int row = 0; row < n; row++) {
                if (rows[row].length() != n) {
                    throw new AssertionError("对照模型用例写错了：" + label + " 第 " + row + " 行");
                }
                for (int col = 0; col < n; col++) {
                    char cell = rows[row].charAt(col);
                    if (cell != '.' && cell != 'o' && cell != 'F') {
                        throw new AssertionError("对照模型用例写错了：" + label);
                    }
                    if (model.open[row][col] != (cell != '.') || full[row][col] != (cell == 'F')) {
                        throw new AssertionError("对照模型算错了：" + label + " 在 (" + row + ", " + col + ")\n"
                                + model.picture(full));
                    }
                }
            }
            if (model.percolates() != percolates) {
                throw new AssertionError("对照模型 percolates 错了：" + label + " 应该是 " + percolates);
            }
        }
    }
}
