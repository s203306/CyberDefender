package pl.cyberdefender.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.VBox;
import pl.cyberdefender.data.ScenarioEntry;
import pl.cyberdefender.data.DataLoadException;
import pl.cyberdefender.data.ScenarioLoader;
import pl.cyberdefender.model.game.Scenario;
import pl.cyberdefender.model.game.ScenarioResources;
import pl.cyberdefender.view.ScenarioListCell;

import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * Kontroler ekranu wyboru scenariusza (scenario-select.fxml).
 * <p>
 * Lista pochodzi z {@code scenarios/index.json}. Panel po prawej pokazuje szczegóły
 * zaznaczonego scenariusza albo komunikat, jeśli jego plik jest uszkodzony –
 * wtedy przycisk „Rozpocznij” jest nieaktywny.
 */
public class ScenarioSelectController implements NavigatorAware {

    /** Teksty interfejsu; wstrzykuje je FXMLLoader (nazwa pola musi brzmieć "resources"). */
    @FXML private ResourceBundle resources;

    @FXML private ListView<ScenarioEntry> scenarioList;
    @FXML private Label scenarioTitleLabel;
    @FXML private Label descriptionLabel;
    @FXML private VBox detailsSections;
    @FXML private Label goalLabel;
    @FXML private Label learningLabel;
    @FXML private Label resourcesLabel;
    @FXML private Button startButton;

    private final ScenarioLoader loader = new ScenarioLoader();
    private SceneNavigator navigator;

    @Override
    public void setNavigator(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        scenarioList.setCellFactory(list -> new ScenarioListCell(resources));
        scenarioList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldEntry, newEntry) -> showDetails(newEntry));

        try {
            scenarioList.getItems().setAll(loader.loadCatalog());
        } catch (DataLoadException e) {
            // Nie ma nawet listy scenariuszy – pokazujemy błąd zamiast szczegółów.
            showError(resources.getString("scenarioSelect.error.indexTitle"),
                    format("scenarioSelect.error.index", e.getMessage()));
            return;
        }
        scenarioList.getSelectionModel().selectFirst();
    }

    /** Wypełnia panel szczegółów dla zaznaczonej pozycji listy. */
    private void showDetails(ScenarioEntry entry) {
        if (entry == null) {
            showError("", "");
            return;
        }
        if (!entry.isLoaded()) {
            showError(entry.fileName(), format("scenarioSelect.error.file", entry.error()));
            return;
        }

        Scenario scenario = entry.scenario();
        ScenarioResources res = scenario.resources();
        scenarioTitleLabel.setText(scenario.title());
        descriptionLabel.setText(scenario.description());
        descriptionLabel.getStyleClass().remove("error-text");
        learningLabel.setText(scenario.learningGoals().stream()
                .map(goal -> "• " + goal)
                .collect(Collectors.joining("\n")));
        goalLabel.setText(scenario.missionGoal());
        resourcesLabel.setText(format("scenarioSelect.resources.format",
                res.budget(), res.actionsPerRound(), res.roundLimit()));

        setSectionsVisible(true);
        startButton.setDisable(false);
    }

    /** Pokazuje w panelu komunikat błędu, chowa sekcje szczegółów i blokuje start. */
    private void showError(String title, String message) {
        scenarioTitleLabel.setText(title);
        descriptionLabel.setText(message);
        if (!descriptionLabel.getStyleClass().contains("error-text")) {
            descriptionLabel.getStyleClass().add("error-text");
        }
        setSectionsVisible(false);
        startButton.setDisable(true);
    }

    /** Chowa albo pokazuje sekcje (cel, nauka, zasoby); managed=false zwalnia też ich miejsce. */
    private void setSectionsVisible(boolean visible) {
        detailsSections.setVisible(visible);
        detailsSections.setManaged(visible);
    }

    /** Tekst z messages.properties z podstawionymi wartościami {0}, {1}, … */
    private String format(String key, Object... args) {
        return MessageFormat.format(resources.getString(key), args);
    }

    @FXML
    private void onBack() {
        navigator.show(Screen.MAIN_MENU);
    }

    @FXML
    private void onStart() {
        ScenarioEntry selected = scenarioList.getSelectionModel().getSelectedItem();
        if (selected == null || !selected.isLoaded()) {
            return;
        }
        // Wczytujemy od nowa, żeby gra dostała świeżą sieć (Network jest zmienny).
        Scenario scenario;
        try {
            scenario = loader.loadResource(selected.fileName());
        } catch (DataLoadException e) {
            // Plik mógł się zmienić od wyświetlenia listy.
            showError(selected.fileName(), format("scenarioSelect.error.file", e.getMessage()));
            return;
        }
        navigator.startGame(scenario);
    }
}
