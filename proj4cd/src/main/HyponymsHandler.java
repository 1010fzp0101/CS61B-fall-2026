package main;

import browser.NgordnetQuery;
import browser.NgordnetQueryHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class HyponymsHandler extends NgordnetQueryHandler {
    WordNet wordNet;

    public HyponymsHandler(WordNet wordNet) {
        this.wordNet = wordNet;
    }

    /* the member list below is just for test */
    public List<String> ll = new ArrayList<>();

    @Override
    public String handle(NgordnetQuery q) {
        List<String> words = q.words();
        int startYear = q.startYear();
        int endYear = q.endYear();
        int k = q.k();

        if (k == 0) {
            Set<String> result;
            result = wordNet.getHyponyms(words);
            return result.toString();
        }

        List<String> list = wordNet.getHyponyms(words, startYear, endYear, k);
        ll = list;
        return list.toString();
    }

}
