package pl.cyberdefender.data;

import org.junit.jupiter.api.Test;
import pl.cyberdefender.model.game.NodePosition;
import pl.cyberdefender.model.game.Scenario;
import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.DeviceType;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioLoaderTest {

    private final ScenarioLoader loader = new ScenarioLoader();

    /** Najmniejszy poprawny scenariusz; testy błędów psują w nim po jednej rzeczy. */
    private static final String MINIMAL = """
            {
              "id": "mini",
              "title": "Mini",
              "description": "Opis",
              "missionGoal": "Cel",
              "learningGoals": ["Nauka"],
              "seed": 7,
              "resources": { "budget": 5, "actionsPerRound": 2, "roundLimit": 4 },
              "network": {
                "devices": [
                  { "id": "a", "name": "A", "type": "ROUTER", "critical": true, "x": 10, "y": 20 },
                  { "id": "b", "name": "B", "type": "WORKSTATION", "employee": "J. Kowalski", "x": 30, "y": 40 }
                ],
                "connections": [ { "from": "a", "to": "b" } ]
              }
            }
            """;

    private Scenario loadText(String json) {
        return loader.load(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), "test.json");
    }

    /** Sprawdza, że wczytanie się nie udaje, i zwraca komunikat (zawsze z nazwą pliku). */
    private String loadError(String json) {
        DataLoadException e = assertThrows(DataLoadException.class, () -> loadText(json));
        assertTrue(e.getMessage().startsWith("test.json: "), e.getMessage());
        return e.getMessage();
    }

    // ---------- prawdziwy plik scenariusza ----------

    @Test
    void loadsAccountingPhishingScenario() {
        Scenario scenario = loader.loadResource("accounting-phishing.json");

        assertEquals("accounting-phishing", scenario.id());
        assertEquals("Podejrzany komputer księgowości", scenario.title());
        assertEquals(3, scenario.learningGoals().size());
        assertEquals(20, scenario.resources().budget());
        assertEquals(3, scenario.resources().actionsPerRound());
        assertEquals(10, scenario.resources().roundLimit());
        assertEquals(6, scenario.network().getDevices().size());
        assertEquals(5, scenario.network().getConnections().size());
    }

    @Test
    void accountingScenarioHasExpectedNetwork() {
        Scenario scenario = loader.loadResource("accounting-phishing.json");

        Device pc2 = scenario.network().getDevice("pc2");
        assertEquals(DeviceType.WORKSTATION, pc2.getType());
        assertTrue(pc2.hasAccount());
        assertTrue(scenario.network().getDevice("database").isCritical());
        assertTrue(scenario.network().areConnected("server", "database"));
        assertFalse(scenario.network().areConnected("router", "database"));
    }

    @Test
    void everyLoadGivesFreshNetwork() {
        Scenario first = loader.loadResource("accounting-phishing.json");
        first.network().getDevice("pc2").infect();

        Scenario second = loader.loadResource("accounting-phishing.json");

        assertFalse(second.network().getDevice("pc2").isInfected());
    }

    @Test
    void missingFileThrows() {
        DataLoadException e = assertThrows(DataLoadException.class,
                () -> loader.loadResource("nie-ma-takiego.json"));

        assertTrue(e.getMessage().startsWith("nie-ma-takiego.json"));
    }

    // ---------- poprawny minimalny JSON ----------

    @Test
    void loadsMinimalScenario() {
        Scenario scenario = loadText(MINIMAL);

        assertEquals(7L, scenario.seed());
        assertEquals(new NodePosition(30, 40), scenario.layout().get("b"));
        assertFalse(scenario.network().getDevice("b").isCritical()); // brak pola = false
        assertFalse(scenario.network().getDevice("a").hasAccount()); // brak pola = null
    }

    // ---------- błędy: każdy test psuje jedną rzecz ----------

    @Test
    void syntaxErrorThrows() {
        String error = loadError(MINIMAL.replace("\"title\": \"Mini\",", "\"title\": \"Mini\""));

        assertTrue(error.startsWith("test.json: niepoprawny JSON"));
    }

    @Test
    void unknownFieldThrows() {
        loadError(MINIMAL.replace("\"budget\"", "\"budzet\""));
    }

    @Test
    void unknownDeviceTypeThrows() {
        String error = loadError(MINIMAL.replace("\"WORKSTATION\"", "\"LAPTOP\""));

        assertTrue(error.contains("Nieznany typ urządzenia b: LAPTOP"));
    }

    @Test
    void connectionToUnknownDeviceThrows() {
        String error = loadError(MINIMAL.replace("\"to\": \"b\"", "\"to\": \"zzz\""));

        assertTrue(error.contains("zzz"));
    }

    @Test
    void duplicateDeviceIdThrows() {
        loadError(MINIMAL.replace("\"id\": \"b\"", "\"id\": \"a\""));
    }

    @Test
    void missingPositionThrows() {
        loadError(MINIMAL.replace(", \"x\": 30", ""));
    }

    @Test
    void missingSeedThrows() {
        loadError(MINIMAL.replace("\"seed\": 7,", ""));
    }

    @Test
    void zeroBudgetThrows() {
        loadError(MINIMAL.replace("\"budget\": 5", "\"budget\": 0"));
    }

    @Test
    void missingNetworkSectionThrows() {
        String withoutNetwork = MINIMAL.substring(0, MINIMAL.indexOf(",\n  \"network\"")) + "\n}";

        loadError(withoutNetwork);
    }
}
