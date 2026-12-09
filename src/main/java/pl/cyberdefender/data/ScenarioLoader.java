package pl.cyberdefender.data;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import pl.cyberdefender.data.ScenarioJson.ConnectionJson;
import pl.cyberdefender.data.ScenarioJson.DeviceJson;
import pl.cyberdefender.data.ScenarioJson.NetworkJson;
import pl.cyberdefender.data.ScenarioJson.ResourcesJson;
import pl.cyberdefender.model.game.NodePosition;
import pl.cyberdefender.model.game.Scenario;
import pl.cyberdefender.model.game.ScenarioResources;
import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.DeviceType;
import pl.cyberdefender.model.network.Network;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Wczytuje scenariusz z pliku JSON i buduje z niego obiekty modelu.
 * <p>
 * Działa w dwóch krokach:
 * <ol>
 *   <li><b>JSON → DTO</b> – Jackson zamienia tekst na rekordy {@link ScenarioJson}.
 *       Tu wychodzą błędy składni, literówki w nazwach pól i nieznane typy urządzeń.</li>
 *   <li><b>DTO → model</b> – loader tworzy {@link Network}, {@link Device},
 *       {@link Scenario} itd. Tu wychodzą błędy treści, np. połączenie z nieistniejącym
 *       urządzeniem – reguły sprawdzają konstruktory i metody modelu.</li>
 * </ol>
 * Każdy błąd jest zamieniany na {@link ScenarioLoadException} z nazwą pliku w komunikacie.
 */
public class ScenarioLoader {

    /** Folder scenariuszy w zasobach aplikacji. */
    public static final String SCENARIOS_DIR = "/pl/cyberdefender/scenarios/";

    /**
     * Konwerter JSON ↔ obiekty Javy. Domyślnie zgłasza błąd przy nieznanym polu,
     * więc literówka w pliku (np. {@code "budzet"}) nie przejdzie po cichu.
     */
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Wczytuje scenariusz z zasobów aplikacji (z folderu {@link #SCENARIOS_DIR}).
     *
     * @param fileName nazwa pliku, np. {@code "accounting-phishing.json"}
     * @return scenariusz z nową siecią w stanie początkowym
     * @throws ScenarioLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public Scenario loadResource(String fileName) {
        String path = SCENARIOS_DIR + fileName;
        try (InputStream in = ScenarioLoader.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new ScenarioLoadException(fileName, "nie znaleziono pliku " + path);
            }
            return load(in, fileName);
        } catch (IOException e) {
            throw new ScenarioLoadException(fileName, "błąd odczytu pliku", e);
        }
    }

    /**
     * Wczytuje scenariusz z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @return scenariusz z nową siecią w stanie początkowym
     * @throws ScenarioLoadException jeśli JSON albo jego treść jest niepoprawna
     */
    public Scenario load(InputStream in, String sourceName) {
        ScenarioJson json = readJson(in, sourceName);
        try {
            return toScenario(json);
        } catch (IllegalArgumentException e) {
            throw new ScenarioLoadException(sourceName, e.getMessage(), e);
        }
    }

    // ---------- krok 1: JSON → DTO ----------

    private ScenarioJson readJson(InputStream in, String sourceName) {
        try {
            return mapper.readValue(in, ScenarioJson.class);
        } catch (JacksonException e) {
            String where = e.getLocation() == null ? "" : " (linia " + e.getLocation().getLineNr() + ")";
            throw new ScenarioLoadException(sourceName, "niepoprawny JSON" + where + ": " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new ScenarioLoadException(sourceName, "błąd odczytu", e);
        }
    }

    // ---------- krok 2: DTO → model ----------

    private Scenario toScenario(ScenarioJson json) {
        NetworkJson networkJson = require(json.network(), "network");
        ResourcesJson resourcesJson = require(json.resources(), "resources");

        Network network = new Network();
        Map<String, NodePosition> layout = new LinkedHashMap<>();
        for (DeviceJson d : require(networkJson.devices(), "network.devices")) {
            network.addDevice(new Device(d.id(), d.name(), toDeviceType(d.type(), d.id()), d.critical(), d.employee()));
            layout.put(d.id(), new NodePosition(
                    require(d.x(), "x urządzenia " + d.id()),
                    require(d.y(), "y urządzenia " + d.id())));
        }
        for (ConnectionJson c : require(networkJson.connections(), "network.connections")) {
            network.connect(c.from(), c.to());
        }

        ScenarioResources resources = new ScenarioResources(
                resourcesJson.budget(), resourcesJson.actionsPerRound(), resourcesJson.roundLimit());

        return new Scenario(json.id(), json.title(), json.description(), json.missionGoal(),
                json.learningGoals(), require(json.seed(), "seed"), resources, network, layout);
    }

    /** Zamienia tekst z pliku (np. {@code "ROUTER"}) na wartość enuma z czytelnym błędem. */
    private static DeviceType toDeviceType(String type, String deviceId) {
        require(type, "type urządzenia " + deviceId);
        try {
            return DeviceType.valueOf(type);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Nieznany typ urządzenia " + deviceId + ": " + type
                    + " (dozwolone: " + Arrays.toString(DeviceType.values()) + ")");
        }
    }

    /**
     * Zwraca wartość albo zgłasza brak wymaganego pola. Metoda generyczna ({@code <T>}),
     * więc działa dla każdego typu: sekcji, listy, liczby.
     */
    private static <T> T require(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException("Brak wymaganego pola " + field);
        }
        return value;
    }
}
