package main;

import edu.princeton.cs.algs4.RedBlackBST;

import java.util.*;

/**
 * Here is the graph to store the information read from WordNet data file.
 * What the map contains is the id of some string, and the ids of its hyponyms.
 */
public class AdjacencyListDG {
    Map<Integer, List<Integer>> nodes;

    public AdjacencyListDG() {
        nodes = new HashMap<>();
    }

    public boolean contains(int id) {
        return nodes.containsKey(id);
    }

    public List<Integer> getHyponyms(int id) {
        if (contains(id)) {
            return nodes.get(id);
        }
        return new ArrayList<>();
    }

    public void add(int id) {
        nodes.put(id, new ArrayList<>());
    }

    public void add(int id, List<Integer> hyponyms) {
        if (contains(id)) {
            List<Integer> child = nodes.get(id);
            child.addAll(hyponyms);
            return;
        }
        if (hyponyms == null) {
            nodes.put(id, new ArrayList<>());
            return;
        }
        nodes.put(id, new ArrayList<>(hyponyms));
    }

}
