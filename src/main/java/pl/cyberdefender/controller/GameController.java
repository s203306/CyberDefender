package pl.cyberdefender.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import pl.cyberdefender.data.ActionsLoader;
import pl.cyberdefender.data.DataLoadException;
import pl.cyberdefender.model.action.ActionCosts;
import pl.cyberdefender.model.action.ActionType;
import pl.cyberdefender.model.game.Scenario;
import pl.cyberdefender.model.game.ScenarioResources;
import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.KnownStatus;
import pl.cyberdefender.model.network.Network;
import pl.cyberdefender.view.DeviceTexts;
import pl.cyberdefender.view.NetworkMapView;

import java.text.MessageFormat;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * Kontroler głównego ekranu gry (game.fxml, {@code docs/gui.md} §6).
 * <p>
 * Na tym etapie ekran pokazuje scenariusz w stanie początkowym: pasek zasobów, mapę sieci,
 * puste centrum incydentów, panel wybranego urządzenia i dziennik. Przyciski akcji
 * i „Zakończ rundę” są nieaktywne – ożyją razem z silnikiem gry (stan rundy, budżet, akcje).
 */
public class GameController implements NavigatorAware {

    /** Teksty interfejsu; wstrzykuje je FXMLLoader (nazwa pola musi brzmieć "resources"). */
    @FXML private ResourceBundle resources;

    // pasek górny
    @FXML private Label scenarioLabel;
    @FXML private Label roundLabel;
    @FXML private Label budgetLabel;
    @FXML private Label actionsLabel;

    // mapa i centrum incydentów
    @FXML private StackPane mapContainer;
    @FXML private ListView<String> incidentList;

    // panel urządzenia
    @FXML private Label deviceHeader;
    @FXML private Label deviceHint;
    @FXML private VBox deviceDetails;
    @FXML private Label deviceNameLabel;
    @FXML private Label deviceInfoLabel;
    @FXML private Label deviceStatusLabel;
    @FXML private Label deviceMarkersLabel;
    @FXML private Label deviceAccountLabel;
    @FXML private Label findingsLabel;
    @FXML private Button viewLogsButton;
    @FXML private Button scanButton;
    @FXML private Button isolateButton;
    @FXML private Button blockAccountButton;
    @FXML private Button restoreButton;

    // dziennik i stopka
    @FXML private ListView<String> logList;
    @FXML private Label summaryLabel;

    private SceneNavigator navigator;
    private DeviceTexts texts;
    private NetworkMapView map;
    private Scenario scenario;

    @Override
    public void setNavigator(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        texts = new DeviceTexts(resources);
        map = new NetworkMapView(texts, resources);
        map.setOnDeviceSelected(this::showDevice);
        mapContainer.getChildren().add(map);

        incidentList.setPlaceholder(new Label(resources.getString("game.incidents.empty")));
        showActionCosts();
        showDevice(null);
    }

    /**
     * Rozpoczyna grę w podanym scenariuszu: wypełnia pasek górny, rysuje mapę
     * i dodaje pierwszy wpis do dziennika. Wywołuje go {@link SceneNavigator#startGame(Scenario)}.
     *
     * @param scenario świeżo wczytany scenariusz
     */
    void start(Scenario scenario) {
        this.scenario = scenario;
        ScenarioResources res = scenario.resources();

        scenarioLabel.setText(format("game.scenario", scenario.title()));
        // Stan startowy: runda 1, pełny budżet, wszystkie akcje. Bieżące wartości poda silnik gry.
        showResources(1, res.budget(), res.actionsPerRound());

        map.show(scenario.network(), scenario.layout());
        addLog(format("game.log.start", 1, scenario.title()));
        updateSummary();
    }

    /** Pasek górny: runda X/Y, budżet pozostały/startowy, akcje jako kropki ●●○ i liczba. */
    private void showResources(int round, int budget, int actionsLeft) {
        ScenarioResources res = scenario.resources();
        int actionsTotal = res.actionsPerRound();
        String dots = "●".repeat(actionsLeft) + "○".repeat(actionsTotal - actionsLeft);

        roundLabel.setText(format("game.round", round, res.roundLimit()));
        budgetLabel.setText(format("game.budget", budget, res.budget()));
        actionsLabel.setText(format("game.actions", dots, actionsLeft, actionsTotal));
    }

    /** Przyciski akcji z kosztem w budżecie, np. „Skanuj (2)”. */
    private void showActionCosts() {
        ActionCosts costs = loadCosts();
        setActionText(viewLogsButton, "game.action.viewLogs", ActionType.VIEW_LOGS, costs);
        setActionText(scanButton, "game.action.scan", ActionType.SCAN, costs);
        setActionText(isolateButton, "game.action.isolate", ActionType.ISOLATE, costs);
        setActionText(blockAccountButton, "game.action.blockAccount", ActionType.BLOCK_ACCOUNT, costs);
        setActionText(restoreButton, "game.action.restore", ActionType.RESTORE, costs);
    }

    private ActionCosts loadCosts() {
        try {
            return new ActionsLoader().loadResource();
        } catch (DataLoadException e) {
            System.err.println("Nie udało się wczytać kosztów akcji: " + e.getMessage());
            return null;
        }
    }

    private void setActionText(Button button, String key, ActionType type, ActionCosts costs) {
        Object cost = costs == null ? "?" : costs.costOf(type);
        button.setText(format(key, cost));
    }

    /**
     * Wypełnia panel urządzenia; bez wybranego urządzenia pokazuje podpowiedź.
     *
     * @param device wybrane urządzenie albo {@code null}
     */
    private void showDevice(Device device) {
        boolean selected = device != null;
        deviceHint.setVisible(!selected);
        deviceHint.setManaged(!selected);
        deviceDetails.setVisible(selected);
        deviceDetails.setManaged(selected);
        if (!selected) {
            deviceHeader.setText(resources.getString("game.device.title"));
            return;
        }

        deviceHeader.setText(format("game.device.titleSelected", device.getName()));
        deviceNameLabel.setText(texts.name(device));
        deviceInfoLabel.setText(deviceInfo(device));

        KnownStatus status = device.getKnownStatus();
        deviceStatusLabel.setText(format("game.device.status", texts.status(status)));
        deviceStatusLabel.getStyleClass().removeAll(DeviceTexts.STATUS_STYLES);
        deviceStatusLabel.getStyleClass().add(DeviceTexts.statusStyle(status));

        String markers = texts.markers(device).stream()
                .map(DeviceTexts.Marker::text)
                .collect(Collectors.joining(", "));
        deviceMarkersLabel.setText(markers.isEmpty()
                ? resources.getString("game.device.noMarkers")
                : format("game.device.markers", markers));

        deviceAccountLabel.setVisible(device.hasAccount());
        deviceAccountLabel.setManaged(device.hasAccount());
        deviceAccountLabel.setText(resources.getString(device.isAccountBlocked()
                ? "game.device.account.blocked"
                : "game.device.account.active"));

        // Ustalenia (logi, skan) pojawią się, gdy gracz wykona akcje.
        findingsLabel.setText(resources.getString("game.device.findings.logs") + "\n"
                + resources.getString("game.device.findings.scan"));
    }

    /** Np. „Stacja robocza · A. Nowak (księgowość)” albo „Serwer · urządzenie krytyczne”. */
    private String deviceInfo(Device device) {
        StringBuilder info = new StringBuilder(texts.type(device.getType()));
        if (device.isCritical()) {
            info.append(" · ").append(resources.getString("game.device.critical"));
        }
        if (device.hasAccount()) {
            info.append(" · ").append(device.getEmployee());
        }
        return info.toString();
    }

    /** Dopisuje wpis na końcu dziennika i przewija do niego. */
    private void addLog(String entry) {
        logList.getItems().add(entry);
        logList.scrollTo(logList.getItems().size() - 1);
    }

    /** Pasek podsumowania: alerty, potwierdzone infekcje, odizolowane urządzenia. */
    private void updateSummary() {
        Network network = scenario.network();
        long infected = network.getDevices().stream()
                .filter(d -> d.getKnownStatus() == KnownStatus.INFECTED)
                .count();
        long isolated = network.getDevices().stream()
                .filter(Device::isIsolated)
                .count();
        summaryLabel.setText(format("game.summary", incidentList.getItems().size(), infected, isolated));
    }

    /** Tekst z messages.properties z podstawionymi wartościami {0}, {1}, … */
    private String format(String key, Object... args) {
        return MessageFormat.format(resources.getString(key), args);
    }

    @FXML
    private void onMenu() {
        navigator.pauseGame();
    }
}
