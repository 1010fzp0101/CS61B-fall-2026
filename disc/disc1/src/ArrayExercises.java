import java.util.LinkedList;
import java.util.List;

/**
 * Discussion 01, question 4.
 *
 * Returns a new array containing only the positive integers from L.
 * Positive means strictly greater than 0. Keep their original order.
 * Do not modify L.
 */
public class ArrayExercises {
    public static int[] filterPositive(List<Integer> L) {
        int size = 0;
        List<Integer> tmp = new LinkedList<>();
        for (int i : L) {
            if (i > 0) {
                tmp.add(i);
            }
        }
        int[] arr = new int[tmp.size()];
        for (int i = 0; i < tmp.size(); ++i) {
            arr[i] = tmp.get(i);
        }
        return arr;
    }
}
