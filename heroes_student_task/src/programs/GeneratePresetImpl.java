package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int MAX_PER_TYPE = 11;
    private static final int HEIGHT = 21;

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> types = new ArrayList<>(unitList);
        types.removeIf(unit -> unit.getCost() <= 0);
        types.sort(Comparator.comparingDouble((Unit u) -> (double) u.getBaseAttack() / u.getCost())
                .thenComparingDouble(u -> (double) u.getHealth() / u.getCost())
                .thenComparingInt(Unit::getCost)
                .reversed());

        Army army = new Army();
        Set<String> usedTypes = new HashSet<>();
        int points = 0;
        for (Unit type : types) {
            if (!usedTypes.add(type.getUnitType())) {
                continue;
            }
            int count = Math.min(MAX_PER_TYPE, (maxPoints - points) / type.getCost());
            int freeCells = 3 * HEIGHT - army.getUnits().size();
            count = Math.min(count, freeCells);
            for (int i = 1; i <= count; i++) {
                int position = army.getUnits().size();
                army.getUnits().add(createUnit(type, i, position));
                points += type.getCost();
            }
        }
        army.setPoints(points);
        return army;
    }

    private Unit createUnit(Unit type, int number, int position) {
        int y = position % HEIGHT;
        int x = switch (position / HEIGHT) {
            case 0 -> 2 - y % 2;
            case 1 -> 0;
            default -> 1 + y % 2;
        };

        return new Unit(type.getUnitType() + " " + number, type.getUnitType(),
                type.getHealth(), type.getBaseAttack(), type.getCost(), type.getAttackType(),
                type.getAttackBonuses(), type.getDefenceBonuses(), x, y);
    }
}