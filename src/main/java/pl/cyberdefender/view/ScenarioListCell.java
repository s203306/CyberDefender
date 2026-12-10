package pl.cyberdefender.view;

import javafx.scene.control.ListCell;
import pl.cyberdefender.data.ScenarioEntry;

import java.text.MessageFormat;
import java.util.ResourceBundle;

/**
 * Wiersz listy na ekranie wyboru scenariusza.
 * <p>
 * Wczytany scenariusz pokazuje swój tytuł. Uszkodzony plik pokazuje nazwę pliku
 * z symbolem ⚠ i dopiskiem o błędzie oraz dostaje klasę CSS {@value #ERROR_STYLE}
 * (kolor nie jest jedynym oznaczeniem – jest też symbol i tekst).
 */
public class ScenarioListCell extends ListCell<ScenarioEntry> {

    /** Klasa CSS wiersza z uszkodzonym plikiem. */
    public static final String ERROR_STYLE = "scenario-error";

    private final ResourceBundle messages;

    /**
     * Tworzy wiersz listy.
     *
     * @param messages teksty interfejsu (potrzebny dopisek o błędzie pliku)
     */
    public ScenarioListCell(ResourceBundle messages) {
        this.messages = messages;
    }

    @Override
    protected void updateItem(ScenarioEntry entry, boolean empty) {
        super.updateItem(entry, empty);
        // ListView używa tych samych komórek dla różnych pozycji przy przewijaniu,
        // więc klasę błędu trzeba za każdym razem zdjąć i ewentualnie dodać od nowa.
        getStyleClass().remove(ERROR_STYLE);

        if (empty || entry == null) {
            setText(null);
        } else if (entry.isLoaded()) {
            setText(entry.scenario().title());
        } else {
            setText(MessageFormat.format(messages.getString("scenarioSelect.list.broken"), entry.fileName()));
            getStyleClass().add(ERROR_STYLE);
        }
    }
}
