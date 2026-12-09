package pl.cyberdefender.model.network;

/**
 * Połączenie sieciowe między dwoma urządzeniami (krawędź grafu sieci).
 * <p>
 * Połączenie jest dwukierunkowe – kolejność {@code firstId} i {@code secondId}
 * nie ma znaczenia dla gry, wynika tylko z kolejności dodania w scenariuszu.
 * Służy głównie widokowi do rysowania linii na mapie sieci.
 *
 * @param firstId  identyfikator pierwszego urządzenia
 * @param secondId identyfikator drugiego urządzenia
 */
public record Connection(String firstId, String secondId) {

    /**
     * Sprawdza poprawność połączenia.
     *
     * @throws IllegalArgumentException jeśli któryś identyfikator jest {@code null}
     *         albo oba identyfikatory są takie same
     */
    public Connection {
        if (firstId == null || secondId == null) {
            throw new IllegalArgumentException("Identyfikatory urządzeń nie mogą być null");
        }
        if (firstId.equals(secondId)) {
            throw new IllegalArgumentException("Urządzenie " + firstId + " nie może łączyć się samo ze sobą");
        }
    }
}
