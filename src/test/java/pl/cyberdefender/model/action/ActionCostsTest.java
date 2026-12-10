package pl.cyberdefender.model.action;

import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ActionCostsTest {

    /** Koszt 1, 2, 3, … dla kolejnych akcji. */
    private static Map<ActionType, Integer> allCosts() {
        Map<ActionType, Integer> costs = new EnumMap<>(ActionType.class);
        for (ActionType type : ActionType.values()) {
            costs.put(type, type.ordinal() + 1);
        }
        return costs;
    }

    @Test
    void returnsCostOfEachAction() {
        ActionCosts costs = new ActionCosts(allCosts());

        assertEquals(1, costs.costOf(ActionType.VIEW_LOGS));
        assertEquals(5, costs.costOf(ActionType.RESTORE));
    }

    @Test
    void zeroCostIsAllowed() {
        Map<ActionType, Integer> map = allCosts();
        map.put(ActionType.VIEW_LOGS, 0);

        assertEquals(0, new ActionCosts(map).costOf(ActionType.VIEW_LOGS));
    }

    @Test
    void missingActionThrows() {
        Map<ActionType, Integer> map = allCosts();
        map.remove(ActionType.SCAN);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new ActionCosts(map));
        assertTrue(e.getMessage().contains("SCAN"));
    }

    @Test
    void negativeCostThrows() {
        Map<ActionType, Integer> map = allCosts();
        map.put(ActionType.ISOLATE, -1);

        assertThrows(IllegalArgumentException.class, () -> new ActionCosts(map));
    }

    @Test
    void laterChangesToSourceMapDoNotAffectCosts() {
        Map<ActionType, Integer> map = new HashMap<>(allCosts());
        ActionCosts costs = new ActionCosts(map);

        map.put(ActionType.SCAN, 99);

        assertEquals(2, costs.costOf(ActionType.SCAN));
    }
}
