package pl.cyberdefender.controller;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;

import java.util.ResourceBundle;

/**
 * Kontroler menu głównego (main-menu.fxml).
 * <p>
 * Przycisk „Kontynuuj grę” jest widoczny tylko wtedy, gdy gra jest wstrzymana.
 */
public class MainMenuController implements NavigatorAware {

    /** Teksty interfejsu; wstrzykuje je FXMLLoader (nazwa pola musi brzmieć "resources"). */
    @FXML private ResourceBundle resources;

    @FXML private Button continueButton;

    private SceneNavigator navigator;

    @Override
    public void setNavigator(SceneNavigator navigator) {
        this.navigator = navigator;
        // Nawigator przychodzi po initialize(), dlatego widoczność ustawiamy dopiero tutaj.
        boolean paused = navigator.hasPausedGame();
        continueButton.setVisible(paused);
        continueButton.setManaged(paused);
    }

    @FXML
    private void onContinue() {
        navigator.resumeGame();
    }

    @FXML
    private void onNewGame() {
        if (navigator.hasPausedGame()) {
            if (!confirmAbandonGame()) {
                return;
            }
            navigator.abandonGame();
        }
        navigator.show(Screen.SCENARIO_SELECT);
    }

    /** Pyta gracza, czy na pewno porzucić wstrzymaną grę (gui.md §2). */
    private boolean confirmAbandonGame() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                resources.getString("menu.abandon.text"), ButtonType.OK, ButtonType.CANCEL);
        alert.setTitle(resources.getString("menu.abandon.title"));
        alert.setHeaderText(resources.getString("menu.abandon.header"));
        return alert.showAndWait().filter(ButtonType.OK::equals).isPresent();
    }

    @FXML
    private void onInstructions() {
        navigator.show(Screen.INSTRUCTIONS);
    }

    @FXML
    private void onExit() {
        Platform.exit();
    }
}
