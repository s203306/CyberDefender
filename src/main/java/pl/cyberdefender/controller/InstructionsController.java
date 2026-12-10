package pl.cyberdefender.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import pl.cyberdefender.data.ActionsLoader;
import pl.cyberdefender.data.DataLoadException;
import pl.cyberdefender.model.action.ActionCosts;
import pl.cyberdefender.model.action.ActionType;

import java.text.MessageFormat;
import java.util.ResourceBundle;

/**
 * Kontroler ekranu instrukcji (instructions.fxml).
 * <p>
 * Opisy akcji pochodzą z {@code messages.properties}, a koszty z {@code actions.json},
 * więc instrukcja zawsze pokazuje te same koszty, których używa gra.
 */
public class InstructionsController implements NavigatorAware {

    /** Teksty interfejsu; wstrzykuje je FXMLLoader (nazwa pola musi brzmieć "resources"). */
    @FXML private ResourceBundle resources;

    @FXML private Label viewLogsLabel;
    @FXML private Label scanLabel;
    @FXML private Label isolateLabel;
    @FXML private Label blockAccountLabel;
    @FXML private Label restoreLabel;

    private SceneNavigator navigator;

    @Override
    public void setNavigator(SceneNavigator navigator) {
        this.navigator = navigator;
    }

    @FXML
    private void initialize() {
        ActionCosts costs = loadCosts();
        showAction(viewLogsLabel, "instructions.action.viewLogs", ActionType.VIEW_LOGS, costs);
        showAction(scanLabel, "instructions.action.scan", ActionType.SCAN, costs);
        showAction(isolateLabel, "instructions.action.isolate", ActionType.ISOLATE, costs);
        showAction(blockAccountLabel, "instructions.action.blockAccount", ActionType.BLOCK_ACCOUNT, costs);
        showAction(restoreLabel, "instructions.action.restore", ActionType.RESTORE, costs);
    }

    /** Wczytuje koszty; przy błędzie pliku zwraca {@code null}, a instrukcja pokaże „brak danych”. */
    private ActionCosts loadCosts() {
        try {
            return new ActionsLoader().loadResource();
        } catch (DataLoadException e) {
            System.err.println("Nie udało się wczytać kosztów akcji: " + e.getMessage());
            return null;
        }
    }

    /** Wstawia koszt akcji w miejsce {0} w jej opisie. */
    private void showAction(Label label, String key, ActionType type, ActionCosts costs) {
        Object cost = costs == null
                ? resources.getString("instructions.action.costUnknown")
                : costs.costOf(type);
        label.setText(MessageFormat.format(resources.getString(key), cost));
    }

    @FXML
    private void onBack() {
        navigator.show(Screen.MAIN_MENU);
    }
}
