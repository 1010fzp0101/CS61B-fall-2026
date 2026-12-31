/**
 * Project 4C/4D 本地评分入口，满分 500（4C 350 + 4D 150）。
 *
 * <p>分别跑 {@link Project4CGradeTest} 和 {@link Project4DGradeTest}。
 * 只做 4C 时运行 {@code Project4CGradeTest}；做 4D 时运行 {@code Project4DGradeTest}。
 *
 * <p>规格：
 * https://fa26.datastructur.es/proj4/proj4c/
 * https://fa26.datastructur.es/proj4/proj4d/
 *
 * <p>在 IntelliJ 里打开 {@code proj4cd}，运行本类，或分别运行 C / D 的测试。
 * 工作目录用模块目录。数据文件在 {@code data}。
 */
public class Project4CDGradeTest {
    private static final int MAX_SCORE = 500;

    public static void main(String[] args) {
        if (score() != MAX_SCORE) {
            System.exit(1);
        }
    }

    public static int score() {
        System.out.println("规格: https://fa26.datastructur.es/proj4/proj4c/");
        System.out.println("规格: https://fa26.datastructur.es/proj4/proj4d/");
        System.out.println("本地分数按 4C 350 + 4D 150 拆。也可以分别运行 Project4CGradeTest 和 Project4DGradeTest。");
        System.out.println("只有一个单词的查询要包含自身；多个单词的查询按 hyponym 交集，查询词是否出现要看它是不是所有查询词的 hyponym。");
        System.out.println("大小写碰撞时，任一拼写都算对，并且不检查单词顺序。");
        System.out.println("k!=0 的结果按出现次数排序，通常从高到低；次数相同的词谁先谁后都可以。不必按字母序。");
        System.out.println("Gradescope 才是正式分数。");
        System.out.println();
        int c = Project4CGradeTest.score();
        System.out.println();
        int d = Project4DGradeTest.score();
        int earned = c + d;
        System.out.println();
        System.out.println("合计 " + earned + " / " + MAX_SCORE + "  (4C " + c + "/350, 4D " + d + "/150)");
        return earned;
    }
}
