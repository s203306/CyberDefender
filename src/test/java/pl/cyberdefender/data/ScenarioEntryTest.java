package pl.cyberdefender.data;

import org.junit.jupiter.api.Test;
import pl.cyberdefender.model.game.Scenario;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioEntryTest {

    private final Scenario scenario = new ScenarioLoader().loadResource("accounting-phishing.json");

    @Test
    void loadedEntryHasScenarioAndNoError() {
        ScenarioEntry entry = ScenarioEntry.loaded("a.json", scenario);

        assertTrue(entry.isLoaded());
        assertSame(scenario, entry.scenario());
        assertNull(entry.error());
    }

    @Test
    void brokenEntryHasErrorAndNoScenario() {
        ScenarioEntry entry = ScenarioEntry.broken("a.json", "a.json: zły plik");

        assertFalse(entry.isLoaded());
        assertNull(entry.scenario());
        assertEquals("a.json: zły plik", entry.error());
    }

    @Test
    void entryWithBothScenarioAndErrorThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ScenarioEntry("a.json", scenario, "błąd"));
    }

    @Test
    void entryWithNeitherScenarioNorErrorThrows() {
        assertThrows(IllegalArgumentException.class, () -> new ScenarioEntry("a.json", null, null));
    }
}
