package pl.cyberdefender.data;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Testy listy scenariuszy: index.json i wczytywanie wszystkich pozycji. */
class ScenarioIndexTest {

    private final ScenarioLoader loader = new ScenarioLoader();

    private List<String> loadIndexText(String json) {
        return loader.loadIndex(new ByteArrayInputStream(json.getBytes(StandardCharsets.UTF_8)), "index-test.json");
    }

    // ---------- prawdziwe pliki ----------

    @Test
    void realIndexListsBothScenariosInOrder() {
        assertEquals(List.of("accounting-phishing.json", "midnight-false-alarm.json"), loader.loadIndex());
    }

    @Test
    void everyScenarioFromIndexLoadsWithoutError() {
        List<ScenarioEntry> catalog = loader.loadCatalog();

        assertEquals(2, catalog.size());
        for (ScenarioEntry entry : catalog) {
            assertTrue(entry.isLoaded(), () -> "Błąd w " + entry.fileName() + ": " + entry.error());
        }
        assertEquals("Podejrzany komputer księgowości", catalog.get(0).scenario().title());
        assertEquals("Fałszywy alarm o północy", catalog.get(1).scenario().title());
    }

    @Test
    void scenarioIdsAreUnique() {
        List<String> ids = loader.loadCatalog().stream().map(e -> e.scenario().id()).toList();

        assertEquals(ids.size(), ids.stream().distinct().count());
    }

    // ---------- jeden zły plik nie psuje listy ----------

    @Test
    void brokenFileBecomesEntryWithError() {
        List<ScenarioEntry> entries = loader.loadEntries(List.of("accounting-phishing.json", "nie-ma-takiego.json"));

        assertEquals(2, entries.size());
        assertTrue(entries.get(0).isLoaded());

        ScenarioEntry broken = entries.get(1);
        assertFalse(broken.isLoaded());
        assertNull(broken.scenario());
        assertTrue(broken.error().startsWith("nie-ma-takiego.json: "));
    }

    // ---------- błędy samego index.json ----------

    @Test
    void readsFileNamesFromJson() {
        assertEquals(List.of("a.json", "b.json"), loadIndexText("{ \"scenarios\": [\"a.json\", \"b.json\"] }"));
    }

    @Test
    void emptyListThrows() {
        assertThrows(ScenarioLoadException.class, () -> loadIndexText("{ \"scenarios\": [] }"));
    }

    @Test
    void missingListThrows() {
        ScenarioLoadException e = assertThrows(ScenarioLoadException.class, () -> loadIndexText("{ }"));

        assertTrue(e.getMessage().startsWith("index-test.json: "));
    }

    @Test
    void blankFileNameThrows() {
        assertThrows(ScenarioLoadException.class, () -> loadIndexText("{ \"scenarios\": [\"a.json\", \" \"] }"));
    }

    @Test
    void unknownFieldThrows() {
        assertThrows(ScenarioLoadException.class, () -> loadIndexText("{ \"scenarioss\": [\"a.json\"] }"));
    }
}
