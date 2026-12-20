package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27;
    private static final int HEIGHT = 21;
    private static final int FREE = -1;
    private static final int BLOCKED = -2;

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        if (!onBoard(attackUnit) || !onBoard(targetUnit)) return new ArrayList<>();
        int start = index(attackUnit);
        int goal = index(targetUnit);
        int[] parent = new int[WIDTH * HEIGHT];
        Arrays.fill(parent, FREE);
        for (Unit unit : existingUnitList) {
            if (onBoard(unit) && unit.isAlive()) parent[index(unit)] = BLOCKED;
        }
        parent[start] = start;
        if (start == goal) return restore(parent, goal);
        parent[goal] = FREE;

        // ADDED: свободный путь с шагами к цели достигает нижней границы длины.
        List<Edge> direct = directPath(attackUnit, targetUnit, parent);
        if (direct != null) return direct;

        // ADDED: BFS по восьми соседям. Отмечаем клетку до добавления в очередь.
        int[] queue = new int[parent.length];
        int head = 0;
        int tail = 0;
        queue[tail++] = start;
        while (head < tail) {
            int cell = queue[head++];
            int x = cell % WIDTH;
            int y = cell / WIDTH;
            for (int ny = Math.max(0, y - 1); ny <= Math.min(HEIGHT - 1, y + 1); ny++) {
                for (int nx = Math.max(0, x - 1); nx <= Math.min(WIDTH - 1, x + 1); nx++) {
                    int next = ny * WIDTH + nx;
                    if (parent[next] != FREE) continue;
                    parent[next] = cell;
                    if (next == goal) return restore(parent, goal);
                    queue[tail++] = next;
                }
            }
        }
        return new ArrayList<>();
    }

    private static List<Edge> directPath(Unit start, Unit end, int[] board) {
        int x = start.getxCoordinate();
        int y = start.getyCoordinate();
        List<Edge> path = new ArrayList<>();
        path.add(new Edge(x, y));
        while (x != end.getxCoordinate() || y != end.getyCoordinate()) {
            x += Integer.compare(end.getxCoordinate(), x);
            y += Integer.compare(end.getyCoordinate(), y);
            if (board[y * WIDTH + x] == BLOCKED) return null;
            path.add(new Edge(x, y));
        }
        return path;
    }

    private static List<Edge> restore(int[] parent, int cell) {
        List<Edge> path = new ArrayList<>();
        while (true) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
            if (parent[cell] == cell) break;
            cell = parent[cell];
        }
        Collections.reverse(path);
        return path;
    }

    private static boolean onBoard(Unit unit) {
        return unit != null && unit.getxCoordinate() >= 0 && unit.getxCoordinate() < WIDTH
                && unit.getyCoordinate() >= 0 && unit.getyCoordinate() < HEIGHT;
    }

    private static int index(Unit unit) {
        return unit.getyCoordinate() * WIDTH + unit.getxCoordinate();
    }
}
