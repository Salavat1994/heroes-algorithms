import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;
import programs.GeneratePresetImpl;
import programs.SimulateBattleImpl;
import programs.SuitableForAttackUnitsFinderImpl;
import programs.UnitTargetPathFinderImpl;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public class HeroesTest {
    public static void main(String[] args) throws InterruptedException {
        generation();
        targets();
        paths();
        turns();
        drawAndLosses();
        load();
        System.out.println("OK: generation, targets, paths, turns, draw and losses, load");
    }

    private static Unit unit(String type, int hp, int attack, int cost, int x, int y) {
        return new Unit(type, type, hp, attack, cost, "Close combat", Map.of(), Map.of(), x, y);
    }

    private static Unit at(int x, int y) {
        return unit("Knight", 30, 5, 50, x, y);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void generation() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Unit knight = at(0, 0);
        Unit swordsman = unit("Swordsman", 20, 4, 40, 0, 0);
        List<Unit> types = List.of(swordsman, knight, unit("Pikeman", 15, 3, 30, 0, 0),
                unit("Archer", 10, 2, 20, 0, 0));
        Army army = generator.generate(types, 1500);
        check(army.getPoints() == 1500 && army.getUnits().size() == 42, "full army");
        check(army.getUnits().get(0).getUnitType().equals("Knight"), "health tie-break");
        Set<String> names = new HashSet<>();
        Set<Integer> cells = new HashSet<>();
        int spent = 0;
        for (Unit u : army.getUnits()) {
            int x = u.getxCoordinate(), y = u.getyCoordinate();
            check(x >= 0 && x < 3 && y >= 0 && y < 21, "deployment zone");
            check(cells.add(x * 21 + y) && names.add(u.getName()), "duplicate");
            spent += u.getCost();
        }
        check(spent == army.getPoints(), "cost");
        check(generator.generate(List.of(knight, knight), 2000).getUnits().size() == 11, "limit");
        check(generator.generate(types, 19).getUnits().isEmpty(), "insufficient budget");
        check(generator.generate(types, 0).getPoints() == 0, "zero budget");
        Unit fast = unit("Fast", 1, 6, 40, 0, 0);
        check(generator.generate(List.of(knight, fast), 50).getPoints() == 40, "attack ratio");
        army.getUnits().get(0).getAttackBonuses().put("test", 1.0);
        check(army.getUnits().get(1).getAttackBonuses().isEmpty(), "independent copies");
    }

    private static void targets() {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        for (boolean left : List.of(true, false)) {
            int x = left ? 0 : 26, step = left ? 1 : -1;
            Unit rear = at(x, 0), front = at(x + step, 0), other = at(x, 20);
            Unit far = at(x + 2 * step, 20);
            List<List<Unit>> columns = List.of(List.of(rear, other), List.of(front), List.of(far));
            check(finder.getSuitableUnits(columns, left).equals(List.of(other, front, far)), "cover");
            front.setAlive(false);
            check(finder.getSuitableUnits(columns, left).equals(List.of(rear, other, far)), "dead cover");
            check(finder.getSuitableUnits(List.of(List.of(), List.of(front)), left).isEmpty(), "no targets");
        }
    }

    private static void paths() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit a = at(0, 0), b = at(2, 2), wall = at(1, 1);
        List<Edge> path = finder.getTargetPath(a, b, List.of(a, b, wall));
        check(path.size() == 4, "shortest detour");
        check(path.get(0).getX() == 0 && path.get(0).getY() == 0
                && path.get(3).getX() == 2 && path.get(3).getY() == 2, "endpoints");
        for (int i = 1; i < path.size(); i++) {
            Edge p = path.get(i - 1), q = path.get(i);
            check(q.getX() != 1 || q.getY() != 1, "obstacle");
            check(Math.max(Math.abs(p.getX() - q.getX()), Math.abs(p.getY() - q.getY())) == 1, "step");
        }
        check(finder.getTargetPath(a, b, List.of(wall, at(1, 0), at(0, 1))).isEmpty(), "blocked");
        wall.setAlive(false);
        check(finder.getTargetPath(a, b, List.of(wall)).size() == 3, "diagonal");
        check(finder.getTargetPath(a, a, List.of(a)).size() == 1, "same cell");
        check(finder.getTargetPath(a, at(26, 20), List.of()).size() == 27, "opposite corners");
    }

    private static void action(Unit actor, Supplier<Unit> attack) {
        actor.setProgram(new Program(actor, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        });
    }

    private static Unit kill(Unit victim) {
        victim.setAlive(false);
        return victim;
    }

    private static void turns() throws InterruptedException {
        Unit first = at(1, 1), last = at(1, 2), extra = at(1, 3);
        last.setBaseAttack(2);
        extra.setBaseAttack(1);
        Unit deadBeforeTurn = at(2, 1), survivor = at(2, 2);
        survivor.setBaseAttack(3);
        List<Unit> log = new ArrayList<>();
        action(first, () -> kill(deadBeforeTurn.isAlive() ? deadBeforeTurn : survivor));
        action(deadBeforeTurn, () -> { throw new AssertionError("dead unit attacked"); });
        action(survivor, () -> null);
        action(last, () -> null);
        action(extra, () -> null);
        new SimulateBattleImpl((u, t) -> log.add(u)).simulate(
                new Army(List.of(extra, last, first)), new Army(List.of(survivor, deadBeforeTurn)));
        check(log.equals(List.of(first, survivor, last, extra, first)), "two rounds and unequal teams");
    }

    private static void drawAndLosses() throws InterruptedException {
        Unit a = at(0, 0), b = at(26, 0);
        Army one = new Army(List.of(a)), two = new Army(List.of(b));
        List<Unit> log = new ArrayList<>();
        SimulateBattleImpl battle = new SimulateBattleImpl((u, t) -> log.add(u));
        action(a, () -> null);
        action(b, () -> null);
        battle.simulate(one, new Army());
        check(log.isEmpty(), "empty enemy");
        battle.simulate(one, two);
        check(log.equals(List.of(a, b)), "round without targets");
        log.clear();
        action(a, () -> { kill(a); return kill(b); });
        battle.simulate(one, two);
        check(log.equals(List.of(a)) && !a.isAlive() && !b.isAlive(), "simultaneous deaths");
    }

    private static void load() throws InterruptedException {
        Army left = new Army(), right = new Army();
        for (int i = 0; i < 10_000; i++) {
            Unit a = at(0, 0), b = at(26, 0);
            a.setBaseAttack((i * 17) % 101);
            action(a, () -> kill(b));
            action(b, () -> null);
            left.getUnits().add(a);
            right.getUnits().add(b);
        }
        new SimulateBattleImpl().simulate(left, right);
        check(right.getUnits().stream().noneMatch(Unit::isAlive), "large armies");
    }
}
