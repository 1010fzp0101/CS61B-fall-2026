import browser.NgordnetQuery;
import browser.NgordnetQueryHandler;
import browser.Plotter;
import main.NGramMap;
import main.TimeSeries;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.knowm.xchart.XYChart;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.TreeMap;

/**
 * Project 4A 本地评分，满分 250。
 *
 * <p>对照规格检查 {@code TimeSeries}、{@code NGramMap}、
 * {@code HistoryTextHandler} 和 {@code HistoryHandler}。
 *
 * <p>规格：https://fa26.datastructur.es/proj4/proj4a/
 *
 * <p>在 IntelliJ 里打开 {@code proj4a}，运行 {@code Project4AGradeTest}。
 * 工作目录用模块目录。数据文件在 {@code src/data}。
 */
public class Project4AGradeTest {
    private static final double COUNT_TOL = 1E-10;
    private static final double WEIGHT_TOL = 1E-7;
    private static final Object MAP_LOCK = new Object();
    private static final Map<String, NGramMap> MAPS = new LinkedHashMap<>();
    private static Path dataDir;

    public static void main(String[] args) {
        if (score() != 250) {
            System.exit(1);
        }
    }

    public static int score() {
        System.out.println("规格: https://fa26.datastructur.es/proj4/proj4a/");
        System.out.println("本地分数按作业的 250 分拆：TimeSeries 75，Count 50，Weight 75，HistoryText 25，History 25。");
        System.out.println("Gradescope 才是正式分数。这里用来先把规格里的边界情况跑一遍。");
        System.out.println();
        return GradeMain.run(Project4AGradeTest.class, "Project 4A — NGrams", 250);
    }

    @Test
    @Order(1)
    @Graded(points = 6)
    @DisplayName("TimeSeries 继承 TreeMap<Integer, Double>，没有实例变量，也不新增 public 方法 (6)")
    public void timeSeriesShape() {
        if (!TimeSeries.class.getSuperclass().equals(TreeMap.class)) {
            fail("TimeSeries 要 extends TreeMap<Integer, Double>。现在的父类是 "
                    + TimeSeries.class.getSuperclass().getTypeName() + "。");
        }
        String generic = TimeSeries.class.getGenericSuperclass().getTypeName();
        if (!generic.equals("java.util.TreeMap<java.lang.Integer, java.lang.Double>")) {
            fail("TimeSeries 的父类要写成 TreeMap<Integer, Double>。现在是 " + generic + "。");
        }
        List<String> fields = new ArrayList<>();
        for (Field field : TimeSeries.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !field.isSynthetic()) {
                fields.add(field.getName());
            }
        }
        if (!fields.isEmpty()) {
            fail("规格要求 TimeSeries 不要有实例变量。现在有 " + fields + "。");
        }
        checkPublicMethods(TimeSeries.class, List.of("years", "data", "plus", "dividedBy"));
        try {
            TimeSeries.class.getConstructor();
            TimeSeries.class.getConstructor(TimeSeries.class, int.class, int.class);
        } catch (NoSuchMethodException e) {
            fail("TimeSeries 要保留无参构造函数，以及 TimeSeries(TimeSeries, int, int)。");
        }
    }

    @Test
    @Order(2)
    @Graded(points = 4)
    @DisplayName("空 TimeSeries 的 years() 和 data() 都是空列表 (4)")
    public void emptyYearsAndData() {
        TimeSeries empty = new TimeSeries();
        assertListEquals(List.of(), callYears(empty), "空 TimeSeries 的 years()");
        assertListEquals(List.of(), callData(empty), "空 TimeSeries 的 data()");
        TimeSeries plusEmpty = callPlus(empty, new TimeSeries());
        assertSeries(plusEmpty, Map.of(), COUNT_TOL, "两个空 TimeSeries 相加");
    }

    @Test
    @Order(3)
    @Graded(points = 6)
    @DisplayName("years() 按升序，data() 和 years() 一一对应 (6)")
    public void yearsAndDataOrder() {
        TimeSeries ts = series(Map.of(1994, 200.0, 1991, 0.0, 1992, 100.0));
        assertListEquals(List.of(1991, 1992, 1994), callYears(ts), "years() 要按年份升序");
        assertListEquals(List.of(0.0, 100.0, 200.0), callData(ts), "data() 要和 years() 对齐");
        if (callYears(ts).size() != callData(ts).size()) {
            fail("years() 和 data() 的长度要一样。");
        }
    }

    @Test
    @Order(4)
    @Graded(points = 8)
    @DisplayName("TimeSeries(ts, start, end) 复制闭区间，而且是独立副本 (8)")
    public void copyConstructorRange() {
        TimeSeries original = series(Map.of(1990, 1.0, 1992, 2.0, 1993, 3.0, 1995, 4.0, 1998, 5.0));
        TimeSeries copy = newCopy(original, 1992, 1995);
        assertSeries(copy, Map.of(1992, 2.0, 1993, 3.0, 1995, 4.0), COUNT_TOL,
                "new TimeSeries(ts, 1992, 1995) 要包含两端");
        copy.put(1993, 30.0);
        copy.put(1994, 40.0);
        if (!Objects.equals(original.get(1993), 3.0) || original.containsKey(1994)) {
            fail("范围构造函数要返回副本。改 copy 之后，原来的 TimeSeries 也变了。");
        }
        TimeSeries emptyRange = newCopy(original, 1996, 1997);
        assertSeries(emptyRange, Map.of(), COUNT_TOL, "区间里没有数据时，应该得到空 TimeSeries");
        TimeSeries single = newCopy(original, 1993, 1993);
        assertSeries(single, Map.of(1993, 3.0), COUNT_TOL, "startYear 等于 endYear 时只保留这一年");
    }

    @Test
    @Order(5)
    @Graded(points = 8)
    @DisplayName("plus 覆盖官方 testFromSpec：缺的年份保留另一边的值 (8)")
    public void plusFromSpec() {
        TimeSeries cat = series(Map.of(1991, 0.0, 1992, 100.0, 1994, 200.0));
        TimeSeries dog = series(Map.of(1994, 400.0, 1995, 500.0));
        TimeSeries total = callPlus(cat, dog);
        assertSeries(total, Map.of(1991, 0.0, 1992, 100.0, 1994, 600.0, 1995, 500.0), COUNT_TOL,
                "cat.plus(dog)");
        if (total == cat || total == dog) {
            fail("plus 要返回新的 TimeSeries，不能返回原来的对象。");
        }
    }

    @Test
    @Order(6)
    @Graded(points = 8)
    @DisplayName("plus 不修改原来的 TimeSeries，单边为空时保留另一边 (8)")
    public void plusUnionAndImmutability() {
        TimeSeries left = series(Map.of(2000, 1.5, 2002, 2.5));
        TimeSeries right = series(Map.of(2001, 4.0, 2002, 5.0));
        TimeSeries leftBefore = newCopy(left, TimeSeries.MIN_YEAR, TimeSeries.MAX_YEAR);
        TimeSeries rightBefore = newCopy(right, TimeSeries.MIN_YEAR, TimeSeries.MAX_YEAR);
        TimeSeries sum = callPlus(left, right);
        assertSeries(sum, Map.of(2000, 1.5, 2001, 4.0, 2002, 7.5), COUNT_TOL, "plus 的并集");
        assertSeries(left, snapshot(leftBefore), COUNT_TOL, "plus 之后左边不能被改");
        assertSeries(right, snapshot(rightBefore), COUNT_TOL, "plus 之后右边不能被改");

        TimeSeries empty = new TimeSeries();
        assertSeries(callPlus(left, empty), snapshot(left), COUNT_TOL, "非空 plus 空");
        assertSeries(callPlus(empty, right), snapshot(right), COUNT_TOL, "空 plus 非空");
    }

    @Test
    @Order(7)
    @Graded(points = 8)
    @DisplayName("dividedBy 按年相除，分母多出来的年份忽略 (8)")
    public void dividedByBasic() {
        TimeSeries numerator = series(Map.of(2000, 10.0, 2001, 9.0, 2003, 8.0));
        TimeSeries denominator = series(Map.of(1999, 2.0, 2000, 2.0, 2001, 3.0, 2003, 4.0, 2004, 5.0));
        TimeSeries beforeNum = newCopy(numerator, TimeSeries.MIN_YEAR, TimeSeries.MAX_YEAR);
        TimeSeries beforeDen = newCopy(denominator, TimeSeries.MIN_YEAR, TimeSeries.MAX_YEAR);
        TimeSeries quotient;
        try {
            quotient = callDividedBy(numerator, denominator);
        } catch (IllegalArgumentException e) {
            fail("分母多出来的 1999 和 2004 应该忽略，dividedBy 不应该抛 IllegalArgumentException。"
                    + " 规格是：分子有的年份分母必须有；分母多出来的年份丢掉。");
            return;
        }
        assertSeries(quotient, Map.of(2000, 5.0, 2001, 3.0, 2003, 2.0), COUNT_TOL, "dividedBy");
        if (quotient.containsKey(1999) || quotient.containsKey(2004)) {
            fail("分母多出来的年份要忽略，不能出现在结果里。");
        }
        assertSeries(numerator, snapshot(beforeNum), COUNT_TOL, "dividedBy 之后分子不能被改");
        assertSeries(denominator, snapshot(beforeDen), COUNT_TOL, "dividedBy 之后分母不能被改");
        assertSeries(callDividedBy(new TimeSeries(), denominator), Map.of(), COUNT_TOL, "空分子除以非空分母");
    }

    @Test
    @Order(8)
    @Graded(points = 6)
    @DisplayName("dividedBy 遇到分子有、分母没有的年份要抛 IllegalArgumentException (6)")
    public void dividedByMissingYear() {
        TimeSeries numerator = series(Map.of(2000, 10.0, 2001, 9.0));
        TimeSeries denominator = series(Map.of(2000, 2.0));
        try {
            TimeSeries result = numerator.dividedBy(denominator);
            fail("分母缺 2001 时，dividedBy 应该抛 IllegalArgumentException。实际返回了 "
                    + describeSeries(result) + "。");
        } catch (IllegalArgumentException expected) {
            // spec
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("分母缺年份时应该抛 IllegalArgumentException，实际是 " + describe(thrown) + "。");
        }
        try {
            new TimeSeries().dividedBy(new TimeSeries());
        } catch (Throwable thrown) {
            fail("两个空 TimeSeries 做 dividedBy 不应该抛异常，实际是 " + describe(thrown) + "。");
        }
    }

    @Test
    @Order(9)
    @Graded(points = 7)
    @DisplayName("plus、dividedBy、范围构造都不给缺失年份补 0 (7)")
    public void noZeroFill() {
        TimeSeries left = series(Map.of(2000, 3.0, 2002, 5.0));
        TimeSeries right = series(Map.of(2001, 7.0, 2002, 1.0));
        TimeSeries sum = callPlus(left, right);
        if (sum.containsKey(1999) || sum.containsKey(2003)) {
            fail("plus 不能给两边都没有的年份补 0。现在是 " + describeSeries(sum) + "。");
        }
        if (!Objects.equals(sum.get(2000), 3.0) || !Objects.equals(sum.get(2001), 7.0)) {
            fail("plus 遇到只有一边有的年份时，要保留那边的值，不能补 0。现在是 "
                    + describeSeries(sum) + "。");
        }
        if (!sum.containsKey(2000) || !sum.containsKey(2001) || !sum.containsKey(2002)) {
            fail("plus 的结果应该包含 2000、2001、2002。现在是 " + describeSeries(sum) + "。");
        }
        TimeSeries quotient;
        try {
            quotient = callDividedBy(series(Map.of(2000, 8.0, 2002, 6.0)),
                    series(Map.of(2000, 2.0, 2002, 3.0, 2003, 9.0)));
        } catch (IllegalArgumentException e) {
            fail("dividedBy 把分母多出来的年份当成了错误。分母多出来的年份要忽略。");
            return;
        }
        if (quotient.containsKey(2001) || quotient.containsKey(2003)) {
            fail("dividedBy 不能给缺失年份补 0，也不能把分母多出来的年份放进结果。现在是 "
                    + describeSeries(quotient) + "。");
        }
        TimeSeries sliced = newCopy(left, 2000, 2002);
        if (sliced.containsKey(2001)) {
            fail("范围构造不能给中间缺失的 2001 年补 0。现在是 " + describeSeries(sliced) + "。");
        }
    }

    @Test
    @Order(10)
    @Graded(points = 8)
    @DisplayName("官方 TimeSeriesTest：testFromSpec 和 testEmptyBasic (8)")
    public void officialTimeSeriesTests() {
        plusFromSpec();
        emptyYearsAndData();
    }

    @Test
    @Order(11)
    @Graded(points = 6)
    @DisplayName("随机 TimeSeries 对照 TreeMap 计算 plus 和 dividedBy (6)")
    public void randomTimeSeriesOracle() {
        Random random = new Random(61);
        for (int trial = 0; trial < 40; trial++) {
            TreeMap<Integer, Double> left = randomSeries(random);
            TreeMap<Integer, Double> right = randomSeries(random);
            TimeSeries a = series(left);
            TimeSeries b = series(right);

            TreeMap<Integer, Double> expectedPlus = new TreeMap<>(left);
            for (Map.Entry<Integer, Double> entry : right.entrySet()) {
                expectedPlus.merge(entry.getKey(), entry.getValue(), Double::sum);
            }
            assertSeries(callPlus(a, b), expectedPlus, COUNT_TOL, "随机 plus 第 " + trial + " 组");

            boolean missing = false;
            for (Integer year : left.keySet()) {
                if (!right.containsKey(year)) {
                    missing = true;
                    break;
                }
            }
            if (missing) {
                try {
                    a.dividedBy(b);
                    fail("随机 dividedBy 第 " + trial + " 组：分母缺年份，应该抛 IllegalArgumentException。");
                } catch (IllegalArgumentException expected) {
                    // spec
                }
            } else {
                TreeMap<Integer, Double> expectedDiv = new TreeMap<>();
                for (Map.Entry<Integer, Double> entry : left.entrySet()) {
                    expectedDiv.put(entry.getKey(), entry.getValue() / right.get(entry.getKey()));
                }
                assertSeries(callDividedBy(a, b), expectedDiv, COUNT_TOL, "随机 dividedBy 第 " + trial + " 组");
            }
        }
    }

    @Test
    @Order(12)
    @Graded(points = 4)
    @DisplayName("NGramMap 不继承其他类，也不新增 public 方法 (4)")
    public void ngramMapShape() {
        if (!NGramMap.class.getSuperclass().equals(Object.class)) {
            fail("NGramMap 不应该继承其他类。现在的父类是 " + NGramMap.class.getSuperclass().getTypeName() + "。");
        }
        checkPublicMethods(NGramMap.class, List.of(
                "countHistory", "totalCountHistory", "weightHistory", "summedWeightHistory"));
        try {
            NGramMap.class.getConstructor(String.class, String.class);
        } catch (NoSuchMethodException e) {
            fail("NGramMap 要有构造函数 NGramMap(String wordHistory, String yearHistory)。");
        }
    }

    @Test
    @Order(13)
    @Graded(points = 8)
    @DisplayName("countHistory 在 size3 上返回 request 的完整历史和闭区间 (8)")
    public void countHistorySize3() {
        NGramMap ngm = map("word_history_size3.csv");
        assertSeries(callCount(ngm, "request"), Map.of(
                2005, 646179.0, 2006, 677820.0, 2007, 697645.0, 2008, 795265.0),
                COUNT_TOL, "countHistory(\"request\")");
        assertSeries(callCount(ngm, "request", 2006, 2007), Map.of(2006, 677820.0, 2007, 697645.0),
                COUNT_TOL, "countHistory(\"request\", 2006, 2007)");
        assertSeries(callCount(ngm, "airport", 2007, 2008), Map.of(2007, 175702.0, 2008, 173294.0),
                COUNT_TOL, "countHistory(\"airport\", 2007, 2008)");
        assertSeries(callCount(ngm, "wandered", 2005, 2005), Map.of(2005, 83769.0),
                COUNT_TOL, "countHistory(\"wandered\", 2005, 2005)");
    }

    @Test
    @Order(14)
    @Graded(points = 6)
    @DisplayName("没有数据时 countHistory 返回空 TimeSeries (6)")
    public void countHistoryMissing() {
        NGramMap small = map("word_history_size3.csv");
        assertSeries(callCount(small, "asdfasdf"), Map.of(), COUNT_TOL, "countHistory(\"asdfasdf\")");
        assertSeries(callCount(small, "request", 1400, 1410), Map.of(), COUNT_TOL,
                "countHistory(\"request\", 1400, 1410)");
        assertSeries(callCount(small, "airport", 2005, 2006), Map.of(), COUNT_TOL,
                "airport 在 2005-2006 没有数据");
    }

    @Test
    @Order(15)
    @Graded(points = 6)
    @DisplayName("countHistory 返回防御性副本 (6)")
    public void countHistoryDefensiveCopy() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries first = callCount(ngm, "request");
        first.put(2006, 1.0);
        first.put(1999, 2.0);
        first.remove(2005);
        TimeSeries second = callCount(ngm, "request");
        assertSeries(second, Map.of(2005, 646179.0, 2006, 677820.0, 2007, 697645.0, 2008, 795265.0),
                COUNT_TOL, "改掉第一次 countHistory 的返回值之后，再查一次");
        TimeSeries ranged = callCount(ngm, "request", 2006, 2007);
        ranged.clear();
        assertSeries(callCount(ngm, "request", 2006, 2007), Map.of(2006, 677820.0, 2007, 697645.0),
                COUNT_TOL, "改掉带年份的 countHistory 返回值之后，再查一次");
    }

    @Test
    @Order(16)
    @Graded(points = 8)
    @DisplayName("totalCountHistory 读 year_history.csv 的第二列 (8)")
    public void totalCountHistory() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries totals = callTotal(ngm);
        TreeMap<Integer, Double> expected = readYearHistory();
        if (totals.size() != expected.size()) {
            fail("totalCountHistory() 应该包含 year_history.csv 里的每一个年份。期望 "
                    + expected.size() + " 年，实际 " + totals.size() + " 年。");
        }
        assertClose(totals.get(1470), 984.0, COUNT_TOL, "totalCountHistory().get(1470)");
        assertClose(totals.get(1999), 22668397698.0, COUNT_TOL, "totalCountHistory().get(1999)");
        assertClose(totals.get(2005), 26609986084.0, COUNT_TOL, "totalCountHistory().get(2005)");
        assertClose(totals.get(2006), 27695491774.0, COUNT_TOL, "totalCountHistory().get(2006)");
        assertClose(totals.get(2019), 22826152232.0, COUNT_TOL, "totalCountHistory().get(2019)");
        if (totals.containsKey(1471)) {
            fail("year_history.csv 没有 1471 年，totalCountHistory 不能补这一年。");
        }
    }

    @Test
    @Order(17)
    @Graded(points = 4)
    @DisplayName("totalCountHistory 返回防御性副本 (4)")
    public void totalCountDefensiveCopy() {
        NGramMap ngm = map("word_history_size4.csv");
        TimeSeries first = callTotal(ngm);
        first.put(1999, 1.0);
        first.clear();
        TimeSeries second = callTotal(ngm);
        assertClose(second.get(1999), 22668397698.0, COUNT_TOL,
                "改掉第一次 totalCountHistory 的返回值之后，再查一次");
    }

    @Test
    @Order(18)
    @Graded(points = 6)
    @DisplayName("官方 NGramMapTest：size4 上 economically 的计数 (6)")
    public void countHistorySize4() {
        NGramMap ngm = map("word_history_size4.csv");
        TimeSeries econ = callCount(ngm, "economically", 2000, 2010);
        assertClose(econ.get(2000), 294258.0, COUNT_TOL, "economically 2000");
        assertClose(econ.get(2010), 222744.0, COUNT_TOL, "economically 2010");
        if (econ.containsKey(1999) || econ.containsKey(2011)) {
            fail("countHistory(\"economically\", 2000, 2010) 只能包含 2000 到 2010。现在是 "
                    + describeSeries(econ) + "。");
        }
        assertClose(callTotal(ngm).get(1999), 22668397698.0, COUNT_TOL, "size4 的 totalCountHistory 1999");
    }

    @Test
    @Order(19)
    @Graded(points = 4)
    @DisplayName("eecs 文件里超过 Integer.MAX_VALUE 的计数不能溢出 (4)")
    public void eecsLargeCounts() {
        NGramMap ngm = map("word_history_eecs.csv");
        assertClose(callCount(ngm, "CS61A").get(2018), 2147483648.0, COUNT_TOL, "CS61A 2018");
        assertClose(callCount(ngm, "CS61B").get(2018), 2147483649.0, COUNT_TOL, "CS61B 2018");
        assertClose(callCount(ngm, "bee").get(2018), 1.0, COUNT_TOL, "bee 2018");
        if (callCount(ngm, "CS61A").get(2018) < 0) {
            fail("CS61A 的计数被存成了会溢出的整数。频率要用能放下 2147483648 的类型。");
        }
    }

    @Test
    @Order(20)
    @Graded(points = 4)
    @DisplayName("带年份的查询包含 startYear 和 endYear (4)")
    public void inclusiveYearRange() {
        NGramMap ngm = map("word_history_size4.csv");
        TimeSeries beach = callCount(ngm, "beach", 2001, 2011);
        assertClose(beach.get(2001), 433047.0, COUNT_TOL, "beach 2001 是区间左端");
        assertClose(beach.get(2011), 729411.0, COUNT_TOL, "beach 2011 是区间右端");
        if (beach.containsKey(2000) || beach.containsKey(2012)) {
            fail("beach 的查询区间是 2001 到 2011，两端之外的年份不能出现。");
        }
        TimeSeries academic = callCount(ngm, "academic", 1999, 2010);
        if (!academic.containsKey(1999) || !academic.containsKey(2010)) {
            fail("academic 在 1999 和 2010 都有数据，闭区间要把这两年算进去。");
        }
    }

    @Test
    @Order(21)
    @Graded(points = 8)
    @DisplayName("weightHistory 用当年频率除以当年总词数 (8)")
    public void weightHistorySize4() {
        NGramMap ngm = map("word_history_size4.csv");
        TimeSeries academic = callWeight(ngm, "academic", 1999, 2010);
        assertClose(academic.get(1999), 969087.0 / 22668397698.0, WEIGHT_TOL, "academic 1999 的权重");
        assertClose(academic.get(2010), 1083727.0 / 26616892238.0, WEIGHT_TOL, "academic 2010 的权重");
        if (academic.containsKey(1998) || academic.containsKey(2011)) {
            fail("weightHistory(\"academic\", 1999, 2010) 不能带上区间外的年份。");
        }
    }

    @Test
    @Order(22)
    @Graded(points = 6)
    @DisplayName("没有数据时 weightHistory 返回空 TimeSeries (6)")
    public void weightHistoryMissing() {
        NGramMap ngm = map("word_history_size3.csv");
        assertSeries(callWeight(ngm, "asdfasdf"), Map.of(), WEIGHT_TOL, "weightHistory(\"asdfasdf\")");
        assertSeries(callWeight(ngm, "airport", 2000, 2006), Map.of(), WEIGHT_TOL,
                "airport 在 2000-2006 没有权重");
        assertSeries(callWeight(ngm, "request", 1990, 1995), Map.of(), WEIGHT_TOL,
                "request 在 1990-1995 没有权重");
    }

    @Test
    @Order(23)
    @Graded(points = 8)
    @DisplayName("weightHistory 的年份范围和 countHistory 一致，不补 0 (8)")
    public void weightHistoryRangeNoZeros() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries wandered = callWeight(ngm, "wandered", 2006, 2007);
        assertSeries(wandered, Map.of(
                2006, 87688.0 / 27695491774.0,
                2007, 108634.0 / 28307904288.0), WEIGHT_TOL, "weightHistory(\"wandered\", 2006, 2007)");
        TimeSeries airport = callWeight(ngm, "airport", 2006, 2007);
        if (airport.containsKey(2006)) {
            fail("airport 在 2006 没有出现，weightHistory 不能给 2006 补 0。现在是 "
                    + describeSeries(airport) + "。");
        }
        assertClose(airport.get(2007), 175702.0 / 28307904288.0, WEIGHT_TOL, "airport 2007 的权重");
    }

    @Test
    @Order(24)
    @Graded(points = 10)
    @DisplayName("summedWeightHistory 覆盖规格里 wandered + airport 的例子 (10)")
    public void summedWeightSpecExample() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries summed = callSummed(ngm, List.of("wandered", "airport"), 2006, 2007);
        assertSeries(summed, Map.of(
                2006, 87688.0 / 27695491774.0,
                2007, (108634.0 + 175702.0) / 28307904288.0), WEIGHT_TOL,
                "summedWeightHistory([wandered, airport], 2006, 2007)");
    }

    @Test
    @Order(25)
    @Graded(points = 6)
    @DisplayName("summedWeightHistory 忽略不存在的词，全部不存在时返回空 (6)")
    public void summedWeightIgnoreMissing() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries mixed = callSummed(ngm, List.of("wandered", "asdfasdf", "airport"), 2006, 2007);
        assertSeries(mixed, Map.of(
                2006, 87688.0 / 27695491774.0,
                2007, (108634.0 + 175702.0) / 28307904288.0), WEIGHT_TOL,
                "中间夹一个不存在的词，结果应和 wandered + airport 一样");
        assertSeries(callSummed(ngm, List.of("nope", "asdfasdf"), 2005, 2008), Map.of(), WEIGHT_TOL,
                "全部是不存在的词");
        assertSeries(callSummed(ngm, List.of(), 2005, 2008), Map.of(), WEIGHT_TOL, "空单词列表");
    }

    @Test
    @Order(26)
    @Graded(points = 6)
    @DisplayName("不带年份的 summedWeightHistory 使用全部年份 (6)")
    public void summedWeightAllYears() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries summed = callSummed(ngm, List.of("airport", "request"));
        TreeMap<Integer, Double> expected = new TreeMap<>();
        expected.put(2005, 646179.0 / 26609986084.0);
        expected.put(2006, 677820.0 / 27695491774.0);
        expected.put(2007, (175702.0 + 697645.0) / 28307904288.0);
        expected.put(2008, (173294.0 + 795265.0) / 28752030034.0);
        assertSeries(summed, expected, WEIGHT_TOL, "summedWeightHistory([airport, request])");
    }

    @Test
    @Order(27)
    @Graded(points = 6)
    @DisplayName("不带年份的 weightHistory 返回这个词出现过的全部年份 (6)")
    public void weightHistoryAllYears() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries request = callWeight(ngm, "request");
        assertSeries(request, Map.of(
                2005, 646179.0 / 26609986084.0,
                2006, 677820.0 / 27695491774.0,
                2007, 697645.0 / 28307904288.0,
                2008, 795265.0 / 28752030034.0), WEIGHT_TOL, "weightHistory(\"request\")");
    }

    @Test
    @Order(28)
    @Graded(points = 12, timeoutMs = 90_000)
    @DisplayName("官方 NGramMapTest：大文件上的 fish、dog 和 summedWeightHistory (12)")
    public void largeFileOfficial() {
        NGramMap ngm = largeMap();
        assertSeries(callCount(ngm, "adopt", 1400, 1410), Map.of(), COUNT_TOL,
                "规格例子：adopt 在 1400-1410 没有数据");
        TimeSeries fishCount = callCount(ngm, "fish", 1850, 1933);
        assertClose(fishCount.get(1865), 136497.0, COUNT_TOL, "fish 1865");
        assertClose(fishCount.get(1922), 444924.0, COUNT_TOL, "fish 1922");
        assertClose(callTotal(ngm).get(1865), 2563919231.0, COUNT_TOL, "1865 年总词数");
        TimeSeries fishWeight = callWeight(ngm, "fish", 1850, 1933);
        assertClose(fishWeight.get(1865), 136497.0 / 2563919231.0, WEIGHT_TOL, "fish 1865 权重");
        assertClose(callCount(ngm, "dog", 1850, 1876).get(1865), 75819.0, COUNT_TOL, "dog 1865");
        TimeSeries fishPlusDog = callSummed(ngm, List.of("fish", "dog"), 1865, 1866);
        assertClose(fishPlusDog.get(1865), (136497.0 + 75819.0) / 2563919231.0, COUNT_TOL,
                "fish + dog 在 1865 的权重");
    }

    @Test
    @Order(29)
    @Graded(points = 5, timeoutMs = 90_000)
    @DisplayName("用 word_history_size14377.csv 构造 NGramMap 要在 60 秒内完成 (5)")
    public void largeFileLoadTime() {
        synchronized (MAP_LOCK) {
            MAPS.remove(largeKey());
        }
        long start = System.nanoTime();
        NGramMap ngm = newMap(dataFile("word_history_size14377.csv"), dataFile("year_history.csv"));
        double seconds = (System.nanoTime() - start) / 1_000_000_000.0;
        synchronized (MAP_LOCK) {
            MAPS.put(largeKey(), ngm);
        }
        if (seconds > 60.0) {
            fail("加载 word_history_size14377.csv 用了 " + String.format("%.1f", seconds)
                    + " 秒。规格要求少于 60 秒。不要用 In.readAllLines 或 readAllStrings。");
        }
        if (callCount(ngm, "fish", 1850, 1933).isEmpty()) {
            fail("大文件加载结束后，countHistory(\"fish\", 1850, 1933) 是空的。");
        }
    }

    @Test
    @Order(30)
    @Graded(points = 4)
    @DisplayName("weightHistory 和 summedWeightHistory 返回防御性副本 (4)")
    public void weightDefensiveCopies() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries weight = callWeight(ngm, "request", 2006, 2007);
        weight.clear();
        assertClose(callWeight(ngm, "request", 2006, 2007).get(2006),
                677820.0 / 27695491774.0, WEIGHT_TOL, "改掉 weightHistory 返回值之后再查");
        TimeSeries summed = callSummed(ngm, List.of("request", "airport"), 2007, 2008);
        summed.put(2007, 1.0);
        assertClose(callSummed(ngm, List.of("request", "airport"), 2007, 2008).get(2007),
                (697645.0 + 175702.0) / 28307904288.0, WEIGHT_TOL,
                "改掉 summedWeightHistory 返回值之后再查");
    }

    @Test
    @Order(31)
    @Graded(points = 4)
    @DisplayName("权重查询不给缺失年份补 0 (4)")
    public void weightNoZeroFill() {
        NGramMap ngm = map("word_history_size3.csv");
        TimeSeries airport = callWeight(ngm, "airport");
        if (airport.containsKey(2005) || airport.containsKey(2006)) {
            fail("airport 从 2007 才出现，weightHistory 不能给更早的年份补 0。现在是 "
                    + describeSeries(airport) + "。");
        }
        TimeSeries summed = callSummed(ngm, List.of("airport"), 2005, 2008);
        if (summed.containsKey(2005) || summed.containsKey(2006)) {
            fail("只有 airport 时，summedWeightHistory 在 2005-2006 应该没有条目。现在是 "
                    + describeSeries(summed) + "。");
        }
    }

    @Test
    @Order(32)
    @Graded(points = 4)
    @DisplayName("HistoryTextHandler 存在，继承 NgordnetQueryHandler，构造函数接收 NGramMap (4)")
    public void historyTextShape() {
        Class<?> type = requireClass("main.HistoryTextHandler", "src/main/HistoryTextHandler.java");
        if (!NgordnetQueryHandler.class.isAssignableFrom(type)) {
            fail("HistoryTextHandler 要 extends NgordnetQueryHandler。");
        }
        try {
            type.getConstructor(NGramMap.class);
        } catch (NoSuchMethodException e) {
            fail("HistoryTextHandler 的构造函数要写成 public HistoryTextHandler(NGramMap map)。");
        }
        checkPublicMethods(type, List.of("handle"));
    }

    @Test
    @Order(33)
    @Graded(points = 8)
    @DisplayName("官方 HistoryTextHandlerTest：request 和 airport 的文本格式 (8)")
    public void historyTextOfficialSmall() {
        NGramMap ngm = map("word_history_size3.csv");
        String actual = handle("main.HistoryTextHandler", ngm,
                new NgordnetQuery(List.of("request", "airport"), 2006, 2007, 0));
        String expected = ""
                + "request: {2006=2.44740192927834E-5, 2007=2.464488338318067E-5}\n"
                + "airport: {2007=6.2068176510855946E-6}\n";
        if (!expected.equals(actual)) {
            fail("HistoryTextHandler 的输出要和官方测试完全一致，包括冒号后的空格和最后的换行。\n"
                    + "期望:\n" + visible(expected) + "\n实际:\n" + visible(actual));
        }
    }

    @Test
    @Order(34)
    @Graded(points = 6, timeoutMs = 90_000)
    @DisplayName("大文件上 cat、dog 的 History (Text) 格式符合规格 (6)")
    public void historyTextCatDogLarge() {
        NGramMap ngm = largeMap();
        String actual = handle("main.HistoryTextHandler", ngm,
                new NgordnetQuery(List.of("cat", "dog"), 2000, 2019, 0));
        if (actual == null) {
            fail("HistoryTextHandler.handle 返回了 null。");
        }
        if (!actual.endsWith("\n")) {
            fail("每一行，包括最后一行，都要以换行结束。");
        }
        String[] lines = actual.split("\n", -1);
        if (lines.length != 3 || !lines[2].isEmpty()) {
            fail("cat 和 dog 应该正好两行。实际是:\n" + visible(actual));
        }
        checkHistoryLine(lines[0], "cat", callWeight(ngm, "cat", 2000, 2019));
        checkHistoryLine(lines[1], "dog", callWeight(ngm, "dog", 2000, 2019));
        assertClose(callWeight(ngm, "cat", 2000, 2019).get(2000),
                426070.0 / 24833816292.0, WEIGHT_TOL, "cat 2000 的权重，用来核对规格里的数量级");
    }

    @Test
    @Order(35)
    @Graded(points = 4)
    @DisplayName("不存在的词输出空 TimeSeries，并且每行都以换行结束 (4)")
    public void historyTextUnknownAndNewlines() {
        NGramMap ngm = map("word_history_size3.csv");
        String actual = handle("main.HistoryTextHandler", ngm,
                new NgordnetQuery(List.of("asdfasdf", "request"), 2005, 2006, 0));
        String expected = "asdfasdf: {}\nrequest: " + callWeight(ngm, "request", 2005, 2006) + "\n";
        if (!expected.equals(actual)) {
            fail("不存在的词应该输出 word: {}，格式仍然是冒号、空格、TimeSeries.toString()、换行。\n"
                    + "期望:\n" + visible(expected) + "\n实际:\n" + visible(actual));
        }
    }

    @Test
    @Order(36)
    @Graded(points = 3)
    @DisplayName("Main 把 History (Text) 注册成 HistoryTextHandler (3)")
    public void mainRegistersHistoryText() {
        String source = readMain();
        if (source.contains("register(\"historytext\", new DummyHistoryTextHandler")) {
            fail("Main 还在注册 DummyHistoryTextHandler。History (Text) 要改成 HistoryTextHandler。");
        }
        if (!source.contains("HistoryTextHandler")) {
            fail("Main.java 里还没有用到 HistoryTextHandler。");
        }
        if (source.contains("static NGramMap") || source.contains("static main.NGramMap")) {
            fail("不要把 NGramMap 做成 static 全局变量。把它传进 HistoryTextHandler 的构造函数。");
        }
    }

    @Test
    @Order(37)
    @Graded(points = 4)
    @DisplayName("HistoryHandler 存在，继承 NgordnetQueryHandler，构造函数接收 NGramMap (4)")
    public void historyShape() {
        Class<?> type = requireClass("main.HistoryHandler", "src/main/HistoryHandler.java");
        if (!NgordnetQueryHandler.class.isAssignableFrom(type)) {
            fail("HistoryHandler 要 extends NgordnetQueryHandler。");
        }
        try {
            type.getConstructor(NGramMap.class);
        } catch (NoSuchMethodException e) {
            fail("HistoryHandler 的构造函数要写成 public HistoryHandler(NGramMap map)。");
        }
        checkPublicMethods(type, List.of("handle"));
    }

    @Test
    @Order(38)
    @Graded(points = 6)
    @DisplayName("HistoryHandler 返回 800x600 的 PNG base64 (6)")
    public void historyReturnsPng() {
        NGramMap ngm = map("word_history_size3.csv");
        String encoded = handle("main.HistoryHandler", ngm,
                new NgordnetQuery(List.of("request", "airport"), 2005, 2008, 0));
        BufferedImage image = decodePng(encoded);
        if (image.getWidth() != Plotter.WIDTH || image.getHeight() != Plotter.HEIGHT) {
            fail("图的尺寸应该是 " + Plotter.WIDTH + "x" + Plotter.HEIGHT
                    + "，实际是 " + image.getWidth() + "x" + image.getHeight() + "。");
        }
    }

    @Test
    @Order(39)
    @Graded(points = 8)
    @DisplayName("HistoryHandler 画出的图和 Plotter 按 weightHistory 画出来的一致 (8)")
    public void historyMatchesPlotter() {
        NGramMap ngm = map("word_history_size3.csv");
        List<String> words = List.of("request", "wandered");
        NgordnetQuery query = new NgordnetQuery(words, 2005, 2008, 0);
        String actual = handle("main.HistoryHandler", ngm, query);
        String expected = plot(ngm, words, 2005, 2008);
        assertSameImage(decodePng(actual), decodePng(expected),
                "HistoryHandler 应该按查询里的单词顺序，画出这些词的 weightHistory。");
        String dummy = dummyPlot();
        if (sameImage(decodePng(actual), decodePng(dummy))) {
            fail("HistoryHandler 还在画 DummyHistoryHandler 的抛物线和正弦波。");
        }
    }

    @Test
    @Order(40)
    @Graded(points = 4)
    @DisplayName("不同查询画出不同的图 (4)")
    public void historyUnknownAndDistinct() {
        NGramMap ngm = map("word_history_size3.csv");
        String request = handle("main.HistoryHandler", ngm,
                new NgordnetQuery(List.of("request"), 2005, 2008, 0));
        String airport = handle("main.HistoryHandler", ngm,
                new NgordnetQuery(List.of("airport"), 2005, 2008, 0));
        String both = handle("main.HistoryHandler", ngm,
                new NgordnetQuery(List.of("request", "airport"), 2005, 2008, 0));
        if (sameImage(decodePng(request), decodePng(airport))) {
            fail("只查 request 和只查 airport，画出来的图应该不同。");
        }
        if (sameImage(decodePng(request), decodePng(both))) {
            fail("只查 request 和同时查 request、airport，画出来的图应该不同。");
        }
        assertSameImage(decodePng(both), decodePng(plot(ngm, List.of("request", "airport"), 2005, 2008)),
                "同时查 request 和 airport 时，图要和 Plotter 按这两个词的 weightHistory 画出来的一致。");
    }

    @Test
    @Order(41)
    @Graded(points = 3)
    @DisplayName("Main 把 History 注册成 HistoryHandler (3)")
    public void mainRegistersHistory() {
        String source = readMain();
        if (source.contains("register(\"history\", new DummyHistoryHandler")) {
            fail("Main 还在注册 DummyHistoryHandler。History 要改成 HistoryHandler。");
        }
        if (!source.contains("HistoryHandler")) {
            fail("Main.java 里还没有用到 HistoryHandler。");
        }
    }

    private static NGramMap map(String wordFile) {
        String key = wordFile;
        synchronized (MAP_LOCK) {
            NGramMap cached = MAPS.get(key);
            if (cached != null) {
                return cached;
            }
        }
        NGramMap created = newMap(dataFile(wordFile), dataFile("year_history.csv"));
        synchronized (MAP_LOCK) {
            MAPS.putIfAbsent(key, created);
            return MAPS.get(key);
        }
    }

    private static NGramMap largeMap() {
        synchronized (MAP_LOCK) {
            NGramMap cached = MAPS.get(largeKey());
            if (cached != null) {
                return cached;
            }
        }
        return map("word_history_size14377.csv");
    }

    private static String largeKey() {
        return "word_history_size14377.csv";
    }

    private static NGramMap newMap(String words, String years) {
        try {
            return new NGramMap(words, years);
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("new NGramMap(\"" + words + "\", \"" + years + "\") 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callCount(NGramMap ngm, String word) {
        try {
            return requireSeries(ngm.countHistory(word), "countHistory(\"" + word + "\")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("countHistory(\"" + word + "\") 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callCount(NGramMap ngm, String word, int start, int end) {
        try {
            return requireSeries(ngm.countHistory(word, start, end),
                    "countHistory(\"" + word + "\", " + start + ", " + end + ")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("countHistory(\"" + word + "\", " + start + ", " + end + ") 抛了 "
                    + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callTotal(NGramMap ngm) {
        try {
            return requireSeries(ngm.totalCountHistory(), "totalCountHistory()");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("totalCountHistory() 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callWeight(NGramMap ngm, String word) {
        try {
            return requireSeries(ngm.weightHistory(word), "weightHistory(\"" + word + "\")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("weightHistory(\"" + word + "\") 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callWeight(NGramMap ngm, String word, int start, int end) {
        try {
            return requireSeries(ngm.weightHistory(word, start, end),
                    "weightHistory(\"" + word + "\", " + start + ", " + end + ")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("weightHistory(\"" + word + "\", " + start + ", " + end + ") 抛了 "
                    + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callSummed(NGramMap ngm, Collection<String> words) {
        try {
            return requireSeries(ngm.summedWeightHistory(words), "summedWeightHistory(" + words + ")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("summedWeightHistory(" + words + ") 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callSummed(NGramMap ngm, Collection<String> words, int start, int end) {
        try {
            return requireSeries(ngm.summedWeightHistory(words, start, end),
                    "summedWeightHistory(" + words + ", " + start + ", " + end + ")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("summedWeightHistory(" + words + ", " + start + ", " + end + ") 抛了 "
                    + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callPlus(TimeSeries left, TimeSeries right) {
        try {
            return requireSeries(left.plus(right), "plus");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("plus 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries callDividedBy(TimeSeries left, TimeSeries right) {
        try {
            return requireSeries(left.dividedBy(right), "dividedBy");
        } catch (AssertionError e) {
            throw e;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Throwable thrown) {
            fail("dividedBy 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static List<Integer> callYears(TimeSeries ts) {
        try {
            List<Integer> years = ts.years();
            if (years == null) {
                fail("years() 返回了 null。空的时候也要返回空列表。");
            }
            return years;
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("years() 抛了 " + describe(thrown) + "。");
            return List.of();
        }
    }

    private static List<Double> callData(TimeSeries ts) {
        try {
            List<Double> data = ts.data();
            if (data == null) {
                fail("data() 返回了 null。空的时候也要返回空列表。");
            }
            return data;
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("data() 抛了 " + describe(thrown) + "。");
            return List.of();
        }
    }

    private static TimeSeries newCopy(TimeSeries ts, int start, int end) {
        try {
            return requireSeries(new TimeSeries(ts, start, end),
                    "new TimeSeries(ts, " + start + ", " + end + ")");
        } catch (AssertionError e) {
            throw e;
        } catch (Throwable thrown) {
            fail("new TimeSeries(ts, " + start + ", " + end + ") 抛了 " + describe(thrown) + "。");
            return null;
        }
    }

    private static TimeSeries requireSeries(TimeSeries ts, String label) {
        if (ts == null) {
            fail(label + " 返回了 null。没有数据时也要返回空 TimeSeries。");
        }
        return ts;
    }

    private static TimeSeries series(Map<Integer, Double> values) {
        TimeSeries ts = new TimeSeries();
        ts.putAll(values);
        return ts;
    }

    private static TreeMap<Integer, Double> snapshot(TimeSeries ts) {
        return new TreeMap<>(ts);
    }

    private static TreeMap<Integer, Double> randomSeries(Random random) {
        TreeMap<Integer, Double> values = new TreeMap<>();
        int n = random.nextInt(5);
        for (int i = 0; i < n; i++) {
            int year = 1990 + random.nextInt(8);
            double value = 1.0 + random.nextInt(9);
            values.put(year, value);
        }
        return values;
    }

    private static void assertSeries(TimeSeries actual, Map<Integer, Double> expected,
                                     double tol, String label) {
        if (actual == null) {
            fail(label + " 的结果是 null。");
        }
        if (actual.size() != expected.size()) {
            fail(label + " 的年份数量不对。期望 " + expected.size() + " 个，实际 " + actual.size()
                    + " 个。期望 " + expected + "，实际 " + describeSeries(actual) + "。");
        }
        for (Map.Entry<Integer, Double> entry : expected.entrySet()) {
            if (!actual.containsKey(entry.getKey())) {
                fail(label + " 缺少年份 " + entry.getKey() + "。实际 " + describeSeries(actual) + "。");
            }
            assertClose(actual.get(entry.getKey()), entry.getValue(), tol,
                    label + " 在 " + entry.getKey() + " 年");
        }
        List<Integer> years = callYears(actual);
        List<Double> data = callData(actual);
        if (!years.equals(new ArrayList<>(actual.keySet()))) {
            fail(label + " 之后，years() 应该等于这个 TimeSeries 的全部年份。years()=" + years
                    + "，实际键=" + actual.keySet() + "。");
        }
        if (data.size() != years.size()) {
            fail(label + " 之后，data() 的长度要和 years() 一样。");
        }
        for (int i = 0; i < years.size(); i++) {
            assertClose(data.get(i), actual.get(years.get(i)), COUNT_TOL,
                    label + " 的 data() 第 " + i + " 项");
        }
    }

    private static void assertListEquals(List<?> expected, List<?> actual, String label) {
        if (!expected.equals(actual)) {
            fail(label + " 期望 " + expected + "，实际 " + actual + "。");
        }
    }

    private static void assertClose(Double actual, double expected, double tol, String label) {
        if (actual == null) {
            fail(label + " 是 null，期望 " + expected + "。");
        }
        if (Math.abs(actual - expected) > tol) {
            fail(label + " 期望 " + expected + "，实际 " + actual + "。");
        }
    }

    private static void checkPublicMethods(Class<?> type, List<String> allowed) {
        List<String> extras = new ArrayList<>();
        for (Method method : type.getDeclaredMethods()) {
            if (method.isSynthetic() || !Modifier.isPublic(method.getModifiers())) {
                continue;
            }
            if (!allowed.contains(method.getName())) {
                extras.add(method.getName());
            }
        }
        if (!extras.isEmpty()) {
            fail(type.getSimpleName() + " 不能新增 public 方法。多出来的是 " + extras + "。");
        }
    }

    private static Class<?> requireClass(String name, String path) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException e) {
            fail("还没有 " + path + "。规格要求在 main 包里创建这个类。");
            return null;
        }
    }

    private static String handle(String className, NGramMap ngm, NgordnetQuery query) {
        Class<?> type = requireClass(className, "src/main/" + className.substring(className.lastIndexOf('.') + 1) + ".java");
        try {
            Constructor<?> constructor = type.getConstructor(NGramMap.class);
            Object handler = constructor.newInstance(ngm);
            Method method = type.getMethod("handle", NgordnetQuery.class);
            Object result = method.invoke(handler, query);
            if (!(result instanceof String text)) {
                fail(className + ".handle 应该返回 String。");
                return null;
            }
            return text;
        } catch (InvocationTargetException wrapped) {
            Throwable cause = wrapped.getCause() == null ? wrapped : wrapped.getCause();
            fail(className + ".handle 抛了 " + describe(cause) + "。");
            return null;
        } catch (ReflectiveOperationException e) {
            fail("没法调用 " + className + "： " + describe(e) + "。");
            return null;
        }
    }

    private static void checkHistoryLine(String line, String word, TimeSeries expected) {
        String prefix = word + ": ";
        if (!line.startsWith(prefix)) {
            fail("这一行要以 \"" + prefix + "\" 开头。实际是 " + line);
        }
        String body = line.substring(prefix.length());
        if (!body.equals(expected.toString())) {
            fail(word + " 这一行应该直接使用 TimeSeries.toString()。\n期望 " + prefix + expected
                    + "\n实际 " + line);
        }
    }

    private static String plot(NGramMap ngm, List<String> words, int start, int end) {
        List<TimeSeries> series = new ArrayList<>();
        for (String word : words) {
            series.add(callWeight(ngm, word, start, end));
        }
        try {
            XYChart chart = Plotter.generateTimeSeriesChart(words, series);
            return Plotter.encodeChartAsString(chart);
        } catch (Throwable thrown) {
            fail("用 Plotter 画参考图时抛了 " + describe(thrown) + "。先确认 TimeSeries.years() 和 data() 能用。");
            return null;
        }
    }

    private static String dummyPlot() {
        TimeSeries parabola = new TimeSeries();
        TimeSeries sine = new TimeSeries();
        for (int year = 1400; year < 1500; year++) {
            parabola.put(year, (year - 1450.0) * (year - 1450.0) + 3);
            sine.put(year, 1000 + 500 * Math.sin(year / 100.0 * 2 * Math.PI));
        }
        XYChart chart = Plotter.generateTimeSeriesChart(
                List.of("parabola", "sine wave"), List.of(parabola, sine));
        return Plotter.encodeChartAsString(chart);
    }

    private static BufferedImage decodePng(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            fail("HistoryHandler 应该返回 base64 图片字符串。");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null) {
                fail("HistoryHandler 的返回值能 base64 解码，但不是图片。");
            }
            return image;
        } catch (IllegalArgumentException e) {
            fail("HistoryHandler 的返回值不是合法的 base64。开头是: " + preview(encoded));
            return null;
        } catch (Exception e) {
            fail("没法把 HistoryHandler 的返回值读成 PNG：" + describe(e) + "。");
            return null;
        }
    }

    private static void assertSameImage(BufferedImage actual, BufferedImage expected, String label) {
        if (!sameImage(actual, expected)) {
            fail(label);
        }
    }

    private static boolean sameImage(BufferedImage left, BufferedImage right) {
        if (left.getWidth() != right.getWidth() || left.getHeight() != right.getHeight()) {
            return false;
        }
        for (int y = 0; y < left.getHeight(); y++) {
            for (int x = 0; x < left.getWidth(); x++) {
                if (left.getRGB(x, y) != right.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static TreeMap<Integer, Double> readYearHistory() {
        TreeMap<Integer, Double> totals = new TreeMap<>();
        try {
            for (String line : Files.readAllLines(Path.of(dataFile("year_history.csv")), StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(",");
                totals.put(Integer.parseInt(parts[0].trim()), Double.parseDouble(parts[1].trim()));
            }
        } catch (Exception e) {
            fail("读不了 year_history.csv：" + e.getMessage());
        }
        return totals;
    }

    private static String dataFile(String name) {
        Path dir = dataDir();
        Path file = dir.resolve(name);
        if (!Files.isRegularFile(file)) {
            fail("找不到数据文件 " + file + "。先按规格把 NGrams 数据放到 src/data。");
        }
        return file.toString();
    }

    private static Path dataDir() {
        if (dataDir != null) {
            return dataDir;
        }
        Path[] candidates = {
                Path.of("src/data"),
                Path.of("data"),
                Path.of("proj4a/src/data"),
                Path.of("proj4a/data")
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate.resolve("year_history.csv"))) {
                dataDir = candidate;
                return dataDir;
            }
        }
        fail("找不到 year_history.csv。请在 proj4a 模块目录运行，并确认 src/data 里有数据文件。");
        return Path.of("src/data");
    }

    private static String readMain() {
        Path[] candidates = {
                Path.of("src/main/Main.java"),
                Path.of("main/Main.java"),
                Path.of("proj4a/src/main/Main.java")
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                try {
                    return Files.readString(candidate, StandardCharsets.UTF_8);
                } catch (Exception e) {
                    fail("读不了 " + candidate + "：" + e.getMessage());
                }
            }
        }
        fail("找不到 Main.java。请在 proj4a 模块目录运行。");
        return "";
    }

    private static String describeSeries(TimeSeries ts) {
        if (ts == null) {
            return "null";
        }
        return ts.toString();
    }

    private static String describe(Throwable thrown) {
        String message = thrown.getMessage();
        if (message == null || message.isBlank()) {
            return thrown.getClass().getSimpleName();
        }
        return thrown.getClass().getSimpleName() + ": " + message;
    }

    private static String visible(String text) {
        return text.replace("\n", "\\n\n");
    }

    private static String preview(String text) {
        return text.length() <= 40 ? text : text.substring(0, 40) + "...";
    }

    private static void fail(String message) {
        throw new AssertionError(message);
    }
}
