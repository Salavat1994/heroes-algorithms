package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private static final Comparator<Unit> BY_ATTACK =
            Comparator.comparingInt(Unit::getBaseAttack).reversed();

    // UPDATED: игра заполняет это поле по имени, а тест может передать свой журнал.
    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
    }

    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = printBattleLog;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        Side player = new Side(playerArmy);
        Side computer = new Side(computerArmy);
        while (player.alive > 0 && computer.alive > 0) {
            long healthBefore = player.prepareRound() + computer.prepareRound();
            while (player.alive > 0 && computer.alive > 0) {
                if (player.turns.isEmpty() && computer.turns.isEmpty()) break;
                takeTurn(player, computer);
                if (player.alive > 0 && computer.alive > 0) takeTurn(computer, player);
            }
            // ADDED: полный раунд без урона и потерь завершает тупиковый бой.
            if (player.health() + computer.health() == healthBefore) return;
        }
    }

    private void takeTurn(Side side, Side enemy) throws InterruptedException {
        while (!side.turns.isEmpty()) {
            Unit actor = side.turns.removeFirst();
            if (!actor.isAlive()) continue;
            Unit target = actor.getProgram() == null ? null : actor.getProgram().attack();
            if (target != null && !target.isAlive()) enemy.alive--;
            if (!actor.isAlive()) side.alive--;
            if (printBattleLog != null) printBattleLog.printBattleLog(actor, target);
            return;
        }
    }

    // ADDED: локальные очереди сохраняют исходные списки для отрисовки игры.
    private static final class Side {
        private final List<Unit> units = new ArrayList<>();
        private final ArrayDeque<Unit> turns = new ArrayDeque<>();
        private int alive;

        Side(Army army) {
            for (Unit unit : army.getUnits()) {
                if (unit != null && unit.isAlive()) units.add(unit);
            }
            alive = units.size();
        }

        long prepareRound() {
            units.removeIf(unit -> !unit.isAlive());
            units.sort(BY_ATTACK);
            turns.addAll(units);
            return health();
        }

        long health() {
            long sum = 0;
            for (Unit unit : units) {
                if (unit.isAlive()) sum += unit.getHealth();
            }
            return sum;
        }
    }
}
