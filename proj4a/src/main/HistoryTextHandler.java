package main;

import browser.NgordnetQuery;
import browser.NgordnetQueryHandler;

import java.util.List;

public class HistoryTextHandler extends NgordnetQueryHandler {
    NGramMap map;

    public HistoryTextHandler(NGramMap map) {
        this.map = map;
    }

    @Override
    public String handle(NgordnetQuery q) {
        List<String> words = q.words();
        int startYear = q.startYear();
        int endYear = q.endYear();
        StringBuilder response = new StringBuilder();

        for (String word : words) {
            TimeSeries ts = map.weightHistory(word, startYear, endYear);
            response.append(word).append(": ");
            response.append(ts.toString()).append('\n');
        }
        return response.toString();
    }

}
