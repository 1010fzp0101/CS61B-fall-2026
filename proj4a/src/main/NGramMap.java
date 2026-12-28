package main;

import edu.princeton.cs.algs4.In;

import java.sql.Time;
import java.util.Collection;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

import static main.TimeSeries.MAX_YEAR;
import static main.TimeSeries.MIN_YEAR;

/**
 * An object that provides utility methods for making queries on the
 * Google NGrams dataset (or a subset thereof).
 *
 * An NGramMap stores pertinent data from a "words file" and a "counts
 * file". It is not a map in the strict sense, but it does provide additional
 * functionality.
 *
 * @author Josh Hug
 */
public class NGramMap {

    private static class WordOfYear {

        public static wordOfYearComparator NAME_COMPARATOR = new wordOfYearComparator();

        public String word;
        public int year;
        WordOfYear(String word, int year) {
            this.word = word;
            this.year = year;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (o instanceof WordOfYear ob) {
                return ob.word.equals(word) && ob.year == year;
            }
            return false;
        }

        public static class wordOfYearComparator implements Comparator<WordOfYear> {
            @Override
            public int compare(WordOfYear o1, WordOfYear o2) {
                int com = Integer.compare(o1.year, o2.year);
                if (com == 0) {
                    return o1.word.compareTo(o2.word);
                }
                return com;
            }
        }
    }

    private final Map<WordOfYear, Double> wordHistory;
    private final Map<Integer, Double> yearHistory;

    /**
     * Constructs an NGramMap from WORDHISTORYFILENAME and YEARHISTORYFILENAME.
     */
    public NGramMap(String wordHistoryFilename, String yearHistoryFilename) {
        wordHistory = new TreeMap<>(WordOfYear.NAME_COMPARATOR);
        yearHistory = new TimeSeries();
        In wordHistoryIn = new In(wordHistoryFilename);
        In yearHistoryIn = new In(yearHistoryFilename);
        while (!wordHistoryIn.isEmpty()) {
            String nextLine = wordHistoryIn.readLine();
            String[] splitLine = nextLine.split("\t");
            WordOfYear word = new WordOfYear(splitLine[0], Integer.parseInt(splitLine[1]));
            wordHistory.put(word, Double.parseDouble(splitLine[2]));
        }
        while (!yearHistoryIn.isEmpty()) {
            String nextLine = yearHistoryIn.readLine();
            String[] splitLine = nextLine.split(",");
            yearHistory.put(Integer.parseInt(splitLine[0]), Double.parseDouble(splitLine[1]));
        }
    }

    /**
     * Provides the history of WORD between STARTYEAR and ENDYEAR, inclusive of both ends. The
     * returned TimeSeries should be a copy, not a link to this NGramMap's TimeSeries. In other
     * words, changes made to the object returned by this function should not also affect the
     * NGramMap. This is also known as a "defensive copy". If the word is not in the data files,
     * returns an empty TimeSeries.
     */
    public TimeSeries countHistory(String word, int startYear, int endYear) {
        TimeSeries ts = new TimeSeries();
        for (int i = startYear; i <= endYear; ++i) {
            WordOfYear w = new WordOfYear(word, i);
            if (wordHistory.containsKey(w)) {
                ts.put(w.year, wordHistory.get(w));
            }
        }
        return ts;
    }

    /**
     * Provides the history of WORD. The returned TimeSeries should be a copy, not a link to this
     * NGramMap's TimeSeries. In other words, changes made to the object returned by this function
     * should not also affect the NGramMap. This is also known as a "defensive copy". If the word
     * is not in the data files, returns an empty TimeSeries.
     */
    public TimeSeries countHistory(String word) {
        TimeSeries ts = new TimeSeries();
        for (Map.Entry<WordOfYear, Double> entry : wordHistory.entrySet()) {
            String w = entry.getKey().word;
            int year = entry.getKey().year;
            if (w.equals(word)) {
                ts.put(year, entry.getValue());
            }
        }
        return ts;
    }

    /**
     * Returns a defensive copy of the total number of words recorded per year in all volumes.
     */
    public TimeSeries totalCountHistory() {
        TimeSeries ts = new TimeSeries();
        ts.putAll(yearHistory);
        return ts;
    }

    /**
     * Provides a TimeSeries containing the relative frequency per year of WORD between STARTYEAR
     * and ENDYEAR, inclusive of both ends. If the word is not in the data files, returns an empty
     * TimeSeries.
     */
    public TimeSeries weightHistory(String word, int startYear, int endYear) {
        TimeSeries ts = new TimeSeries();
        for (int i = startYear; i <= endYear; ++i) {
            WordOfYear w = new WordOfYear(word, i);
            if (wordHistory.containsKey(w)) {
                ts.put(i, wordHistory.get(w) / yearHistory.get(i));
            }
        }
        return ts;
    }

    /**
     * Provides a TimeSeries containing the relative frequency per year of WORD compared to all
     * words recorded in that year. If the word is not in the data files, returns an empty
     * TimeSeries.
     */
    public TimeSeries weightHistory(String word) {
        TimeSeries ts = new TimeSeries();
        for (Map.Entry<WordOfYear, Double> entry : wordHistory.entrySet()) {
            String w = entry.getKey().word;
            int year = entry.getKey().year;
            if (w.equals(word)) {
                ts.put(year, entry.getValue() / yearHistory.get(year));
            }
        }
        return ts;
    }

    /**
     * Provides the summed relative frequency per year of all words in WORDS between STARTYEAR and
     * ENDYEAR, inclusive of both ends. If a word does not exist in this time frame, ignore it
     * rather than throwing an exception.
     */
    public TimeSeries summedWeightHistory(Collection<String> words,
                                          int startYear, int endYear) {
        TimeSeries ts = new TimeSeries();
        for (String word : words) {
            TimeSeries tss = weightHistory(word, startYear, endYear);
            ts = ts.plus(tss);
        }
        return ts;
    }

    /**
     * Returns the summed relative frequency per year of all words in WORDS. If a word does not
     * exist in this time frame, ignore it rather than throwing an exception.
     */
    public TimeSeries summedWeightHistory(Collection<String> words) {
        TimeSeries ts = new TimeSeries();
        for (String word : words) {
            TimeSeries tss = weightHistory(word);
            ts = ts.plus(tss);
        }
        return ts;
    }

}
