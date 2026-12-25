package lab9algorithms;

import lab9lib.Lab9Graph;

import java.util.*;

/** Breadth first search on a Lab9Graph from a single start node.
 *
 *  All of the work happens in the constructor, which runs the search and
 *  records what it finds. The query methods then just read off the answers.
 *  Unlike Lab9DFS, no instance variables are provided: decide what you need
 *  to record and add it yourself. Add the neighbors of each node to the
 *  queue in the order given by g.neighbors(). */
public class Lab9BFS {
    private final Lab9Graph g;
    private final Set<String> marked = new HashSet<>();
    private final Map<String, String> edgeTo = new HashMap<>();
    private final Map<String, Integer> distTo = new HashMap();
    private final List<String> order = new ArrayList<>();

    /** Runs breadth first search on g starting from start.
     *  Throws IllegalArgumentException if start is not a node of g. */
    public Lab9BFS(Lab9Graph g, String start) {
        if (!g.nodes().contains(start)) {
            throw new IllegalArgumentException("no such node: " + start);
        }
        this.g = g;
        List<String> fringe = new ArrayList<>();
        for (String node : g.nodes()) {
            distTo.put(node, -1);
        }
        fringe.addLast(start);
        distTo.put(start, 0);
        marked.add(start);
        bfsHelper(fringe);
    }

    private void bfsHelper(List<String> fringe) {
        if (fringe.isEmpty()) {
            return;
        }
        String v = fringe.removeFirst();
        order.addLast(v);
        for (String w : g.neighbors(v)) {
            if (!marked.contains(w)) {
                marked.add(w);
                fringe.addLast(w);
                edgeTo.put(w, v);
                distTo.put(w, distTo.get(v) + 1);
            }
        }
        bfsHelper(fringe);
    }

    /** Returns true if s was reached by the search, i.e. there is a path
     *  from start to s. Throws IllegalArgumentException if s is not a node
     *  of the graph. */
    public boolean reachable(String s) {
        if (!g.nodes().contains(s)) {
            throw new IllegalArgumentException("no such node: " + s);
        }
        return marked.contains(s);
    }

    /** Returns the distance from start to s, i.e. the number of edges on a
     *  shortest path from start to s, or -1 if s is not reachable from
     *  start. The distance to start itself is 0. Throws
     *  IllegalArgumentException if s is not a node of the graph. */
    public int distTo(String s) {
        if (!g.nodes().contains(s)) {
            throw new IllegalArgumentException("no such node: " + s);
        }
        return distTo.get(s);
    }

    /** Returns the BFS order of the nodes reachable from start: the order
     *  in which nodes were removed from the queue. The first node in the
     *  list is always start. */
    public List<String> order() {
        List<String> list = new ArrayList<>();
        for (String s : order) {
            list.addLast(s);
        }
        return list;
    }
}
