import java.util.LinkedList;
import java.util.List;

/**
 * Discussion 01, question 2.
 *
 * Java equivalents of the Python list operations in the worksheet:
 *
 *     List<String> lst = new ArrayList<>();   lst = []
 *     lst.add("zero");                        lst.append("zero")
 *     lst.set(0, "zed");                      lst[0] = "zed"
 *     lst.get(0);                             lst[0]
 *     lst.size();                             len(lst)
 *     lst.contains("one");                    "one" in lst
 *     for (String elem : lst) { ... }         for elem in lst: ...
 */
public class ListExercises {

    /**
     * Returns a new list of the items that appear in both L1 and L2.
     * Keep the order of L1. Do not add the same item twice.
     * Do not use retainAll.
     *
     *     rlist = []
     *     for x in L1:
     *         if x in L2 and x not in rlist:
     *             rlist.append(x)
     *     return rlist
     */
    public static List<Integer> common(List<Integer> L1, List<Integer> L2) {
        List<Integer> rlist = new LinkedList<>();
        for (int x : L1) {
            if (L2.contains(x) && !rlist.contains(x)) {
                rlist.add(x);
            }
        }
        return rlist;
    }

    /**
     * Capitalizes every string in L, in place.
     * "cat".toUpperCase() returns "CAT".
     *
     *     for i in range(len(L)):
     *         s = L[i]
     *         L[i] = s.upper()
     */
    public static void capitalize(List<String> L) {
        for (int i = 0; i < L.size(); ++i) {
            L.set(i, L.get(i).toUpperCase());
        }
    }
}
