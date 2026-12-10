package pl.cyberdefender.data;

import pl.cyberdefender.model.game.Scenario;

import java.util.Objects;

/**
 * Jedna pozycja listy scenariuszy: plik z {@code index.json} i wynik jego wczytania.
 * <p>
 * Pozycja jest albo <b>wczytana</b> (ma scenariusz), albo <b>uszkodzona</b> (ma komunikat
 * błędu). Dzięki temu jeden zły plik nie psuje całej listy – ekran wyboru pokazuje go
 * z oznaczeniem błędu, a pozostałe scenariusze dalej można uruchomić.
 *
 * @param fileName nazwa pliku scenariusza
 * @param scenario wczytany scenariusz albo {@code null}, gdy plik jest uszkodzony
 * @param error    komunikat błędu albo {@code null}, gdy plik wczytał się poprawnie
 */
public record ScenarioEntry(String fileName, Scenario scenario, String error) {

    /**
     * Sprawdza, że pozycja ma dokładnie jedno z dwóch: scenariusz albo błąd.
     *
     * @throws IllegalArgumentException przy pustej nazwie pliku albo złym połączeniu pól
     */
    public ScenarioEntry {
        Objects.requireNonNull(fileName, "fileName");
        if ((scenario == null) == (error == null)) {
            throw new IllegalArgumentException("Pozycja musi mieć albo scenariusz, albo błąd: " + fileName);
        }
    }

    /**
     * Tworzy pozycję poprawnie wczytanego scenariusza.
     *
     * @param fileName nazwa pliku
     * @param scenario wczytany scenariusz
     * @return pozycja wczytana
     */
    public static ScenarioEntry loaded(String fileName, Scenario scenario) {
        return new ScenarioEntry(fileName, Objects.requireNonNull(scenario, "scenario"), null);
    }

    /**
     * Tworzy pozycję uszkodzonego pliku.
     *
     * @param fileName nazwa pliku
     * @param error    komunikat błędu do pokazania graczowi
     * @return pozycja uszkodzona
     */
    public static ScenarioEntry broken(String fileName, String error) {
        return new ScenarioEntry(fileName, null, Objects.requireNonNull(error, "error"));
    }

    /**
     * Mówi, czy scenariusz wczytał się poprawnie.
     *
     * @return {@code true}, jeśli pozycja ma scenariusz
     */
    public boolean isLoaded() {
        return scenario != null;
    }
}
