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

    private ScenarioLoadException loadFails(String json) {
        return assertThrows(ScenarioLoadException.class, () -> loadText(json));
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
        ScenarioLoadException e = assertThrows(ScenarioLoadException.class,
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
        ScenarioLoadException e = loadFails(MINIMAL.replace("\"title\": \"Mini\",", "\"title\": \"Mini\""));

        assertTrue(e.getMessage().startsWith("test.json: niepoprawny JSON"));
    }

    @Test
    void unknownFieldThrows() {
        loadFails(MINIMAL.replace("\"budget\"", "\"budzet\""));
    }

    @Test
    void unknownDeviceTypeThrows() {
        ScenarioLoadException e = loadFails(MINIMAL.replace("\"WORKSTATION\"", "\"LAPTOP\""));

        assertTrue(e.getMessage().contains("Nieznany typ urządzenia b: LAPTOP"));
    }

    @Test
    void connectionToUnknownDeviceThrows() {
        ScenarioLoadException e = loadFails(MINIMAL.replace("\"to\": \"b\"", "\"to\": \"zzz\""));

        assertTrue(e.getMessage().contains("zzz"));
    }

    @Test
    void duplicateDeviceIdThrows() {
        loadFails(MINIMAL.replace("\"id\": \"b\"", "\"id\": \"a\""));
    }

    @Test
    void missingPositionThrows() {
        loadFails(MINIMAL.replace(", \"x\": 30", ""));
    }

    @Test
    void missingSeedThrows() {
        loadFails(MINIMAL.replace("\"seed\": 7,", ""));
    }

    @Test
    void zeroBudgetThrows() {
        loadFails(MINIMAL.replace("\"budget\": 5", "\"budget\": 0"));
    }

    @Test
    void missingNetworkSectionThrows() {
        String withoutNetwork = MINIMAL.substring(0, MINIMAL.indexOf(",\n  \"network\"")) + "\n}";

        loadFails(withoutNetwork);
    }
}
