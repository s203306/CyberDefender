package pl.cyberdefender.data;

import java.util.List;

/**
 * Obiekt transferu danych (DTO): dokładny kształt pliku JSON scenariusza.
 * <p>
 * Jackson wypełnia te rekordy 1:1 według nazw pól w pliku. Nie ma tu żadnej logiki
 * ani walidacji – tym zajmuje się {@link ScenarioLoader}, który przerabia DTO na
 * obiekty modelu. Dzięki temu model gry nie zależy od Jacksona ani od formatu pliku.
 * <p>
 * Pola, których brakuje w pliku, Jackson ustawia na {@code null}, dlatego liczby
 * wymagane są typu {@code Long}/{@code Double}, a nie {@code long}/{@code double}
 * (brak wartości byłby wtedy po cichu zerem).
 */
record ScenarioJson(String id,
                    String title,
                    String description,
                    String missionGoal,
                    List<String> learningGoals,
                    Long seed,
                    ResourcesJson resources,
                    NetworkJson network) {

    /** Sekcja {@code "resources"}: zasoby startowe misji. */
    record ResourcesJson(int budget, int actionsPerRound, int roundLimit) {
    }

    /** Sekcja {@code "network"}: urządzenia i połączenia. */
    record NetworkJson(List<DeviceJson> devices, List<ConnectionJson> connections) {
    }

    /**
     * Jedno urządzenie z sekcji {@code "devices"} wraz z położeniem na mapie.
     * Typ jest tekstem (np. {@code "ROUTER"}); na {@code DeviceType} zamienia go loader,
     * żeby pakiet modelu nie musiał być otwarty dla Jacksona.
     */
    record DeviceJson(String id,
                      String name,
                      String type,
                      boolean critical,
                      String employee,
                      Double x,
                      Double y) {
    }

    /** Jedno połączenie z sekcji {@code "connections"}. */
    record ConnectionJson(String from, String to) {
    }
}
