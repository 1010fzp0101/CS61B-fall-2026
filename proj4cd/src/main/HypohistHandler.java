package main;

import browser.NgordnetQuery;
import browser.NgordnetQueryHandler;
import browser.Plotter;
import org.knowm.xchart.XYChart;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class HypohistHandler extends NgordnetQueryHandler {
    WordNet wordNet;
    NGramMap map;

    public HypohistHandler(WordNet wordNet, NGramMap map) {
        this.wordNet = wordNet;
        this.map = map;
    }

    @Override
    public String handle(NgordnetQuery q) {
        ArrayList<TimeSeries> ts = new ArrayList<>();
        List<String> words = q.words();
        int startYear = q.startYear();
        int endYear = q.endYear();
        int k = q.k();
        List<String> list = new ArrayList<>();

        if (k == 0) {
            Set<String> result = new TreeSet<>();
            result = wordNet.getHyponyms(words);
            list.addAll(result);
        } else {
            list = wordNet.getHyponyms(words, startYear, endYear, k);
        }

        for (String word : list) {
            TimeSeries tss = map.weightHistory(word, startYear, endYear);
            ts.add(tss);
        }

        XYChart chart = Plotter.generateTimeSeriesChart(list, ts);
        return Plotter.encodeChartAsString(chart);
    }
}
