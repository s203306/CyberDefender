package pl.cyberdefender.model.game;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.DeviceType;
import pl.cyberdefender.model.network.Network;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ScenarioTest {

    private static final ScenarioResources RESOURCES = new ScenarioResources(20, 3, 10);

    private Network network;

    @BeforeEach
    void setUp() {
        network = new Network();
        network.addDevice(new Device("pc1", "PC1", DeviceType.WORKSTATION, false, "J. Kowalski"));
    }

    private Scenario scenario(String title, List<String> goals, Map<String, NodePosition> layout) {
        return new Scenario("test", title, "Opis", "Cel", goals, 1L, RESOURCES, network, layout);
    }

    @Test
    void validScenarioIsCreated() {
        Scenario scenario = scenario("Tytuł", List.of("Cel nauki"), Map.of("pc1", new NodePosition(10, 20)));

        assertEquals("Tytuł", scenario.title());
        assertEquals(new NodePosition(10, 20), scenario.layout().get("pc1"));
    }

    @Test
    void rejectsBlankTitle() {
        assertThrows(IllegalArgumentException.class,
                () -> scenario(" ", List.of("Cel nauki"), Map.of("pc1", new NodePosition(0, 0))));
    }

    @Test
    void rejectsMissingLearningGoals() {
        assertThrows(IllegalArgumentException.class,
                () -> scenario("Tytuł", List.of(), Map.of("pc1", new NodePosition(0, 0))));
    }

    @Test
    void rejectsDeviceWithoutPosition() {
        assertThrows(IllegalArgumentException.class,
                () -> scenario("Tytuł", List.of("Cel nauki"), Map.of()));
    }

    @Test
    void learningGoalsAreCopiedAndReadOnly() {
        List<String> goals = new ArrayList<>(List.of("Cel nauki"));
        Scenario scenario = scenario("Tytuł", goals, Map.of("pc1", new NodePosition(0, 0)));

        goals.add("Dopisane z zewnątrz");

        assertEquals(1, scenario.learningGoals().size());
        assertThrows(UnsupportedOperationException.class, () -> scenario.learningGoals().add("x"));
    }
}
