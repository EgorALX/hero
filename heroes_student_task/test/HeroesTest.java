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

public class HeroesTest {
    public static void main(String[] args) throws InterruptedException {
        testArmy();
        testTargets(true);
        testTargets(false);
        testPath();
        testTurnOrder();
        testSeveralRounds();
        testNoTargets();
        testDeathsInOneRound();
        testLargeArmy();
        testTwoLargeArmies();
        System.out.println("Все проверки пройдены");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static Unit unit(String name, int health, int attack, int cost, int x, int y) {
        return new Unit(name, name, health, attack, cost, "Close combat", Map.of(), Map.of(), x, y);
    }

    private static void testArmy() {
        GeneratePresetImpl generator = new GeneratePresetImpl();
        Unit knight = unit("Knight", 30, 5, 50, 0, 0);
        Unit archer = unit("Archer", 10, 2, 20, 0, 0);
        List<Unit> types = List.of(archer, unit("Pikeman", 15, 3, 30, 0, 0),
                unit("Swordsman", 20, 4, 40, 0, 0), knight);

        Army army = generator.generate(types, 1500);
        check(army.getPoints() == 1500, "Бюджет использован не полностью");
        check(army.getUnits().get(0).getUnitType().equals("Knight"), "Не учтено здоровье за очко");
        check(generator.generate(types, 19).getUnits().isEmpty(), "Недостаточно очков");
        check(generator.generate(List.of(archer, archer), 1500).getUnits().size() == 11, "Лимит типа");
        Unit strong = unit("A", 5, 6, 50, 0, 0);
        Army small = generator.generate(List.of(knight, archer, strong), 70);
        check(small.getUnits().get(0).getUnitType().equals("A"), "Атака важнее здоровья");
        check(small.getPoints() == 70, "Не использован остаток бюджета");

        Set<String> cells = new HashSet<>();
        Set<String> names = new HashSet<>();
        int cost = 0;
        for (Unit u : army.getUnits()) {
            int x = u.getxCoordinate();
            int y = u.getyCoordinate();
            check(x >= 0 && x < 3 && y >= 0 && y < 21, "За пределами поля");
            check(cells.add(x + "," + y), "Два бойца в одной клетке");
            check(names.add(u.getName()), "Имена совпали");
            cost += u.getCost();
        }
        check(cost == army.getPoints(), "Неверная стоимость армии");
    }

    private static void testTargets(boolean leftArmy) {
        SuitableForAttackUnitsFinderImpl finder = new SuitableForAttackUnitsFinderImpl();
        int x = leftArmy ? 0 : 26;
        int step = leftArmy ? 1 : -1;
        Unit back = unit("A", 10, 2, 20, x, 3);
        Unit middle = unit("B", 10, 2, 20, x + step, 3);
        Unit front = unit("C", 10, 2, 20, x + 2 * step, 3);
        Unit diagonal = unit("D", 10, 2, 20, x + step, 4);

        List<List<Unit>> gap = List.of(List.of(back), List.of(diagonal), List.of(front));
        List<Unit> targets = finder.getSuitableUnits(gap, leftArmy);
        check(targets.size() == 3 && targets.containsAll(List.of(back, diagonal, front)),
                "Через пустую клетку и по диагонали прикрытия нет");

        List<List<Unit>> line = List.of(List.of(back), List.of(middle), List.of(front));
        check(finder.getSuitableUnits(line, leftArmy).equals(List.of(front)),
                "В сплошном ряду доступен только передний боец");
        middle.setAlive(false);
        targets = finder.getSuitableUnits(line, leftArmy);
        check(targets.size() == 2 && targets.containsAll(List.of(back, front)), "Погибший закрыл цель");
        check(finder.getSuitableUnits(List.of(List.of(), List.of(middle)), leftArmy).isEmpty(),
                "Нет живых целей");
    }

    private static void testPath() {
        UnitTargetPathFinderImpl finder = new UnitTargetPathFinderImpl();
        Unit start = unit("A", 10, 2, 20, 0, 0);
        Unit end = unit("B", 10, 2, 20, 2, 2);
        Unit obstacle = unit("C", 10, 2, 20, 1, 1);
        List<Unit> units = new ArrayList<>(List.of(start, end, obstacle));
        List<Edge> path = finder.getTargetPath(start, end, units);
        check(path.size() == 4, "Кратчайший обход препятствия занимает три шага");
        check(path.get(0).getX() == 0 && path.get(0).getY() == 0, "Начало пути");
        check(path.get(3).getX() == 2 && path.get(3).getY() == 2, "Конец пути");
        for (Edge step : path) {
            check(step.getX() != 1 || step.getY() != 1, "Путь проходит через препятствие");
        }

        units.add(unit("D", 10, 2, 20, 0, 1));
        units.add(unit("E", 10, 2, 20, 1, 0));
        check(finder.getTargetPath(start, end, units).isEmpty(), "Выход заблокирован");
        obstacle.setAlive(false);
        check(finder.getTargetPath(start, end, units).size() == 3, "Проход по диагонали");
        check(finder.getTargetPath(start, start, units).size() == 1, "Старт совпадает с целью");
    }

    private static void setAttack(Unit attacker, Unit target, List<String> turns) {
        attacker.setProgram(new Program(attacker, null, null, null) {
            @Override
            public Unit attack() {
                turns.add(unit.getName());
                if (target == null || !target.isAlive()) {
                    return null;
                }
                target.setHealth(target.getHealth() - unit.getBaseAttack());
                target.setAlive(target.getHealth() > 0);
                return target;
            }
        });
    }

    private static void testTurnOrder() throws InterruptedException {
        List<String> turns = new ArrayList<>();
        Unit a = unit("A", 10, 5, 50, 24, 0);
        Unit b = unit("B", 10, 2, 20, 25, 0);
        Unit c = unit("C", 5, 5, 50, 1, 0);
        Unit d = unit("D", 2, 3, 30, 2, 0);
        setAttack(a, c, turns);
        setAttack(b, d, turns);
        setAttack(c, a, turns);
        setAttack(d, b, turns);
        new SimulateBattleImpl().simulate(new Army(List.of(b, a)), new Army(List.of(d, c)));
        check(turns.equals(List.of("A", "D", "B")), "Погибший боец занял чужой ход");
    }

    private static void testSeveralRounds() throws InterruptedException {
        List<String> turns = new ArrayList<>();
        Unit a = unit("A", 10, 3, 30, 24, 0);
        Unit b = unit("B", 10, 2, 20, 25, 0);
        Unit c = unit("C", 8, 1, 10, 1, 0);
        setAttack(a, c, turns);
        setAttack(b, c, turns);
        setAttack(c, a, turns);
        new SimulateBattleImpl().simulate(new Army(List.of(b, a)), new Army(List.of(c)));
        check(turns.equals(List.of("A", "C", "B", "A")), "Лишний ход после победы");
    }

    private static void testNoTargets() throws InterruptedException {
        List<String> turns = new ArrayList<>();
        Unit a = unit("A", 10, 3, 30, 24, 0);
        Unit b = unit("B", 10, 2, 20, 1, 0);
        setAttack(a, null, turns);
        setAttack(b, null, turns);
        new SimulateBattleImpl().simulate(new Army(), new Army(List.of(b)));
        check(turns.isEmpty(), "Бой с пустой армией");
        new SimulateBattleImpl().simulate(new Army(List.of(a)), new Army(List.of(b)));
        check(turns.equals(List.of("A", "B")), "Бой без доступных целей");
    }

    private static void testDeathsInOneRound() throws InterruptedException {
        List<String> turns = new ArrayList<>();
        Unit a = unit("A", 10, 5, 50, 24, 0);
        Unit b = unit("B", 3, 4, 40, 24, 1);
        Unit c = unit("C", 10, 2, 20, 24, 2);
        Unit d = unit("D", 5, 4, 40, 2, 0);
        Unit e = unit("E", 2, 3, 30, 2, 1);
        setAttack(a, d, turns);
        setAttack(b, e, turns);
        setAttack(c, e, turns);
        setAttack(d, c, turns);
        setAttack(e, b, turns);

        new SimulateBattleImpl().simulate(new Army(List.of(a, b, c)), new Army(List.of(d, e)));
        check(turns.equals(List.of("A", "E", "C")), "Погибшие должны пропустить ход");
        check(!b.isAlive() && !d.isAlive() && !e.isAlive(), "Потери обеих армий за раунд");
        check(a.getHealth() == 10 && c.getHealth() == 10, "Урон получает только цель");
    }

    private static void testLargeArmy() throws InterruptedException {
        int count = 10_000;
        List<String> turns = new ArrayList<>();
        Army players = new Army();
        Unit enemy = unit("B", count, 1, 10, 0, 0);
        setAttack(enemy, null, turns);
        for (int i = 0; i < count; i++) {
            Unit player = unit("A" + i, 1, 1, 10, 24, 0);
            setAttack(player, enemy, turns);
            players.getUnits().add(player);
        }
        new SimulateBattleImpl().simulate(players, new Army(List.of(enemy)));
        check(!enemy.isAlive() && turns.size() == count + 1, "Потеряны ходы большой армии");
    }

    private static void testTwoLargeArmies() throws InterruptedException {
        int count = 10_000;
        List<String> turns = new ArrayList<>();
        Army players = new Army();
        Army computers = new Army();
        for (int i = 0; i < count; i++) {
            Unit a = unit("A" + i, 3, 1, 10, 24, 0);
            Unit b = unit("B" + i, 2, 1, 10, 2, 0);
            setAttack(a, b, turns);
            setAttack(b, a, turns);
            players.getUnits().add(a);
            computers.getUnits().add(b);
        }
        new SimulateBattleImpl().simulate(players, computers);
        check(turns.get(2 * count + 1).equals("B1"), "Нарушена очередь после гибели B0");
        check(turns.size() == 4 * count - 1, "Неверное число ходов за два раунда");
        for (Unit enemy : computers.getUnits()) {
            check(!enemy.isAlive(), "Бой завершился раньше времени");
        }
    }
}
