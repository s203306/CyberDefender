package pl.cyberdefender.data;

import java.util.List;

/**
 * DTO pliku {@code actions.json}: koszty akcji gracza w budżecie.
 *
 * @param actions lista akcji
 */
record ActionsJson(List<ActionJson> actions) {

    /**
     * Jedna akcja.
     *
     * @param id         nazwa stałej z {@code ActionType}, np. {@code "SCAN"}
     * @param budgetCost koszt w budżecie ({@code Integer}, żeby brak pola był wykrywalny)
     */
    record ActionJson(String id, Integer budgetCost) {
    }
}
