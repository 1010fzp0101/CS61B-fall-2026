import browser.NgordnetQueryHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Project 4D 本地评分，满分 150。测 k!=0：年份窗口、count 排序、丢掉 0、溢出。
 *
 * <p>4D 要求 k==0 仍然可用，所以最后一组会再查一遍 k==0。
 * 只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，
 * 查询词是否出现要看它是不是所有查询词的 hyponym。
 * 大小写碰撞时，任一拼写都算对，并且不检查单词顺序。
 * k!=0 的结果按请求年份内的出现次数排序，通常从高到低；次数相同的词谁先谁后都可以。
 * 通过 {@code AutograderBuddy.getHyponymsHandler} 检查 Hyponyms 查询。
 *
 * <p>规格：https://fa26.datastructur.es/proj4/proj4d/
 *
 * <p>在 IntelliJ 里打开 {@code proj4cd}，运行 {@code Project4DGradeTest}。
 * 工作目录用模块目录。数据文件在 {@code data}。建议先跑通 {@code Project4CGradeTest}。
 */
public class Project4DGradeTest {
    private static final int MAX_SCORE = 150;

    public static void main(String[] args) {
        if (score() != MAX_SCORE) {
            System.exit(1);
        }
    }

    public static int score() {
        GradeSupport.resetQueries();
        System.out.println("规格: https://fa26.datastructur.es/proj4/proj4d/");
        System.out.println("Project 4D 测 k!=0，满分 150。Gradescope 才是正式分数。");
        System.out.println("这里会跑规格例子、EECS 并列频率、年份窗口、count 而不是 weight、溢出，以及 k==0 是否还在。");
        System.out.println("只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，查询词是否出现要看它是不是所有查询词的 hyponym。");
        System.out.println("大小写碰撞时，任一拼写都算对，并且不检查单词顺序。");
        System.out.println("k!=0 的结果按出现次数排序，通常从高到低；次数相同的词谁先谁后都可以。不必按字母序。");
        System.out.println();
        int earned = GradeMain.run(Project4DGradeTest.class, "Project 4D — WordNet (k!=0)", MAX_SCORE);
        System.out.println("实际查询次数: " + GradeSupport.queries);
        if (earned == MAX_SCORE && GradeSupport.queries < 200) {
            System.out.println("查询次数不到 200，评分器自己有问题。");
            return 0;
        }
        return earned;
    }

    @Test
    @Order(1)
    @Graded(points = 20, timeoutMs = 90_000)
    @DisplayName("规格里的 k!=0 硬编码例子 (20)")
    public void specKHardcoded() {
        GradeSupport.expectExact(GradeSupport.hFullHist(), List.of("food", "cake"), 1950, 1990, 5,
                "[cake, cookie, kiss, snap, wafer]",
                "food, cake, 1950-1990, k=5");
        GradeSupport.expectExact(GradeSupport.hEecsHist(), List.of("CS61A"), 2010, 2020, 4,
                "[CS170, CS61A, CS61B, CS61C]",
                "EECS CS61A k=4");
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food", "cake"), 1900, 2020, 8);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("potato"), 1900, 2020, 15);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("dog"), 1900, 2020, 5);
    }

    @Test
    @Order(2)
    @Graded(points = 25)
    @DisplayName("EECS：count 超过 int、并列频率、k 截断 (25)")
    public void eecsKAndOverflow() {
        GradeSupport.expectExact(GradeSupport.hEecsHist(), List.of("CS61A"), 2010, 2020, 1,
                "[CS61B]",
                "CS61B 的 count 是 2147483649，比 CS61A 的 2147483648 大。用 int 加总会溢出。");
        GradeSupport.expectExact(GradeSupport.hEecsHist(), List.of("CS61A"), 2018, 2018, 2,
                "[CS61A, CS61B]",
                "只取 count 最大的两个，按出现次数排序返回");
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2010, 2020, 3);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2010, 2020, 4);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2010, 2020, 5);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2010, 2020, 100);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("bee"), 2018, 2018, 3);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("bean"), 2018, 2018, 2);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61B", "EECS16B"), 2018, 2018, 4);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2019, 2020, 4);
        GradeSupport.expectExact(GradeSupport.hEecsHist(), List.of("CS61A"), 1900, 2000, 4, "[]",
                "EECS 数据只在 2018 年，窗口外应为空");
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("EE105"), 2018, 2018, 1);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS170"), 2018, 2018, 3);
    }

    @Test
    @Order(3)
    @Graded(points = 15)
    @DisplayName("EECS 每个词在多个 k 下的结果 (15)")
    public void eecsAllWordsK() {
        int[] ks = {1, 2, 3, 4, 5, 8, 20};
        for (String word : GradeSupport.oracleEecs().words()) {
            for (int k : ks) {
                GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of(word), 2010, 2020, k);
            }
        }
        List<String> words = GradeSupport.oracleEecs().words();
        for (int i = 0; i < words.size(); i++) {
            for (int j = i + 1; j < words.size(); j++) {
                GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of(words.get(i), words.get(j)), 2018, 2018, 3);
            }
        }
    }

    @Test
    @Order(4)
    @Graded(points = 15)
    @DisplayName("size10 上的 k!=0，年份只有 1460 (15)")
    public void size10K() {
        int[] ks = {1, 2, 3, 5, 20};
        for (String word : GradeSupport.oracle10().words()) {
            for (int k : ks) {
                GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of(word), 1460, 1460, k);
                GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of(word), 1900, 2020, k);
            }
        }
        List<String> words = GradeSupport.oracle10().words();
        for (int i = 0; i < words.size(); i++) {
            for (int j = i + 1; j < words.size(); j++) {
                GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of(words.get(i), words.get(j)), 1460, 1460, 4);
            }
        }
        GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of("dogtooth"), 1459, 1460, 3);
        GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of("stroke"), 1460, 1461, 2);
        GradeSupport.expectExact(GradeSupport.h10Hist(), List.of("stroke"), 1900, 2020, 5, "[]",
                "size10 的 ngram 只在 1460，默认窗口里 count 全是 0");
    }

    @Test
    @Order(5)
    @Graded(points = 15)
    @DisplayName("size25 上的 k!=0，含相同 count 的词 (15)")
    public void size25K() {
        int[] ks = {1, 2, 4, 7, 30};
        for (String word : GradeSupport.oracle25().words()) {
            for (int k : ks) {
                GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of(word), 1460, 1460, k);
            }
        }
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("waiter"), 1460, 1460, 5);
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("occlusion"), 1460, 1460, 6);
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("spar", "feldspar"), 1460, 1460, 4);
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("anorthite"), 1460, 1460, 1);
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("captain"), 1460, 1460, 1);
        GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of("waitress", "server"), 1460, 1460, 3);
        List<String> words = GradeSupport.oracle25().words();
        Random random = new Random(25);
        for (int i = 0; i < 80; i++) {
            String a = words.get(random.nextInt(words.size()));
            String b = words.get(random.nextInt(words.size()));
            GradeSupport.checkK(GradeSupport.h25Hist(), GradeSupport.oracle25Hist(), List.of(a, b), 1460, 1460, 1 + random.nextInt(6));
        }
    }

    @Test
    @Order(6)
    @Graded(points = 15, timeoutMs = 90_000)
    @DisplayName("k!=0 的年份窗口：闭区间、单年、窗口外、默认 1900-2020 (15)")
    public void yearRanges() {
        int[][] windows = {
                {1900, 2020},
                {1950, 1990},
                {2000, 2000},
                {1470, 1470},
                {2019, 2019},
                {2018, 2019},
                {1400, 1500},
                {2020, 2020}
        };
        List<List<String>> queriesToRun = List.of(
                List.of("dog"),
                List.of("cake"),
                List.of("food", "cake"),
                List.of("potato"),
                List.of("time"),
                List.of("kiss"),
                List.of("video", "recording"));
        for (List<String> words : queriesToRun) {
            for (int[] window : windows) {
                GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), words, window[0], window[1], 5);
            }
        }
        GradeSupport.checkK(GradeSupport.h1000Hist(), GradeSupport.oracle1000Hist(), List.of("body"), 1900, 2020, 3);
        GradeSupport.checkK(GradeSupport.h1000Hist(), GradeSupport.oracle1000Hist(), List.of("bone"), 1470, 2019, 2);
        GradeSupport.checkK(GradeSupport.h1000Hist(), GradeSupport.oracle1000Hist(), List.of("antibody"), 2000, 2010, 1);
        for (String word : List.of("airway", "amyloid", "anterior", "axis", "band",
                "belly", "bit", "bust", "carbohydrate", "cartilage")) {
            GradeSupport.checkK(GradeSupport.h1000Hist(), GradeSupport.oracle1000Hist(), List.of(word), 1900, 2020, 4);
        }
    }

    @Test
    @Order(7)
    @Graded(points = 10, timeoutMs = 90_000)
    @DisplayName("k!=0 必须按 count 排序，不能按 weight (10)")
    public void countsNotWeights() {
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("cake"), 1950, 1990, 5);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food"), 1950, 1990, 5);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("dog"), 1990, 2000, 5);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("person"), 1900, 1950, 4);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("time"), 1900, 2020, 3);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("change"), 1800, 1900, 4);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS61A"), 2018, 2018, 4);
        // kiss / cake 在不同窗口里的 count 排名会变，weight 排名通常不同。
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food", "cake"), 1470, 1600, 3);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food", "cake"), 2000, 2019, 3);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food", "cake"), 1950, 1950, 2);
    }

    @Test
    @Order(8)
    @Graded(points = 10, timeoutMs = 60_000)
    @DisplayName("count 为 0 的词丢掉；不够 k 个就有多少返回多少 (10)")
    public void zeroCountAndKLarger() {
        GradeSupport.checkK(GradeSupport.h16WrongHist(), GradeSupport.oracle16WrongHist(), List.of("change"), 2005, 2008, 5);
        GradeSupport.expectExact(GradeSupport.h16WrongHist(), List.of("change"), 2005, 2008, 5, "[]",
                "size16 的词不在 size3 ngram 里，k>0 应返回 []");
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("potato"), 1900, 2020, 15);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("dog"), 1900, 2020, 100);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("food", "cake"), 1900, 2020, 8);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("video", "recording"), 1900, 2020, 10);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("pastry", "tart"), 1900, 2020, 10);
        GradeSupport.checkK(GradeSupport.h10Hist(), GradeSupport.oracle10Hist(), List.of("flick"), 1460, 1460, 50);
        GradeSupport.checkK(GradeSupport.hEecsHist(), GradeSupport.oracleEecsHist(), List.of("CS191"), 2018, 2018, 9);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("not_a_real_wordnet_token"), 1900, 2020, 5);
        GradeSupport.expectExact(GradeSupport.hFullHist(), List.of("not_a_real_wordnet_token"), 1900, 2020, 5, "[]",
                "未知词 k>0 也是空列表");
    }

    @Test
    @Order(9)
    @Graded(points = 15, timeoutMs = 90_000)
    @DisplayName("全量数据上的多词 k!=0，以及 time 这种会让 int 溢出的 count (15)")
    public void largeMultiK() {
        List<List<String>> groups = List.of(
                List.of("food", "cake"),
                List.of("dog", "animal"),
                List.of("video", "recording"),
                List.of("pastry", "tart"),
                List.of("plant", "tree"),
                List.of("car", "animal"),
                List.of("dog", "cat"),
                List.of("head", "line"),
                List.of("cake", "cookie"),
                List.of("person", "dog"));
        int[] ks = {1, 2, 3, 5, 8};
        int[][] windows = {{1950, 1990}, {1900, 2020}, {2000, 2010}};
        for (List<String> words : groups) {
            for (int k : ks) {
                for (int[] window : windows) {
                    GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), words, window[0], window[1], k);
                }
            }
        }
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("time"), 1900, 2020, 1);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("time"), 1470, 2019, 5);
        GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of("one"), 1900, 2020, 3);
        Random random = new Random(47);
        List<String> ngramNouns = new ArrayList<>();
        for (String word : GradeSupport.oracleFull().words()) {
            if (GradeSupport.oracleFullHist().totalCount(word, 1900, 2020) > 0) {
                ngramNouns.add(word);
            }
        }
        for (int i = 0; i < 60; i++) {
            String word = ngramNouns.get(random.nextInt(ngramNouns.size()));
            GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of(word), 1900, 2020, 1 + random.nextInt(8));
        }
        for (int i = 0; i < 40; i++) {
            String a = ngramNouns.get(random.nextInt(ngramNouns.size()));
            String b = ngramNouns.get(random.nextInt(ngramNouns.size()));
            GradeSupport.checkK(GradeSupport.hFullHist(), GradeSupport.oracleFullHist(), List.of(a, b), 1950, 1990, 1 + random.nextInt(5));
        }
    }

    @Test
    @Order(10)
    @Graded(points = 10, timeoutMs = 60_000)
    @DisplayName("做完 k!=0 之后，k==0 仍然忽略年份，并且还能查大图 (10)")
    public void kStillSupportsK0() {
        GradeSupport.checkK0(GradeSupport.hFullHist(), GradeSupport.oracleFull(), List.of("change"), 1950, 1990, 0);
        GradeSupport.checkK0(GradeSupport.hFullHist(), GradeSupport.oracleFull(), List.of("dog"), 1, 2, 0);
        GradeSupport.checkK0(GradeSupport.hFullHist(), GradeSupport.oracleFull(), List.of("food", "cake"), 1950, 1990, 0);
        GradeSupport.checkK0(GradeSupport.hEecsHist(), GradeSupport.oracleEecs(), List.of("CS61A"), 2010, 2020, 0);
        GradeSupport.checkK0(GradeSupport.h10Hist(), GradeSupport.oracle10(), List.of("stroke"), 1900, 2020, 0);
        GradeSupport.checkK0(GradeSupport.h25Hist(), GradeSupport.oracle25(), List.of("waiter"), 1900, 2020, 0);
        GradeSupport.checkK0(GradeSupport.h1000Hist(), GradeSupport.oracle1000(), List.of("entity"), 1900, 2020, 0);
        String k0 = GradeSupport.ask(GradeSupport.hFullHist(), List.of("potato"), 1900, 2020, 0);
        String k15 = GradeSupport.ask(GradeSupport.hFullHist(), List.of("potato"), 1900, 2020, 15);
        if (k0.equals(k15)) {
            GradeSupport.fail("potato 在 k==0 时应返回全部 hyponym，k==15 时应丢掉 count 为 0 的词。两次结果一样，k 可能没生效。");
        }
        GradeSupport.queries++;
        NgordnetQueryHandler handler = GradeSupport.hFullHist();
        for (int i = 0; i < 30; i++) {
            GradeSupport.checkK0(handler, GradeSupport.oracleFull(), List.of("cake"), 0, 0, 0);
            GradeSupport.checkK(handler, GradeSupport.oracleFullHist(), List.of("cake"), 1950, 1990, 3);
        }
    }
}
