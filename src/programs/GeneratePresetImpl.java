package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int ROWS = 21;
    private static final int COLUMNS = 3;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        Army army = new Army();
        if (maxPoints <= 0) return army;

        // ADDED: сортируем копию, сохраняя порядок шаблонов в игре.
        List<Unit> types = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit != null && unit.getCost() > 0 && unit.getCost() <= maxPoints) {
                types.add(unit);
            }
        }
        types.sort(GeneratePresetImpl::compareEfficiency);

        Set<String> usedTypes = new HashSet<>();
        int remaining = maxPoints;
        for (Unit type : types) {
            if (!usedTypes.add(type.getUnitType())) continue;
            int count = Math.min(TYPE_LIMIT, remaining / type.getCost());
            for (int i = 1; i <= count; i++) {
                int cell = army.getUnits().size();
                if (cell == ROWS * COLUMNS) break;
                // ADDED: сначала заполняем переднюю колонку, затем тыл.
                int x = COLUMNS - 1 - cell / ROWS;
                int y = cell % ROWS;
                army.getUnits().add(new Unit(type.getUnitType() + " " + i, type.getUnitType(),
                        type.getHealth(), type.getBaseAttack(), type.getCost(), type.getAttackType(),
                        copy(type.getAttackBonuses()), copy(type.getDefenceBonuses()), x, y));
                remaining -= type.getCost();
            }
            if (remaining == 0 || army.getUnits().size() == ROWS * COLUMNS) break;
        }
        army.setPoints(maxPoints - remaining);
        return army;
    }

    private static int compareEfficiency(Unit a, Unit b) {
        // ADDED: сравниваем дроби без округления и переполнения int.
        int byAttack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                (long) a.getBaseAttack() * b.getCost());
        if (byAttack != 0) return byAttack;
        return Long.compare((long) b.getHealth() * a.getCost(), (long) a.getHealth() * b.getCost());
    }

    private static Map<String, Double> copy(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
