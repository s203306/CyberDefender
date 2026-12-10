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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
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
 * <p>
 * Loader czyta też {@code index.json} – listę scenariuszy dla ekranu wyboru
 * ({@link #loadCatalog()}).
 */
public class ScenarioLoader {

    /** Folder scenariuszy w zasobach aplikacji. */
    public static final String SCENARIOS_DIR = "/pl/cyberdefender/scenarios/";

    /** Plik z listą scenariuszy pokazywanych na ekranie wyboru. */
    public static final String INDEX_FILE = "index.json";

    /**
     * Konwerter JSON ↔ obiekty Javy. Domyślnie zgłasza błąd przy nieznanym polu,
     * więc literówka w pliku (np. {@code "budzet"}) nie przejdzie po cichu.
     */
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Wczytuje listę scenariuszy z {@code index.json} i próbuje wczytać każdy z nich.
     * <p>
     * Uszkodzony plik scenariusza nie przerywa wczytywania – trafia na listę jako
     * pozycja z błędem ({@link ScenarioEntry#broken}).
     *
     * @return pozycje w kolejności z {@code index.json}
     * @throws ScenarioLoadException jeśli sam {@code index.json} jest brakujący albo niepoprawny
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
            } catch (ScenarioLoadException e) {
                entries.add(ScenarioEntry.broken(fileName, e.getMessage()));
            }
        }
        return List.copyOf(entries);
    }

    /**
     * Wczytuje z zasobów listę nazw plików scenariuszy ({@value #INDEX_FILE}).
     *
     * @return nazwy plików scenariuszy
     * @throws ScenarioLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public List<String> loadIndex() {
        try (InputStream in = openResource(INDEX_FILE)) {
            return loadIndex(in, INDEX_FILE);
        } catch (IOException e) {
            throw new ScenarioLoadException(INDEX_FILE, "błąd odczytu pliku", e);
        }
    }

    /**
     * Wczytuje listę nazw plików scenariuszy z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @return nazwy plików scenariuszy, tylko do odczytu
     * @throws ScenarioLoadException jeśli JSON jest niepoprawny albo lista jest pusta
     */
    public List<String> loadIndex(InputStream in, String sourceName) {
        ScenarioIndexJson json = readJson(in, sourceName, ScenarioIndexJson.class);
        try {
            List<String> files = require(json.scenarios(), "scenarios");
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
            throw new ScenarioLoadException(sourceName, e.getMessage(), e);
        }
    }

    /**
     * Wczytuje scenariusz z zasobów aplikacji (z folderu {@link #SCENARIOS_DIR}).
     * Każde wywołanie daje nowy obiekt z siecią w stanie początkowym.
     *
     * @param fileName nazwa pliku, np. {@code "accounting-phishing.json"}
     * @return scenariusz z nową siecią w stanie początkowym
     * @throws ScenarioLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public Scenario loadResource(String fileName) {
        try (InputStream in = openResource(fileName)) {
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
        ScenarioJson json = readJson(in, sourceName, ScenarioJson.class);
        try {
            return toScenario(json);
        } catch (IllegalArgumentException e) {
            throw new ScenarioLoadException(sourceName, e.getMessage(), e);
        }
    }

    /** Otwiera plik z folderu scenariuszy; brak pliku zgłasza jako {@link ScenarioLoadException}. */
    private InputStream openResource(String fileName) {
        String path = SCENARIOS_DIR + fileName;
        InputStream in = ScenarioLoader.class.getResourceAsStream(path);
        if (in == null) {
            throw new ScenarioLoadException(fileName, "nie znaleziono pliku " + path);
        }
        return in;
    }

    // ---------- krok 1: JSON → DTO ----------

    /** Zamienia JSON na rekord DTO podanego typu (scenariusz albo indeks). */
    private <T> T readJson(InputStream in, String sourceName, Class<T> type) {
        try {
            return mapper.readValue(in, type);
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
