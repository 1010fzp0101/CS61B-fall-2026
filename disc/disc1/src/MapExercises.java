import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.LinkedList;

/**
 * Discussion 01, question 3.
 *
 * Java equivalents of the Python dict operations in the worksheet:
 *
 *     Map<String, String> map = new HashMap<>();   d = {}
 *     map.put("hello", "hi");                      d["hello"] = "hi"
 *     map.get("hello");                            d["hello"]
 *     map.size();                                  len(d)
 *     map.containsKey("hello");                    "hello" in d
 *     for (String key : map.keySet()) { ... }      for key in d.keys(): ...
 */
public class MapExercises {

    /**
     * Each integer x in L becomes a key. The value is a list, without
     * duplicates, of every integer in L that is strictly less than x.
     * Order does not matter.
     *
     *     def build_less_than_map(L):
     *         result = {}
     *         for x in L:
     *             if x not in result:
     *                 result[x] = []
     *             for y in L:
     *                 if y < x:
     *                     if y not in result[x]:
     *                         result[x].append(y)
     *         return result
     *
     *     L = [4, 1, 3, 3]
     *     # 1 -> []
     *     # 3 -> [1]
     *     # 4 -> [1, 3]
     */
    public static Map<Integer, List<Integer>> buildLessThanMap(List<Integer> L) {
        Map<Integer, List<Integer>> result = new HashMap<>();
        for (int x : L)  {
            if (!result.containsKey(x)) {
                result.put(x, new LinkedList<>());
            }
            for (int y : L) {
                if (y < x) {
                    if (!result.get(x).contains(y)) {
                        result.get(x).add(y);
                    }
                }
            }
        }
        return result;
    }
}
