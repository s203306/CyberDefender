package pl.cyberdefender.data;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;

/**
 * Wspólne czytanie plików JSON dla loaderów z pakietu {@code data}.
 * <p>
 * Zamienia JSON na rekord DTO i każdy problem (brak pliku, zła składnia, nieznane pole)
 * zgłasza jako {@link DataLoadException} z nazwą pliku. Dzięki temu
 * {@link ScenarioLoader} i {@link ActionsLoader} nie powtarzają tego samego kodu.
 */
final class JsonReader {

    /**
     * Konwerter JSON ↔ obiekty Javy. Domyślnie zgłasza błąd przy nieznanym polu,
     * więc literówka w pliku (np. {@code "budzet"}) nie przejdzie po cichu.
     */
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * Czyta plik z zasobów aplikacji.
     *
     * @param path       ścieżka w zasobach, np. {@code "/pl/cyberdefender/actions.json"}
     * @param sourceName nazwa pliku do komunikatów o błędach
     * @param type       klasa rekordu DTO
     * @param <T>        typ rekordu DTO
     * @return wczytany rekord DTO
     * @throws DataLoadException jeśli pliku nie ma albo JSON jest niepoprawny
     */
    <T> T readResource(String path, String sourceName, Class<T> type) {
        try (InputStream in = JsonReader.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new DataLoadException(sourceName, "nie znaleziono pliku " + path);
            }
            return read(in, sourceName, type);
        } catch (IOException e) {
            throw new DataLoadException(sourceName, "błąd odczytu pliku", e);
        }
    }

    /**
     * Czyta JSON z dowolnego strumienia (używane też w testach).
     *
     * @param in         strumień z treścią JSON
     * @param sourceName nazwa źródła do komunikatów o błędach
     * @param type       klasa rekordu DTO
     * @param <T>        typ rekordu DTO
     * @return wczytany rekord DTO
     * @throws DataLoadException jeśli JSON jest niepoprawny
     */
    <T> T read(InputStream in, String sourceName, Class<T> type) {
        try {
            return mapper.readValue(in, type);
        } catch (JacksonException e) {
            String where = e.getLocation() == null ? "" : " (linia " + e.getLocation().getLineNr() + ")";
            throw new DataLoadException(sourceName, "niepoprawny JSON" + where + ": " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new DataLoadException(sourceName, "błąd odczytu", e);
        }
    }

    /**
     * Zwraca wartość albo zgłasza brak wymaganego pola. Metoda generyczna ({@code <T>}),
     * więc działa dla każdego typu: sekcji, listy, liczby.
     *
     * @param value wartość pola z DTO
     * @param field nazwa pola do komunikatu
     * @param <T>   typ wartości
     * @return ta sama wartość, na pewno nie {@code null}
     * @throws IllegalArgumentException jeśli wartość to {@code null}
     */
    static <T> T require(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException("Brak wymaganego pola " + field);
        }
        return value;
    }
}
