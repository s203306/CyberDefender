package pl.cyberdefender.data;

import java.util.List;

/**
 * DTO pliku {@code scenarios/index.json}: lista nazw plików scenariuszy
 * w kolejności, w jakiej pojawiają się na ekranie wyboru.
 *
 * @param scenarios nazwy plików, np. {@code "accounting-phishing.json"}
 */
record ScenarioIndexJson(List<String> scenarios) {
}
