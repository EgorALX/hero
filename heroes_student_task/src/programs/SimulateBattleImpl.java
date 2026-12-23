package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog;

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> players = new ArrayList<>(playerArmy.getUnits());
        List<Unit> computers = new ArrayList<>(computerArmy.getUnits());

        Comparator<Unit> byAttack = Comparator.comparingInt(Unit::getBaseAttack).reversed();
        players.sort(byAttack);
        computers.sort(byAttack);

        long health = totalHealth(players) + totalHealth(computers);
        while (true) {
            players.removeIf(unit -> !unit.isAlive());
            computers.removeIf(unit -> !unit.isAlive());
            if (players.isEmpty() || computers.isEmpty()) {
                return;
            }

            playRound(players, computers);

            long remainingHealth = totalHealth(players) + totalHealth(computers);
            if (remainingHealth == health) {
                return;
            }
            health = remainingHealth;
        }
    }

    private void playRound(List<Unit> players, List<Unit> computers) throws InterruptedException {
        int playerIndex = 0;
        int computerIndex = 0;
        int playersAlive = players.size();
        int computersAlive = computers.size();
        boolean playerTurn = true;

        while (playerIndex < players.size() || computerIndex < computers.size()) {
            if (playerIndex == players.size()) {
                playerTurn = false;
            } else if (computerIndex == computers.size()) {
                playerTurn = true;
            }

            Unit attacker = playerTurn ? players.get(playerIndex++) : computers.get(computerIndex++);
            if (!attacker.isAlive()) {
                continue;
            }

            Unit target = attacker.getProgram().attack();
            if (printBattleLog != null) {
                printBattleLog.printBattleLog(attacker, target);
            }

            if (target != null && target != attacker && !target.isAlive()) {
                if (playerTurn) {
                    computersAlive--;
                } else {
                    playersAlive--;
                }
                if (playersAlive == 0 || computersAlive == 0) {
                    return;
                }
            }
            playerTurn = !playerTurn;
        }
    }

    private long totalHealth(List<Unit> units) {
        long health = 0;
        for (Unit unit : units) {
            if (unit.isAlive()) {
                health += unit.getHealth();
            }
        }
        return health;
    }
}
