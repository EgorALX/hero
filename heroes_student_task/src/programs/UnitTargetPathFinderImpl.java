package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayDeque;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int[][] DIRECTIONS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int startX = attackUnit.getxCoordinate();
        int startY = attackUnit.getyCoordinate();
        int endX = targetUnit.getxCoordinate();
        int endY = targetUnit.getyCoordinate();

        boolean[][] visited = new boolean[WIDTH][HEIGHT];
        for (Unit unit : existingUnitList) {
            if (unit.isAlive() && unit != targetUnit) {
                visited[unit.getxCoordinate()][unit.getyCoordinate()] = true;
            }
        }

        Edge[][] previous = new Edge[WIDTH][HEIGHT];
        Queue<Edge> queue = new ArrayDeque<>();
        queue.add(new Edge(startX, startY));
        visited[startX][startY] = true;

        while (!queue.isEmpty()) {
            Edge current = queue.remove();
            if (current.getX() == endX && current.getY() == endY) {
                return buildPath(current, previous);
            }

            for (int[] direction : DIRECTIONS) {
                int x = current.getX() + direction[0];
                int y = current.getY() + direction[1];
                if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || visited[x][y]) {
                    continue;
                }
                visited[x][y] = true;
                previous[x][y] = current;
                queue.add(new Edge(x, y));
            }
        }
        return List.of();
    }

    private List<Edge> buildPath(Edge current, Edge[][] previous) {
        LinkedList<Edge> path = new LinkedList<>();
        while (current != null) {
            path.addFirst(current);
            current = previous[current.getX()][current.getY()];
        }
        return path;
    }
}
