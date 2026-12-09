package pl.cyberdefender.model.game;

import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.Network;

import java.util.List;
import java.util.Map;

/**
 * Wczytany scenariusz (misja): opis dla gracza, zasoby, ziarno losowości,
 * sieć w stanie początkowym i układ mapy.
 * <p>
 * Sieć jest obiektem zmiennym – w trakcie gry urządzenia są infekowane, izolowane itd.
 * Dlatego scenariusz wczytuje się z pliku <b>od nowa przy każdym starcie misji</b>,
 * zamiast używać jednego obiektu wielokrotnie.
 *
 * @param id            unikalny identyfikator scenariusza
 * @param title         tytuł widoczny na liście scenariuszy
 * @param description   krótki opis sytuacji
 * @param missionGoal   cel misji widoczny przed startem
 * @param learningGoals czego gracz się nauczy (co najmniej jeden punkt)
 * @param seed          ziarno generatora losowego – ten sam seed daje ten sam przebieg gry
 * @param resources     zasoby startowe
 * @param network       sieć w stanie początkowym
 * @param layout        położenie każdego urządzenia na mapie (klucz: id urządzenia)
 */
public record Scenario(String id,
                       String title,
                       String description,
                       String missionGoal,
                       List<String> learningGoals,
                       long seed,
                       ScenarioResources resources,
                       Network network,
                       Map<String, NodePosition> layout) {

    /**
     * Sprawdza kompletność scenariusza i zamienia listy na kopie tylko do odczytu.
     *
     * @throws IllegalArgumentException jeśli brakuje tekstu, celów nauki, zasobów,
     *         sieci albo położenia któregoś urządzenia
     */
    public Scenario {
        requireText(id, "id");
        requireText(title, "title");
        requireText(description, "description");
        requireText(missionGoal, "missionGoal");
        if (learningGoals == null || learningGoals.isEmpty()) {
            throw new IllegalArgumentException("Scenariusz musi mieć co najmniej jeden cel nauki (learningGoals)");
        }
        learningGoals.forEach(goal -> requireText(goal, "learningGoals"));
        if (resources == null) {
            throw new IllegalArgumentException("Brak zasobów scenariusza (resources)");
        }
        if (network == null || network.getDevices().isEmpty()) {
            throw new IllegalArgumentException("Scenariusz musi mieć sieć z co najmniej jednym urządzeniem");
        }
        if (layout == null) {
            throw new IllegalArgumentException("Brak układu mapy (layout)");
        }
        for (Device device : network.getDevices()) {
            if (!layout.containsKey(device.getId())) {
                throw new IllegalArgumentException("Brak położenia na mapie dla urządzenia " + device.getId());
            }
        }
        learningGoals = List.copyOf(learningGoals);
        layout = Map.copyOf(layout);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Pole " + field + " nie może być puste");
        }
    }
}
