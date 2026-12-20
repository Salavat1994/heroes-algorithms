package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // ADDED: биты в каждой строке обозначают занятые столбцы поля шириной 27 клеток.
        int[] occupied = new int[21];
        List<Unit> targets = new ArrayList<>();
        for (List<Unit> column : unitsByRow) {
            if (column == null) continue;
            for (Unit unit : column) {
                if (unit == null || !unit.isAlive()) continue;
                int x = unit.getxCoordinate();
                int y = unit.getyCoordinate();
                if (x < 0 || x >= 27 || y < 0 || y >= occupied.length) continue;
                occupied[y] |= 1 << x;
                targets.add(unit);
            }
        }

        // ADDED: у левой армии противник справа, у правой слева.
        int direction = isLeftArmyTarget ? 1 : -1;
        targets.removeIf(unit -> {
            int neighbor = unit.getxCoordinate() + direction;
            return neighbor >= 0 && neighbor < 27
                    && (occupied[unit.getyCoordinate()] & (1 << neighbor)) != 0;
        });
        return targets;
    }
}
