package pl.cyberdefender.data;

import pl.cyberdefender.data.ActionsJson.ActionJson;
import pl.cyberdefender.model.action.ActionCosts;
import pl.cyberdefender.model.action.ActionType;

import java.io.InputStream;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

import static pl.cyberdefender.data.JsonReader.require;

/**
 * Wczytuje koszty akcji z {@code actions.json} – jednego pliku wspólnego dla wszystkich
 * scenariuszy. Z tych samych kosztów korzysta instrukcja i (później) silnik gry,
 * więc instrukcja zawsze zgadza się z grą.
 */
public class ActionsLoader {

    /** Ścieżka pliku z kosztami akcji w zasobach aplikacji. */
    public static final String ACTIONS_PATH = "/pl/cyberdefender/actions.json";

    private static final String ACTIONS_FILE = "actions.json";

    private final JsonReader reader = new JsonReader();

    /**
     * Wczytuje koszty akcji z zasobów aplikacji.
     *
     * @return koszty wszystkich akcji
     * @throws DataLoadException jeśli pliku nie ma albo jest niepoprawny
     */
    public ActionCosts loadResource() {
        return toCosts(reader.readResource(ACTIONS_PATH, ACTIONS_FILE, ActionsJson.class), ACTIONS_FILE);
    }

    /**
     * Wczytuje koszty akcji z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @return koszty wszystkich akcji
     * @throws DataLoadException jeśli JSON albo jego treść jest niepoprawna
     */
    public ActionCosts load(InputStream in, String sourceName) {
        return toCosts(reader.read(in, sourceName, ActionsJson.class), sourceName);
    }

    /** DTO → model; błąd treści zamienia na {@link DataLoadException}. */
    private static ActionCosts toCosts(ActionsJson json, String sourceName) {
        try {
            Map<ActionType, Integer> costs = new EnumMap<>(ActionType.class);
            for (ActionJson action : require(json.actions(), "actions")) {
                ActionType type = toActionType(require(action.id(), "id akcji"));
                Integer cost = require(action.budgetCost(), "budgetCost akcji " + type);
                if (costs.put(type, cost) != null) {
                    throw new IllegalArgumentException("Akcja " + type + " występuje dwa razy");
                }
            }
            return new ActionCosts(costs); // sprawdza, czy są wszystkie akcje i czy koszty >= 0
        } catch (IllegalArgumentException e) {
            throw new DataLoadException(sourceName, e.getMessage(), e);
        }
    }

    /** Zamienia tekst z pliku na wartość enuma z czytelnym błędem. */
    private static ActionType toActionType(String id) {
        try {
            return ActionType.valueOf(id);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Nieznana akcja: " + id
                    + " (dozwolone: " + Arrays.toString(ActionType.values()) + ")");
        }
    }
}
