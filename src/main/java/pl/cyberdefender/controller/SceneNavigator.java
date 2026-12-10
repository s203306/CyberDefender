package pl.cyberdefender.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import pl.cyberdefender.model.game.Scenario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.Objects;
import java.util.ResourceBundle;

/**
 * Przełącza ekrany aplikacji, podmieniając korzeń jednej, wspólnej sceny.
 * <p>
 * Pamięta też ekran trwającej gry. Wyjście z gry do menu nie usuwa go z pamięci,
 * więc gracz może do niego wrócić przyciskiem „Kontynuuj grę” (pauza, {@code docs/gui.md} §2).
 */
public class SceneNavigator {

    private final Scene scene;
    private final ResourceBundle messages;

    /** Korzeń ekranu trwającej gry albo {@code null}, gdy żadna gra nie trwa. */
    private Parent gameRoot;

    /**
     * Tworzy nawigator dla podanej sceny.
     *
     * @param scene    scena, której korzeń będzie podmieniany
     * @param messages teksty interfejsu przekazywane do każdego wczytywanego widoku
     */
    public SceneNavigator(Scene scene, ResourceBundle messages) {
        this.scene = Objects.requireNonNull(scene, "scene");
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    /**
     * Wyświetla wskazany ekran w oknie aplikacji.
     * <p>
     * Wczytuje plik FXML ekranu razem z tekstami interfejsu, przekazuje ten
     * nawigator jego kontrolerowi (jeśli kontroler implementuje
     * {@link NavigatorAware}) i podmienia korzeń sceny. Okno i scena pozostają
     * te same, więc rozmiar okna się nie zmienia.
     *
     * @param screen ekran do wyświetlenia
     * @throws IllegalStateException jeśli plik FXML ekranu nie istnieje
     *         pod ścieżką podaną w {@link Screen#getFxmlPath()}
     * @throws java.io.UncheckedIOException jeśli plik FXML istnieje, ale nie da
     *         się go wczytać (np. błąd składni, nieistniejący kontroler
     *         lub brakujący klucz tekstu)
     */
    public void show(Screen screen) {
        scene.setRoot(load(screen).getRoot());
    }

    /**
     * Rozpoczyna nową grę w podanym scenariuszu i wyświetla ekran gry.
     * Poprzednia (wstrzymana) gra zostaje porzucona.
     *
     * @param scenario świeżo wczytany scenariusz
     * @throws IllegalStateException jeśli kontroler ekranu gry nie jest {@link GameController}
     */
    public void startGame(Scenario scenario) {
        FXMLLoader loader = load(Screen.GAME);
        if (!(loader.getController() instanceof GameController controller)) {
            throw new IllegalStateException("Ekran gry musi mieć kontroler GameController");
        }
        controller.start(scenario);
        gameRoot = loader.getRoot();
        scene.setRoot(gameRoot);
    }

    /** Wstrzymuje grę: przechodzi do menu, ale zostawia ekran gry w pamięci. */
    public void pauseGame() {
        show(Screen.MAIN_MENU);
    }

    /**
     * Sprawdza, czy jest wstrzymana gra, do której można wrócić.
     *
     * @return {@code true}, jeśli gra trwa
     */
    public boolean hasPausedGame() {
        return gameRoot != null;
    }

    /**
     * Wraca do wstrzymanej gry w tym samym stanie, w jakim gracz ją zostawił.
     *
     * @throws IllegalStateException jeśli żadna gra nie jest wstrzymana
     */
    public void resumeGame() {
        if (gameRoot == null) {
            throw new IllegalStateException("Brak wstrzymanej gry");
        }
        scene.setRoot(gameRoot);
    }

    /** Porzuca wstrzymaną grę (np. gdy gracz zaczyna nową). */
    public void abandonGame() {
        gameRoot = null;
    }

    /** Wczytuje FXML ekranu i przekazuje kontrolerowi ten nawigator. */
    private FXMLLoader load(Screen screen) {
        URL location = SceneNavigator.class.getResource(screen.getFxmlPath());
        if (location == null) {
            throw new IllegalStateException(
                    "Nie znaleziono pliku FXML dla ekranu " + screen + ": " + screen.getFxmlPath());
        }

        FXMLLoader loader = new FXMLLoader(location, messages);
        try {
            loader.load();
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "Nie udało się wczytać ekranu " + screen + " (" + screen.getFxmlPath() + ")", e);
        }

        if (loader.getController() instanceof NavigatorAware aware) {
            aware.setNavigator(this);
        }
        return loader;
    }
}
