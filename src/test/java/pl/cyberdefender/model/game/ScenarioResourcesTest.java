package pl.cyberdefender.model.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioResourcesTest {

    @Test
    void storesPositiveValues() {
        ScenarioResources resources = new ScenarioResources(20, 3, 10);

        assertEquals(20, resources.budget());
        assertEquals(3, resources.actionsPerRound());
        assertEquals(10, resources.roundLimit());
    }

    @Test
    void rejectsZeroBudget() {
        assertThrows(IllegalArgumentException.class, () -> new ScenarioResources(0, 3, 10));
    }

    @Test
    void rejectsNegativeRoundLimit() {
        assertThrows(IllegalArgumentException.class, () -> new ScenarioResources(20, 3, -1));
    }
}
