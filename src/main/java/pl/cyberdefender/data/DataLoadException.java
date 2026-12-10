package pl.cyberdefender.data;

/**
 * Błąd wczytywania pliku danych gry (scenariusza, {@code index.json}, {@code actions.json}):
 * brak pliku, niepoprawny JSON albo niespójne dane.
 * <p>
 * Komunikat zawsze zaczyna się od nazwy pliku, żeby autor danych wiedział,
 * gdzie szukać błędu. Ekrany pokazują go graczowi zamiast zamykać aplikację.
 */
public class DataLoadException extends RuntimeException {

    /**
     * Tworzy wyjątek z przyczyną.
     *
     * @param source  nazwa lub ścieżka pliku
     * @param problem opis problemu
     * @param cause   pierwotny wyjątek
     */
    public DataLoadException(String source, String problem, Throwable cause) {
        super(source + ": " + problem, cause);
    }

    /**
     * Tworzy wyjątek bez przyczyny.
     *
     * @param source  nazwa lub ścieżka pliku
     * @param problem opis problemu
     */
    public DataLoadException(String source, String problem) {
        super(source + ": " + problem);
    }
}
