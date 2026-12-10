package pl.cyberdefender.data;

import org.junit.jupiter.api.Test;
import pl.cyberdefender.model.action.ActionCosts;
import pl.cyberdefender.model.action.ActionType;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ActionsLoaderTest {

    private final ActionsLoader loader = new ActionsLoader();

    /** Poprawny plik; testy błędów psują w nim po jednej rzeczy. */
    private static final String VALID = """
            {
              "actions": [
                { "id": "VIEW_LOGS", "budgetCost": 1 },
                { "id": "SCAN", "budgetCost": 2 },
                { "id": "ISOLATE", "budgetCost": 4 },
                { "id": "BLOCK_ACCOUNT", "budgetCost": 3 },
                { "id": "RESTORE", "budgetCost": 3 }
              ]
            }
            """;

    private ActionCosts loadText(String json) {
        return loader.load(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), "test.json");
    }

    /** Sprawdza, że wczytanie się nie udaje, i zwraca komunikat (zawsze z nazwą pliku). */
    private String loadError(String json) {
        DataLoadException e = assertThrows(DataLoadException.class, () -> loadText(json));
        assertTrue(e.getMessage().startsWith("test.json: "), e.getMessage());
        return e.getMessage();
    }

    @Test
    void realFileHasCostForEveryAction() {
        ActionCosts costs = loader.loadResource();

        for (ActionType type : ActionType.values()) {
            assertTrue(costs.costOf(type) >= 0);
        }
        assertEquals(2, costs.costOf(ActionType.SCAN));
    }

    @Test
    void loadsValidJson() {
        ActionCosts costs = loadText(VALID);

        assertEquals(1, costs.costOf(ActionType.VIEW_LOGS));
        assertEquals(4, costs.costOf(ActionType.ISOLATE));
    }

    @Test
    void unknownActionThrows() {
        String error = loadError(VALID.replace("\"SCAN\"", "\"HACK\""));

        assertTrue(error.contains("Nieznana akcja: HACK"));
    }

    @Test
    void missingActionThrows() {
        String error = loadError(VALID.replace("{ \"id\": \"RESTORE\", \"budgetCost\": 3 }", "")
                .replace("3 },\n", "3 }\n"));

        assertTrue(error.contains("RESTORE"));
    }

    @Test
    void duplicateActionThrows() {
        loadError(VALID.replace("\"RESTORE\"", "\"SCAN\""));
    }

    @Test
    void missingCostThrows() {
        loadError(VALID.replace("\"id\": \"SCAN\", \"budgetCost\": 2", "\"id\": \"SCAN\""));
    }

    @Test
    void negativeCostThrows() {
        loadError(VALID.replace("\"budgetCost\": 4", "\"budgetCost\": -4"));
    }

    @Test
    void unknownFieldThrows() {
        loadError(VALID.replace("\"budgetCost\": 1", "\"cost\": 1"));
    }
}
