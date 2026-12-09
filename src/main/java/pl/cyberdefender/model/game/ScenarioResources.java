package pl.cyberdefender.model.game;

/**
 * Zasoby startowe misji, ustalane przez scenariusz (od nich zależy poziom trudności).
 *
 * @param budget          budżet na całą misję; każda akcja go zmniejsza
 * @param actionsPerRound ile akcji gracz może wykonać w jednej rundzie
 * @param roundLimit      liczba rund na opanowanie incydentu
 */
public record ScenarioResources(int budget, int actionsPerRound, int roundLimit) {

    /**
     * Sprawdza, czy wszystkie zasoby są dodatnie.
     *
     * @throws IllegalArgumentException jeśli któraś wartość jest mniejsza od 1
     */
    public ScenarioResources {
        requirePositive(budget, "budget");
        requirePositive(actionsPerRound, "actionsPerRound");
        requirePositive(roundLimit, "roundLimit");
    }

    private static void requirePositive(int value, String field) {
        if (value < 1) {
            throw new IllegalArgumentException(field + " musi być dodatnie, a jest " + value);
        }
    }
}
