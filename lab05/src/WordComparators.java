import java.util.Comparator;
import java.util.List;

public class WordComparators {

    /** Returns a comparator that orders strings by the number of lowercase 'x' characters (ascending). */
    public static Comparator<String> getXComparator() {
        class xCompare implements Comparator<String> {
            @Override
            public int compare(String s1, String s2) {
                int c1 = 0, c2 = 0;
                for (int i = 0; i < s1.length(); ++i) {
                    if (s1.charAt(i) == 'x') {
                        c1 += 1;
                    }
                }
                for (int i = 0; i < s2.length(); ++i) {
                    if (s2.charAt(i) == 'x') {
                        c2 += 1;
                    }
                }
                return Double.compare(c1, c2);
            }
        }
        return new xCompare();
    }

    /** Returns a comparator that orders strings by the count of the given character (ascending). */
    public static Comparator<String> getCharComparator(char c) {
        class charCompare implements Comparator<String> {
            @Override
            public int compare(String s1, String s2) {
                int c1 = 0, c2 = 0;
                for (int i = 0; i < s1.length(); ++i) {
                    if (s1.charAt(i) == c) {
                        c1 += 1;
                    }
                }
                for (int i = 0; i < s2.length(); ++i) {
                    if (s2.charAt(i) == c) {
                        c2 += 1;
                    }
                }
                return Double.compare(c1, c2);
            }
        }
        return new charCompare();
    }

    /** Returns a comparator that orders strings by the total count of the given characters (ascending). */
    public static Comparator<String> getCharListComparator(List<Character> chars) {
        class charListCompare implements Comparator<String> {
            @Override
            public int compare(String s1, String s2) {
                int c1 = 0, c2 = 0;
                for (int i = 0; i < s1.length(); ++i) {
                    if (chars.contains(s1.charAt(i))) {
                        c1 += 1;
                    }
                }
                for (int i = 0; i < s2.length(); ++i) {
                    if (chars.contains(s2.charAt(i))) {
                        c2 += 1;
                    }
                }
                return Double.compare(c1, c2);
            }
        }
        return new charListCompare();
    }
}
