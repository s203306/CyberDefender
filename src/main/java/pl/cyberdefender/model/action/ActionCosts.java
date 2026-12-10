package pl.cyberdefender.model.action;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Koszty akcji w budżecie misji (wczytywane z {@code actions.json}).
 * <p>
 * Każda akcja zużywa też 1 akcję z puli rundy – to jest stałe, więc nie ma tego w pliku.
 * Obiekt jest niezmienny, a konstruktor wymaga kosztu dla <b>każdej</b> akcji, więc
 * {@link #costOf(ActionType)} nigdy nie trafi na brakującą wartość.
 */
public final class ActionCosts {

    private final Map<ActionType, Integer> costs;

    /**
     * Tworzy zestaw kosztów.
     *
     * @param costs koszt w budżecie dla każdej akcji
     * @throws IllegalArgumentException jeśli brakuje którejś akcji albo koszt jest ujemny
     */
    public ActionCosts(Map<ActionType, Integer> costs) {
        Objects.requireNonNull(costs, "costs");
        for (ActionType type : ActionType.values()) {
            Integer cost = costs.get(type);
            if (cost == null) {
                throw new IllegalArgumentException("Brak kosztu akcji " + type
                        + " (wymagane: " + Arrays.toString(ActionType.values()) + ")");
            }
            if (cost < 0) {
                throw new IllegalArgumentException("Ujemny koszt akcji " + type + ": " + cost);
            }
        }
        // EnumMap: mapa dla kluczy-enumów, trzyma je w kolejności deklaracji
        this.costs = new EnumMap<>(costs);
    }

    /**
     * Zwraca koszt akcji w budżecie.
     *
     * @param type rodzaj akcji
     * @return koszt (0 lub więcej)
     */
    public int costOf(ActionType type) {
        return costs.get(Objects.requireNonNull(type, "type"));
    }
}
