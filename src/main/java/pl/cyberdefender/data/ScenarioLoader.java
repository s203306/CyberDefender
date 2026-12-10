package pl.cyberdefender.data;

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

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static pl.cyberdefender.data.JsonReader.require;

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
 * Każdy błąd jest zamieniany na {@link DataLoadException} z nazwą pliku w komunikacie.
 * <p>
 * Loader czyta też {@code index.json} – listę scenariuszy dla ekranu wyboru
 * ({@link #loadCatalog()}).
 */
public class ScenarioLoader {

    /** Folder scenariuszy w zasobach aplikacji. */
    public static final String SCENARIOS_DIR = "/pl/cyberdefender/scenarios/";

    /** Plik z listą scenariuszy pokazywanych na ekranie wyboru. */
    public static final String INDEX_FILE = "index.json";

    /** Wspólne czytanie JSON-a z czytelnymi błędami. */
    private final JsonReader reader = new JsonReader();

    /**
     * Wczytuje listę scenariuszy z {@code index.json} i próbuje wczytać każdy z nich.
     * <p>
     * Uszkodzony plik scenariusza nie przerywa wczytywania – trafia na listę jako
     * pozycja z błędem ({@link ScenarioEntry#broken}).
     *
     * @return pozycje w kolejności z {@code index.json}
     * @throws DataLoadException jeśli sam {@code index.json} jest brakujący albo niepoprawny
     */
    public List<ScenarioEntry> loadCatalog() {
        return loadEntries(loadIndex());
    }

    /**
     * Wczytuje podane pliki scenariuszy; błędny plik staje się pozycją z błędem.
     *
     * @param fileNames nazwy plików w folderze {@link #SCENARIOS_DIR}
     * @return po jednej pozycji na każdy plik, w tej samej kolejności
     */
    public List<ScenarioEntry> loadEntries(List<String> fileNames) {
        List<ScenarioEntry> entries = new ArrayList<>();
        for (String fileName : fileNames) {
            try {
                entries.add(ScenarioEntry.loaded(fileName, loadResource(fileName)));
            } catch (DataLoadException e) {
                entries.add(ScenarioEntry.broken(fileName, e.getMessage()));
            }
        }
        return List.copyOf(entries);
    }

    /**
     * Wczytuje z zasobów listę nazw plików scenariuszy ({@value #INDEX_FILE}).
     *
     * @return nazwy plików scenariuszy
     * @throws DataLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public List<String> loadIndex() {
        return toFileList(reader.readResource(SCENARIOS_DIR + INDEX_FILE, INDEX_FILE, ScenarioIndexJson.class), INDEX_FILE);
    }

    /**
     * Wczytuje listę nazw plików scenariuszy z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @return nazwy plików scenariuszy, tylko do odczytu
     * @throws DataLoadException jeśli JSON jest niepoprawny albo lista jest pusta
     */
    public List<String> loadIndex(InputStream in, String sourceName) {
        return toFileList(reader.read(in, sourceName, ScenarioIndexJson.class), sourceName);
    }

    /** Sprawdza listę z {@code index.json}: niepusta, bez pustych nazw. */
    private static List<String> toFileList(ScenarioIndexJson index, String sourceName) {
        try {
            List<String> files = require(index.scenarios(), "scenarios");
            if (files.isEmpty()) {
                throw new IllegalArgumentException("Lista scenariuszy jest pusta");
            }
            for (String file : files) {
                if (file == null || file.isBlank()) {
                    throw new IllegalArgumentException("Pusta nazwa pliku na liście scenariuszy");
                }
            }
            return List.copyOf(files);
        } catch (IllegalArgumentException e) {
            throw new DataLoadException(sourceName, e.getMessage(), e);
        }
    }

    /**
     * Wczytuje scenariusz z zasobów aplikacji (z folderu {@link #SCENARIOS_DIR}).
     * Każde wywołanie daje nowy obiekt z siecią w stanie początkowym.
     *
     * @param fileName nazwa pliku, np. {@code "accounting-phishing.json"}
     * @return scenariusz z nową siecią w stanie początkowym
     * @throws DataLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public Scenario loadResource(String fileName) {
        return toScenario(reader.readResource(SCENARIOS_DIR + fileName, fileName, ScenarioJson.class), fileName);
    }

    /**
     * Wczytuje scenariusz z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @return scenariusz z nową siecią w stanie początkowym
     * @throws DataLoadException jeśli JSON albo jego treść jest niepoprawna
     */
    public Scenario load(InputStream in, String sourceName) {
        return toScenario(reader.read(in, sourceName, ScenarioJson.class), sourceName);
    }

    // ---------- krok 1: JSON → DTO robi JsonReader ----------

    // ---------- krok 2: DTO → model ----------

    /** Buduje model ze scenariusza DTO; błąd treści zamienia na {@link DataLoadException}. */
    private static Scenario toScenario(ScenarioJson json, String sourceName) {
        try {
            return buildScenario(json);
        } catch (IllegalArgumentException e) {
            throw new DataLoadException(sourceName, e.getMessage(), e);
        }
    }

    private static Scenario buildScenario(ScenarioJson json) {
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
}
