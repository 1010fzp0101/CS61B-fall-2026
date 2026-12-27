package lab10algorithms;

import lab10lib.ExtrinsicMinPQ;
import lab10lib.Lab10Graph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Computes shortest paths from a single source node of a Lab10Graph using
 *  Dijkstra's algorithm, treating each edge weight as a distance.
 *
 *  All of the work happens in the constructor, which builds the shortest
 *  paths tree and records it in the instance variables below. The three
 *  query methods then just read off the answers. ExtrinsicMinPQ (provided)
 *  is the priority queue you'll want for the fringe: it supports
 *  changePriority, which Dijkstra's relies on. */
public class Lab10Dijkstras {
    private final String source;
    /** The best known distance from source to each node. Integer.MAX_VALUE
     *  means "not reached (yet)". */
    private final Map<String, Integer> distTo = new HashMap<>();
    /** The node we came from on the best known path to each node. */
    private final Map<String, String> edgeTo = new HashMap<>();

    /** Runs Dijkstra's algorithm on g starting from source.
     *  Throws IllegalArgumentException if source is not a node of g. */
    public Lab10Dijkstras(Lab10Graph g, String source) {
        if (!g.nodes().contains(source)) {
            throw new IllegalArgumentException("no such node: " + source);
        }
        this.source = source;

        /* 
           To get you started: every node begins in the fringe. The source
           has distance 0 and every other node has "infinite" distance,
           which we represent with Integer.MAX_VALUE. Dijkstra's then
           repeatedly removes the closest node and relaxes its edges.
           */
        ExtrinsicMinPQ fringe = new ExtrinsicMinPQ();
        for (String node : g.nodes()) {
            distTo.put(node, Integer.MAX_VALUE);
            fringe.add(node, Integer.MAX_VALUE);
        }
        distTo.put(source, 0);
        fringe.changePriority(source, 0);

        dijkstraHelper(fringe, g);

    }

    private void dijkstraHelper(ExtrinsicMinPQ pq, Lab10Graph g) {
        if (pq.size() == 0) {
            return;
        }
        String v = pq.removeSmallest();
        for (String w : g.neighbors(v)) {
            int distance = distTo.get(v) + g.edgeWeight(v, w);
            if (distance < distTo.get(w)) {
                pq.changePriority(w, distance);
                distTo.put(w, distance);
                edgeTo.put(w, v);
            }
        }
        dijkstraHelper(pq, g);
    }


    /** Returns true if there is a path from the source to v. The source
     *  always has a path to itself. */
    public boolean hasPathTo(String v) {
        if (v.equals(source)) {
            return true;
        }
        return edgeTo.containsKey(v);
    }

    /** Returns the total weight of the shortest path from the source to v.
     *  Throws IllegalArgumentException if there is no path to v. */
    public int distTo(String v) {
        if (!hasPathTo(v)) {
            throw new IllegalArgumentException("no such node: " + v);
        }
        return distTo.get(v);
    }

    /** Returns the shortest path from the source to v as a list of nodes,
     *  starting with the source and ending with v. The path to the source
     *  itself is the one-element list [source].
     *  Throws IllegalArgumentException if there is no path to v. */
    public List<String> shortestPathTo(String v) {
        if (!hasPathTo(v)) {
            throw new IllegalArgumentException("v is not reachable");
        }
        List<String> path = new ArrayList<>();
        while (edgeTo.containsKey(v)) {
            path.addFirst(v);
            v = edgeTo.get(v);
        }
        path.addFirst(v);
        return path;
    }
}
