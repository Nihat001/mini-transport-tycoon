package com.transporttycoon.engine;

import com.transporttycoon.model.map.GameMap;
import com.transporttycoon.model.tile.Tile;

import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * A* path-finder for the road network.
 *
 * <p>Finds the shortest path between two tile positions by traversing tiles that
 * have roads. The start and end tiles are always included in the search even if
 * they don't have a road, so vehicles can move from a stop onto the road network
 * and reach the destination stop tile.</p>
 *
 * <p>Movement is restricted to the four cardinal directions (no diagonals).</p>
 *
 * @author Kanan
 * 
 */
public class PathFinder {

    private static final int[][] DIRECTIONS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private PathFinder() {
        // utility class
    }

    /**
     * Finds the shortest path on the road network between two tile positions.
     *
     * <p>The returned list contains {@code [x, y]} coordinate arrays for each
     * waypoint from start (inclusive) to end (inclusive).  If no path can be
     * found an empty list is returned.  If start equals end a single-element
     * list is returned.</p>
     *
     * @param startX start tile x-coordinate
     * @param startY start tile y-coordinate
     * @param endX   destination tile x-coordinate
     * @param endY   destination tile y-coordinate
     * @param map    the game map used to check road presence and bounds
     * @return ordered list of {@code [x, y]} waypoints, or empty if unreachable
     * @throws IllegalArgumentException if {@code map} is {@code null}
     */
    public static List<int[]> findPath(int startX, int startY, int endX, int endY, GameMap map) {
        if (map == null) {
            throw new IllegalArgumentException("Map cannot be null");
        }

        if (startX == endX && startY == endY) {
            return Collections.singletonList(new int[]{endX, endY});
        }

        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(n -> n.f));
        Map<Long, Node> visited = new HashMap<>();
        Set<Long> closed = new HashSet<>();

        Node startNode = new Node(startX, startY, 0.0, heuristic(startX, startY, endX, endY), null);
        long startKey = key(startX, startY);
        open.add(startNode);
        visited.put(startKey, startNode);

        while (!open.isEmpty()) {
            Node current = open.poll();
            long currentKey = key(current.x, current.y);

            if (closed.contains(currentKey)) {
                continue;
            }
            closed.add(currentKey);

            if (current.x == endX && current.y == endY) {
                return reconstructPath(current);
            }

            for (int[] dir : DIRECTIONS) {
                int nx = current.x + dir[0];
                int ny = current.y + dir[1];

                if (!map.isInsideBounds(nx, ny)) {
                    continue;
                }

                long nKey = key(nx, ny);
                if (closed.contains(nKey)) {
                    continue;
                }

                // Allow movement only through road tiles or the destination tile
                boolean isDestination = (nx == endX && ny == endY);
                if (!isDestination && !map.hasRoad(nx, ny)) {
                    continue;
                }

                double newG = current.g + terrainCost(nx, ny, map);
                Node existing = visited.get(nKey);
                if (existing == null || newG < existing.g) {
                    Node next = new Node(nx, ny, newG, heuristic(nx, ny, endX, endY), current);
                    visited.put(nKey, next);
                    open.add(next);
                }
            }
        }

        return Collections.emptyList();
    }

    /**
     * Returns the traversal cost for entering the tile at (x, y).
     *
     * <p>The cost is inversely proportional to the tile's speed modifier so that
     * slower terrain (e.g. forest at 0.7×) produces a higher cost and the A*
     * algorithm favours faster routes over merely shorter ones.</p>
     */
    private static double terrainCost(int x, int y, GameMap map) {
        Tile tile = map.getTile(x, y);
        if (tile == null) {
            return 1.0;
        }
        double speed = tile.getSpeedModifier();
        return (speed > 0.0) ? 1.0 / speed : Double.MAX_VALUE;
    }

    private static double heuristic(int x1, int y1, int x2, int y2) {
        return Math.abs(x1 - x2) + Math.abs(y1 - y2);
    }

    private static long key(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    private static List<int[]> reconstructPath(Node end) {
        LinkedList<int[]> path = new LinkedList<>();
        Node current = end;
        while (current != null) {
            path.addFirst(new int[]{current.x, current.y});
            current = current.parent;
        }
        return path;
    }

    private static final class Node {
        final int x;
        final int y;
        final double g;
        final double f;
        final Node parent;

        Node(int x, int y, double g, double h, Node parent) {
            this.x = x;
            this.y = y;
            this.g = g;
            this.f = g + h;
            this.parent = parent;
        }
    }
}
