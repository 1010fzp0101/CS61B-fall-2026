/**
 * Project 1 总分。1A、1B 各自 100 分，总分也是 100。
 *
 * <p>作业原文里 1A 是 60 分、1B 是 120 分，所以总分按 60:120 折算。
 * 两边都是 100 才记满分。
 *
 * <pre>
 * cd proj1
 * javac -encoding UTF-8 -cp ../../library-fa26/'*' -d out src/Deque61B.java MyGradeTest/*.java
 * java -cp out:../../library-fa26/'*' ProjectGradeTest
 * </pre>
 *
 * 单独看某一部分时，运行 {@link Project1AGradeTest} 或 {@link Project1BGradeTest}。
 */
public class ProjectGradeTest {
    public static void main(String[] args) {
        int partA = Project1AGradeTest.score();
        System.out.println();
        int partB = Project1BGradeTest.score();
        System.out.println();

        int weighted = (int) Math.round(partA * 60.0 / 180.0 + partB * 120.0 / 180.0);
        int total = (partA == 100 && partB == 100) ? 100 : Math.min(weighted, 99);

        System.out.println("=".repeat(72));
        System.out.printf("Project 1A: %3d / 100%n", partA);
        System.out.printf("Project 1B: %3d / 100%n", partB);
        System.out.printf("Project 1:  %3d / 100%n", total);
        System.out.println("总分按作业分值折算：1A 占 60，1B 占 120。两边都是 100 才记满分。");
        if (total != 100) {
            System.exit(1);
        }
    }
}
