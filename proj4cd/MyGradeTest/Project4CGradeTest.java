import browser.NgordnetQueryHandler;
import main.AutograderBuddy;
import main.HyponymsHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;

/**
 * Project 4C 本地评分，满分 350。只测 k==0：单词语、多词交集、输出格式。
 *
 * <p>只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，
 * 查询词是否出现要看它是不是所有查询词的 hyponym。
 * 大小写碰撞时，任一拼写都算对，并且不检查单词顺序。
 *
 * <p>通过 {@code AutograderBuddy.getHyponymsHandler} 检查 Hyponyms 查询。
 * 内部对照实现会独立解析 WordNet 文件，再和规格里的硬编码例子一起核对。
 *
 * <p>规格：https://fa26.datastructur.es/proj4/proj4c/
 *
 * <p>在 IntelliJ 里打开 {@code proj4cd}，运行 {@code Project4CGradeTest}。
 * 工作目录用模块目录。数据文件在 {@code data}。
 */
public class Project4CGradeTest {
    private static final int MAX_SCORE = 350;

    public static void main(String[] args) {
        if (score() != MAX_SCORE) {
            System.exit(1);
        }
    }

    public static int score() {
        GradeSupport.resetQueries();
        System.out.println("规格: https://fa26.datastructur.es/proj4/proj4c/");
        System.out.println("Project 4C 只测 k==0，满分 350。Gradescope 才是正式分数。");
        System.out.println("这里会跑规格例子、穷尽小图、多词交集、大小写、未知词和全量 WordNet。");
        System.out.println("只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，查询词是否出现要看它是不是所有查询词的 hyponym。");
        System.out.println("大小写碰撞时，任一拼写都算对，并且不检查单词顺序。");
        System.out.println();
        int earned = GradeMain.run(Project4CGradeTest.class, "Project 4C — WordNet (k==0)", MAX_SCORE);
        System.out.println("实际查询次数: " + GradeSupport.queries);
        if (earned == MAX_SCORE && GradeSupport.queries < 400) {
            System.out.println("查询次数不到 400，评分器自己有问题。");
            return 0;
        }
        return earned;
    }

    @Test
    @Order(1)
    @Graded(points = 10)
    @DisplayName("AutograderBuddy 和 HyponymsHandler 的形状 (10)")
    public void handlerShape() {
        if (!NgordnetQueryHandler.class.isAssignableFrom(HyponymsHandler.class)) {
            GradeSupport.fail("HyponymsHandler 要 extends NgordnetQueryHandler。");
        }
        Method method;
        try {
            method = AutograderBuddy.class.getMethod(
                    "getHyponymsHandler", String.class, String.class, String.class, String.class);
        } catch (NoSuchMethodException e) {
            GradeSupport.fail("AutograderBuddy 要有 getHyponymsHandler(wordHistory, yearHistory, synset, hyponym)。");
            return;
        }
        if (!Modifier.isStatic(method.getModifiers()) || !Modifier.isPublic(method.getModifiers())) {
            GradeSupport.fail("getHyponymsHandler 要是 public static。");
        }
        if (!NgordnetQueryHandler.class.isAssignableFrom(method.getReturnType())) {
            GradeSupport.fail("getHyponymsHandler 要返回 NgordnetQueryHandler。现在是 " + method.getReturnType().getTypeName() + "。");
        }
        NgordnetQueryHandler handler = GradeSupport.handler("word_history_size3.csv", "synsets_size16.txt", "hyponyms_size16.txt");
        if (handler == null) {
            GradeSupport.fail("getHyponymsHandler 返回了 null。");
        }
        GradeSupport.queries++;
    }

    @Test
    @Order(2)
    @Graded(points = 30)
    @DisplayName("规格里的 k==0 硬编码例子 (30)")
    public void specK0Hardcoded() {
        GradeSupport.expectExact(GradeSupport.h11(), List.of("descent"), 1900, 2020, 0,
                "[descent, jump, parachuting]",
                "size11 descent");
        GradeSupport.expectExact(GradeSupport.h11(), List.of("antihistamine"), 0, 0, 0,
                "[actifed, antihistamine]",
                "size11 antihistamine");
        GradeSupport.expectExact(GradeSupport.h16(), List.of("change"), 0, 0, 0,
                "[alteration, change, demotion, increase, jump, leap, modification, saltation, transition, variation]",
                "size16 change");
        GradeSupport.expectExact(GradeSupport.h16(), List.of("act"), 0, 0, 0,
                "[act, action, change, demotion, human_action, human_activity, variation]",
                "size16 act，来自官方 TestOneWordK0Hyponyms");
        GradeSupport.expectExact(GradeSupport.h16(), List.of("occurrence", "change"), 0, 0, 0,
                "[alteration, change, increase, jump, leap, modification, saltation, transition]",
                "size16 occurrence, change");
        GradeSupport.expectExact(GradeSupport.hFull(), List.of("video", "recording"), 0, 0, 0,
                "[video, video_recording, videocassette, videotape]",
                "全量 video, recording");
        GradeSupport.expectExact(GradeSupport.hFull(), List.of("pastry", "tart"), 0, 0, 0,
                "[apple_tart, lobster_tart, quiche, quiche_Lorraine, tart, tartlet]",
                "全量 pastry, tart");
    }

    @Test
    @Order(3)
    @Graded(points = 20)
    @DisplayName("change 不能带上 adjustment / conversion / flashback (20)")
    public void specNotesChange() {
        String actual = GradeSupport.ask(GradeSupport.h16(), List.of("change"), 0, 0, 0);
        List<String> words = GradeSupport.parseList(actual, "change");
        for (String banned : List.of("adjustment", "conversion", "flashback", "mutation")) {
            if (words.contains(banned)) {
                GradeSupport.fail("change 的 hyponym 里出现了 " + banned
                        + "。规格写明不要 synonyms of synonyms、hyponyms of synonyms、以及其他词义下的 hyponym。实际: "
                        + actual);
            }
        }
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("change"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("transition"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("adjustment"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("alteration"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("modification"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h14(), GradeSupport.oracle14(), List.of("change"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h14(), GradeSupport.oracle14(), List.of("event"), 0, 0, 0);
    }

    @Test
    @Order(4)
    @Graded(points = 15)
    @DisplayName("size11 每个词的 k==0 (15)")
    public void size11AllWords() {
        GradeSupport.exhaustSingles(GradeSupport.h11(), GradeSupport.oracle11());
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("jump"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("nasal_decongestant"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("actifed"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("antihistamine", "nasal_decongestant"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("descent", "increase"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("jump", "leap"), 0, 0, 0);
    }

    @Test
    @Order(5)
    @Graded(points = 15)
    @DisplayName("size14 每个词以及全部两两组合 (15)")
    public void size14AllWordsAndPairs() {
        GradeSupport.exhaustSingles(GradeSupport.h14(), GradeSupport.oracle14());
        GradeSupport.exhaustPairs(GradeSupport.h14(), GradeSupport.oracle14());
    }

    @Test
    @Order(6)
    @Graded(points = 20)
    @DisplayName("size16 每个词的 k==0，含一词多义 (20)")
    public void size16AllWords() {
        GradeSupport.exhaustSingles(GradeSupport.h16(), GradeSupport.oracle16());
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("event"), 1470, 2019, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("jump"), 1, 1, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("transition"), 2020, 1900, 0);
    }

    @Test
    @Order(7)
    @Graded(points = 30)
    @DisplayName("size16 全部两两组合，交集按词而不是按节点 (30)")
    public void size16AllPairs() {
        GradeSupport.exhaustPairs(GradeSupport.h16(), GradeSupport.oracle16());
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("change", "occurrence"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("action", "change"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("event", "act"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("jump", "transition"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("alteration", "modification"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("demotion", "variation"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("flashback", "transition"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("adjustment", "change"), 0, 0, 0);
    }

    @Test
    @Order(8)
    @Graded(points = 15)
    @DisplayName("size16 三词、重复词、乱序输入 (15)")
    public void size16TriplesAndDupes() {
        List<String> words = GradeSupport.oracle16().words();
        Random random = new Random(16);
        for (int i = 0; i < 40; i++) {
            String a = words.get(random.nextInt(words.size()));
            String b = words.get(random.nextInt(words.size()));
            String c = words.get(random.nextInt(words.size()));
            GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of(a, b, c), 0, 0, 0);
        }
        for (String word : words) {
            GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of(word, word), 0, 0, 0);
            GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of(word, word, word), 0, 0, 0);
        }
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("change", "occurrence", "event"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("event", "change", "occurrence"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("occurrence", "event", "change", "act"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("jump", "leap", "saltation"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("human_action", "human_activity", "act"), 0, 0, 0);
    }

    @Test
    @Order(9)
    @Graded(points = 25)
    @DisplayName("size10：非连续 id、撇号、连字符、全部单词和两两组合 (25)")
    public void size10AllWordsAndPairs() {
        GradeSupport.exhaustSingles(GradeSupport.h10(), GradeSupport.oracle10());
        GradeSupport.exhaustPairs(GradeSupport.h10(), GradeSupport.oracle10());
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("dog's-tooth_violet"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("white_dog's-tooth_violet"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("Erythronium_dens-canis"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("stroke", "dogtooth"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("dogtooth", "dogtooth_violet", "dog's-tooth_violet"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("flick"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h10(), GradeSupport.oracle10(), List.of("underscore", "underline"), 0, 0, 0);
    }

    @Test
    @Order(10)
    @Graded(points = 25)
    @DisplayName("size25 全部单词和全部两两组合 (25)")
    public void size25AllWordsAndPairs() {
        GradeSupport.exhaustSingles(GradeSupport.h25(), GradeSupport.oracle25());
        GradeSupport.exhaustPairs(GradeSupport.h25(), GradeSupport.oracle25());
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("waiter", "server"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("waitress", "bunny"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("occlusion", "embolism"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("feldspar", "spar"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("maitre_d'", "captain"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h25(), GradeSupport.oracle25(), List.of("dining-room_attendant", "restaurant_attendant"), 0, 0, 0);
    }

    @Test
    @Order(11)
    @Graded(points = 20)
    @DisplayName("EECS 图：bee / bean 一词多义，全部单词和两两组合 (20)")
    public void eecsK0AllWordsAndPairs() {
        GradeSupport.exhaustSingles(GradeSupport.hEecs(), GradeSupport.oracleEecs());
        GradeSupport.exhaustPairs(GradeSupport.hEecs(), GradeSupport.oracleEecs());
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("bee"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("bean"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("CS61B", "EECS16B"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("CS162", "EE126"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("CS61A", "CS70"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("bee", "bean"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hEecs(), GradeSupport.oracleEecs(), List.of("CS61A", "EECS16A"), 0, 0, 0);
    }

    @Test
    @Order(12)
    @Graded(points = 30, timeoutMs = 60_000)
    @DisplayName("size1000 每个词的 k==0，含 gloss 里的逗号 (30)")
    public void size1000AllWords() {
        GradeSupport.exhaustSingles(GradeSupport.h1000(), GradeSupport.oracle1000());
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("entity"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("zymase"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("ABO_antibodies"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("C-reactive_protein"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("Bowman's_capsule"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("Christmas_factor", "factor_IX"), 0, 0, 0);
    }

    @Test
    @Order(13)
    @Graded(points = 20, timeoutMs = 60_000)
    @DisplayName("size1000 多词交集抽样 (20)")
    public void size1000Multi() {
        List<String> words = GradeSupport.oracle1000().words();
        Random random = new Random(1000);
        for (int i = 0; i < 120; i++) {
            String a = words.get(random.nextInt(words.size()));
            String b = words.get(random.nextInt(words.size()));
            GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of(a, b), 0, 0, 0);
        }
        for (int i = 0; i < 40; i++) {
            String a = words.get(random.nextInt(words.size()));
            String b = words.get(random.nextInt(words.size()));
            String c = words.get(random.nextInt(words.size()));
            GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of(a, b, c), 0, 0, 0);
        }
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("entity", "zymase"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h1000(), GradeSupport.oracle1000(), List.of("body", "bone"), 0, 0, 0);
    }

    @Test
    @Order(14)
    @Graded(points = 30, timeoutMs = 90_000)
    @DisplayName("全量 WordNet 的复杂单词和多词查询 (30)")
    public void largeK0SpecAndComplex() {
        NgordnetQueryHandler handler = GradeSupport.hFull();
        WordNetOracle oracle = GradeSupport.oracleFull();
        List<String> singles = List.of(
                "dog", "cat", "person", "food", "cake", "potato", "car", "bug", "beetle",
                "entity", "abstraction", "object", "animal", "plant", "tree", "bird", "fish",
                "head", "line", "point", "cut", "case", "bank", "bat", "spring", "match",
                "video", "recording", "pastry", "tart", "kiss", "cookie", "time", "change",
                "jump", "Maltese", "quiche_Lorraine", "'hood", "death's-head", "A'man");
        for (String word : singles) {
            GradeSupport.checkK0(handler, oracle, List.of(word), 0, 0, 0);
        }
        List<List<String>> multis = List.of(
                List.of("video", "recording"),
                List.of("pastry", "tart"),
                List.of("food", "cake"),
                List.of("car", "bug"),
                List.of("dog", "cat"),
                List.of("dog", "animal"),
                List.of("cat", "animal"),
                List.of("plant", "tree"),
                List.of("animal", "bird"),
                List.of("animal", "fish"),
                List.of("dog", "bird"),
                List.of("car", "animal"),
                List.of("bug", "animal"),
                List.of("plant", "animal"),
                List.of("cake", "food", "cookie"),
                List.of("dog", "cat", "animal"),
                List.of("head", "line"),
                List.of("bank", "spring"),
                List.of("bat", "animal"),
                List.of("change", "occurrence"),
                List.of("video", "recording", "videocassette"),
                List.of("pastry", "tart", "quiche"),
                List.of("car", "bug", "beetle"),
                List.of("entity", "dog"),
                List.of("abstraction", "change"),
                List.of("food", "potato"),
                List.of("person", "dog"),
                List.of("tree", "plant", "object"));
        for (List<String> words : multis) {
            GradeSupport.checkK0(handler, oracle, words, 1900, 2020, 0);
        }
        GradeSupport.checkK0(handler, oracle, List.of("dog", "dog"), 0, 0, 0);
        GradeSupport.checkK0(handler, oracle, List.of("Cake"), 0, 0, 0);
        GradeSupport.checkK0(handler, oracle, List.of("DOG"), 0, 0, 0);
        GradeSupport.checkK0(handler, oracle, List.of("not_a_real_wordnet_token"), 0, 0, 0);
        GradeSupport.checkK0(handler, oracle, List.of("dog", "not_a_real_wordnet_token"), 0, 0, 0);
    }

    @Test
    @Order(15)
    @Graded(points = 20, timeoutMs = 90_000)
    @DisplayName("全量 WordNet 随机单词、大小写变体和多义词 (20)")
    public void largeK0SampleWords() {
        NgordnetQueryHandler handler = GradeSupport.hFull();
        WordNetOracle oracle = GradeSupport.oracleFull();
        List<String> words = oracle.words();
        Random random = new Random(82191);
        Set<String> sample = new LinkedHashSet<>();
        while (sample.size() < 180) {
            sample.add(words.get(random.nextInt(words.size())));
        }
        for (String word : List.of("head", "line", "point", "cut", "case", "base", "center",
                "stock", "shot", "play", "lead", "field", "run", "position", "place")) {
            sample.add(word);
        }
        int caseAdded = 0;
        for (String word : words) {
            if (caseAdded >= 40) {
                break;
            }
            String lower = word.toLowerCase();
            String upper = word.toUpperCase();
            if (!lower.equals(word) && oracle.contains(lower)) {
                sample.add(word);
                sample.add(lower);
                caseAdded++;
            } else if (!upper.equals(word) && oracle.contains(upper)) {
                sample.add(word);
                sample.add(upper);
                caseAdded++;
            }
        }
        for (String word : sample) {
            GradeSupport.checkK0(handler, oracle, List.of(word), 0, 0, 0);
        }
        List<String> sampleList = new ArrayList<>(sample);
        for (int i = 0; i < 80; i++) {
            String a = sampleList.get(random.nextInt(sampleList.size()));
            String b = sampleList.get(random.nextInt(sampleList.size()));
            GradeSupport.checkK0(handler, oracle, List.of(a, b), 0, 0, 0);
        }
    }

    @Test
    @Order(16)
    @Graded(points = 25, timeoutMs = 60_000)
    @DisplayName("k==0 边界：未知词、大小写、忽略年份、输出格式、同一 handler 反复查 (25)")
    public void k0EdgeCases() {
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("Change"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("CHANGE"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("notaword"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of("change", "notaword"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h16(), GradeSupport.oracle16(), List.of(""), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("descent"), 9999, -3, 0);
        GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of("descent"), 2020, 1900, 0);
        for (String word : List.of("descent", "change", "jump", "actifed")) {
            GradeSupport.checkK0(GradeSupport.h11(), GradeSupport.oracle11(), List.of(word), 0, 0, 0);
        }
        GradeSupport.checkK0(GradeSupport.hFull(), GradeSupport.oracleFull(), List.of("dog"), 0, 0, 0);
        GradeSupport.checkK0(GradeSupport.hFull(), GradeSupport.oracleFull(), List.of("DOG"), 0, 0, 0);
        GradeSupport.expectExact(GradeSupport.h16(), List.of("flashback"), 0, 0, 0, "[flashback]", "叶子节点只返回自己");
        GradeSupport.expectExact(GradeSupport.h16(), List.of("notaword"), 0, 0, 0, "[]", "未知词返回空列表");

        NgordnetQueryHandler reused = GradeSupport.handler(
                "word_history_size14377.csv", "synsets_size16.txt", "hyponyms_size16.txt");
        GradeSupport.checkK0(reused, GradeSupport.oracle16(), List.of("change"), 0, 0, 0);
        GradeSupport.checkK0(reused, GradeSupport.oracle16(), List.of("act"), 1950, 1990, 0);
        GradeSupport.checkK0(reused, GradeSupport.oracle16(), List.of("occurrence", "change"), 1, 2, 0);
        GradeSupport.checkK0(GradeSupport.h16AltHistory(), GradeSupport.oracle16(), List.of("event"), 0, 0, 0);

        String formatted = GradeSupport.ask(GradeSupport.h16(), List.of("change"), 0, 0, 0);
        if (!formatted.startsWith("[") || !formatted.endsWith("]")) {
            GradeSupport.fail("输出要是 List.toString()，带方括号。现在是 " + formatted);
        }
        if (formatted.contains(",  ") || formatted.contains(" ,")) {
            GradeSupport.fail("分隔符应是逗号加一个空格。现在是 " + formatted);
        }
        List<String> parsed = GradeSupport.parseList(formatted, "change format");
        List<String> sorted = new ArrayList<>(parsed);
        Collections.sort(sorted);
        if (!parsed.equals(sorted)) {
            GradeSupport.fail("结果要按 Java 的大小写敏感字典序。现在是 " + formatted);
        }
        if (parsed.size() != new TreeSet<>(parsed).size()) {
            GradeSupport.fail("结果里有重复词。现在是 " + formatted);
        }

        NgordnetQueryHandler first = GradeSupport.handler("word_history_size3.csv", "synsets_size11.txt", "hyponyms_size11.txt");
        NgordnetQueryHandler second = GradeSupport.handler("word_history_size3.csv", "synsets_size16.txt", "hyponyms_size16.txt");
        GradeSupport.checkK0(first, GradeSupport.oracle11(), List.of("change"), 0, 0, 0);
        GradeSupport.checkK0(second, GradeSupport.oracle16(), List.of("change"), 0, 0, 0);
        if (GradeSupport.ask(first, List.of("change"), 0, 0, 0).equals(GradeSupport.ask(second, List.of("change"), 0, 0, 0))) {
            GradeSupport.fail("size11 和 size16 上 change 的 hyponym 不应该一样。handler 可能读错文件，或者做成了全局单例。");
        }
    }
}
