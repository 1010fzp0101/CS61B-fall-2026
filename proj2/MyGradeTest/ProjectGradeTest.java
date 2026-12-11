/**
 * Project 2 总分，满分 100。
 *
 * <p>比例来自规格：实现 93.33%，测试覆盖 6.67%。
 * 实现里再分成 Adding 25%、isEmpty/size 3.33%、get 3.33%、Removing 25%、
 * Memory 16.67%、Object methods 20%。两边都是 100 时总分是 100。
 *
 * <p>在 IntelliJ 里打开 {@code proj2}，运行 {@code ProjectGradeTest}。
 * 工作目录要是 {@code proj2} 这个模块目录。
 *
 * <p>规格：https://fa26.datastructur.es/projects/proj2/
 */
public class ProjectGradeTest {
    public static void main(String[] args) {
        int impl = Project2BGradeTest.score();
        System.out.println();
        int coverage = Project2AGradeTest.score();
        System.out.println();

        int total = (impl * 9333 + coverage * 667 + 5000) / 10000;
        System.out.println("=".repeat(72));
        System.out.printf("实现:      %3d / 100%n", impl);
        System.out.printf("测试覆盖:  %3d / 100%n", coverage);
        System.out.printf("Project 2: %3d / 100%n", total);
        System.out.println("实现占 93.33%，测试覆盖占 6.67%。两边都是 100 时总分是 100。");
        if (total != 100) {
            System.exit(1);
        }
    }
}
