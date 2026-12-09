package pl.cyberdefender.data;

/**
 * Błąd wczytywania scenariusza: brak pliku, niepoprawny JSON albo niespójne dane.
 * <p>
 * Komunikat zawsze zaczyna się od nazwy pliku, żeby autor scenariusza wiedział,
 * gdzie szukać błędu. Ekran wyboru scenariusza pokazuje go graczowi zamiast
 * zamykać aplikację.
 */
public class ScenarioLoadException extends RuntimeException {

    /**
     * Tworzy wyjątek z przyczyną.
     *
     * @param source  nazwa lub ścieżka pliku scenariusza
     * @param problem opis problemu
     * @param cause   pierwotny wyjątek
     */
    public ScenarioLoadException(String source, String problem, Throwable cause) {
        super(source + ": " + problem, cause);
    }

    /**
     * Tworzy wyjątek bez przyczyny.
     *
     * @param source  nazwa lub ścieżka pliku scenariusza
     * @param problem opis problemu
     */
    public ScenarioLoadException(String source, String problem) {
        super(source + ": " + problem);
    }
}
