package pl.cyberdefender.view;

import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Line;
import pl.cyberdefender.model.game.NodePosition;
import pl.cyberdefender.model.network.Connection;
import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.DeviceType;
import pl.cyberdefender.model.network.Network;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.function.Consumer;

/**
 * Mapa sieci na ekranie gry ({@code docs/gui.md} §6.2).
 * <p>
 * Rysuje urządzenia w miejscach zapisanych w scenariuszu i linie połączeń między nimi.
 * Każdy węzeł pokazuje nazwę (★ dla krytycznych), rodzaj, status wiedzy gracza
 * (symbol + tekst + kolor) i znaczniki. Połączenia odizolowanego urządzenia są przerywane.
 * <p>
 * <b>Internet</b> nie jest urządzeniem z modelu – to dekoracja dorysowana nad routerem,
 * pokazująca, skąd przychodzą ataki. Nie da się go kliknąć.
 * <p>
 * Mapa nie zmienia modelu. Po każdej zmianie stanu gry kontroler wywołuje {@link #refresh()}.
 * Zawartość jest skalowana tak, żeby zmieściła się w dostępnym miejscu (mniejsze okno = mniejsza mapa).
 */
public class NetworkMapView extends Pane {

    /** Minimalna szerokość węzła urządzenia w pikselach (wysokość zależy od liczby znaczników). */
    private static final double NODE_WIDTH = 160;
    /** O ile wyżej od routera rysujemy Internet. */
    private static final double INTERNET_OFFSET_Y = 125;
    /** Margines wokół mapy. */
    private static final double PADDING = 16;
    /** Maksymalne powiększenie – na dużym ekranie mapa rośnie, ale bez przesady. */
    private static final double MAX_SCALE = 1.3;

    private static final String SELECTED_STYLE = "selected";
    private static final String ISOLATED_STYLE = "isolated";

    private final DeviceTexts texts;
    private final ResourceBundle messages;

    /** Rysunek mapy we współrzędnych ze scenariusza. */
    private final Group content = new Group();
    /** Opakowanie, które przesuwamy na środek; jego granice uwzględniają skalę {@link #content}. */
    private final Group viewport = new Group(content);

    /** Węzły urządzeń według id – potrzebne do podświetlania wybranego. */
    private final Map<String, Node> deviceNodes = new LinkedHashMap<>();

    private Network network;
    private Map<String, NodePosition> layout;
    private String selectedId;
    private Consumer<Device> onDeviceSelected = device -> { };

    /**
     * Tworzy pustą mapę. Sieć do narysowania podaje się w {@link #show(Network, Map)}.
     *
     * @param texts    teksty statusów i znaczników
     * @param messages teksty interfejsu (podpis Internetu i bazy danych)
     */
    public NetworkMapView(DeviceTexts texts, ResourceBundle messages) {
        this.texts = Objects.requireNonNull(texts, "texts");
        this.messages = Objects.requireNonNull(messages, "messages");
        getStyleClass().add("network-map");
        getChildren().add(viewport);
        setMinSize(0, 0);
    }

    /**
     * Ustawia sieć do narysowania i rysuje ją.
     *
     * @param network sieć (urządzenia i połączenia)
     * @param layout  położenie każdego urządzenia (klucz: id urządzenia)
     */
    public void show(Network network, Map<String, NodePosition> layout) {
        this.network = Objects.requireNonNull(network, "network");
        this.layout = Objects.requireNonNull(layout, "layout");
        this.selectedId = null;
        refresh();
    }

    /**
     * Rysuje mapę od nowa według aktualnego stanu urządzeń.
     * Zaznaczenie urządzenia zostaje zachowane.
     */
    public void refresh() {
        content.getChildren().clear();
        deviceNodes.clear();
        if (network == null) {
            return;
        }
        // Kolejność dodawania = kolejność rysowania: najpierw linie, na nich węzły.
        drawInternet();
        for (Connection connection : network.getConnections()) {
            drawConnection(connection);
        }
        for (Device device : network.getDevices()) {
            Node node = createDeviceNode(device);
            deviceNodes.put(device.getId(), node);
            content.getChildren().add(node);
        }
        updateSelectionStyle();
        requestLayout();
    }

    /**
     * Ustawia reakcję na wybranie urządzenia (kliknięcie węzła albo {@link #select(String)}).
     *
     * @param handler wywoływany z wybranym urządzeniem
     */
    public void setOnDeviceSelected(Consumer<Device> handler) {
        this.onDeviceSelected = Objects.requireNonNull(handler, "handler");
    }

    /**
     * Wybiera urządzenie: podświetla jego węzeł i powiadamia odbiorcę.
     *
     * @param deviceId identyfikator urządzenia
     * @throws IllegalArgumentException jeśli urządzenia nie ma w sieci
     */
    public void select(String deviceId) {
        Device device = network.getDevice(deviceId);
        selectedId = deviceId;
        updateSelectionStyle();
        onDeviceSelected.accept(device);
    }

    // ---------- rysowanie ----------

    /** Internet: nieklikalna dekoracja nad każdym routerem, połączona z nim linią. */
    private void drawInternet() {
        for (Device device : network.getDevices()) {
            if (device.getType() != DeviceType.ROUTER) {
                continue;
            }
            NodePosition router = layout.get(device.getId());
            double y = Math.max(0, router.y() - INTERNET_OFFSET_Y);

            Line link = new Line(router.x(), router.y(), router.x(), y);
            link.getStyleClass().addAll("map-link", "internet-link");

            Label internet = new Label(messages.getString("map.internet"));
            internet.getStyleClass().add("map-internet");
            centerOn(internet, router.x(), y);
            internet.setMouseTransparent(true);

            content.getChildren().addAll(link, internet);
        }
    }

    /** Linia połączenia; przerywana, jeśli któreś z urządzeń jest odizolowane. */
    private void drawConnection(Connection connection) {
        NodePosition a = layout.get(connection.firstId());
        NodePosition b = layout.get(connection.secondId());
        Line line = new Line(a.x(), a.y(), b.x(), b.y());
        line.getStyleClass().add("map-link");
        if (network.getDevice(connection.firstId()).isIsolated()
                || network.getDevice(connection.secondId()).isIsolated()) {
            line.getStyleClass().add(ISOLATED_STYLE);
        }
        content.getChildren().add(line);
    }

    /** Węzeł urządzenia: nazwa, rodzaj, status i znaczniki, jeden pod drugim. */
    private Node createDeviceNode(Device device) {
        Label name = new Label(texts.name(device));
        name.getStyleClass().add("map-node-name");

        VBox node = new VBox(2, name);
        node.getStyleClass().add("map-node");
        node.setAlignment(Pos.CENTER);
        node.setMinWidth(NODE_WIDTH); // szerszy, jeśli któryś podpis się nie mieści

        // Rodzaj tylko wtedy, gdy nie powtarza nazwy (np. „PC1” → „Stacja robocza”, ale nie „Router” → „Router”).
        String typeText = texts.type(device.getType());
        if (!typeText.equalsIgnoreCase(device.getName())) {
            Label type = new Label(typeText);
            type.getStyleClass().add("map-node-type");
            node.getChildren().add(type);
        }

        Label status = new Label(texts.status(device.getKnownStatus()));
        status.getStyleClass().addAll("map-node-status", DeviceTexts.statusStyle(device.getKnownStatus()));
        node.getChildren().add(status);

        for (DeviceTexts.Marker marker : texts.markers(device)) {
            Label label = new Label(marker.text());
            label.getStyleClass().addAll("map-node-marker", marker.styleClass());
            node.getChildren().add(label);
        }
        if (device.getType() == DeviceType.DATABASE) {
            Label bastion = new Label(messages.getString("map.lastBastion"));
            bastion.getStyleClass().add("map-node-note");
            node.getChildren().add(bastion);
        }
        if (device.isIsolated()) {
            node.getStyleClass().add(ISOLATED_STYLE);
        }

        NodePosition position = layout.get(device.getId());
        centerOn(node, position.x(), position.y());
        node.setOnMouseClicked(event -> select(device.getId()));
        return node;
    }

    /**
     * Ustawia węzeł tak, żeby jego <b>środek</b> wypadł w punkcie (x, y).
     * Rozmiar węzła znamy dopiero po ułożeniu, dlatego przesunięcie jest powiązane
     * z jego szerokością i wysokością (bind) i samo się aktualizuje.
     */
    private static void centerOn(Region node, double x, double y) {
        node.setLayoutX(x);
        node.setLayoutY(y);
        node.translateXProperty().bind(node.widthProperty().divide(-2));
        node.translateYProperty().bind(node.heightProperty().divide(-2));
    }

    /** Dodaje ramkę wyboru tylko wybranemu węzłowi. */
    private void updateSelectionStyle() {
        deviceNodes.forEach((id, node) -> {
            node.getStyleClass().remove(SELECTED_STYLE);
            if (id.equals(selectedId)) {
                node.getStyleClass().add(SELECTED_STYLE);
            }
        });
    }

    // ---------- skalowanie ----------

    /**
     * Dopasowuje mapę do miejsca: skaluje rysunek i ustawia go na środku.
     * JavaFX wywołuje tę metodę przy każdej zmianie rozmiaru panelu.
     */
    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        content.layout(); // najpierw ustal rozmiary węzłów, żeby znać rozmiar rysunku
        Bounds drawing = content.getLayoutBounds();
        double availableWidth = getWidth() - 2 * PADDING;
        double availableHeight = getHeight() - 2 * PADDING;
        if (drawing.isEmpty() || availableWidth <= 0 || availableHeight <= 0) {
            return;
        }

        double scale = Math.min(MAX_SCALE, Math.min(
                availableWidth / drawing.getWidth(),
                availableHeight / drawing.getHeight()));
        content.setScaleX(scale);
        content.setScaleY(scale);

        // Granice viewport uwzględniają już skalę – wystarczy wyśrodkować.
        Bounds scaled = viewport.getLayoutBounds();
        viewport.relocate(
                (getWidth() - scaled.getWidth()) / 2,
                (getHeight() - scaled.getHeight()) / 2);
    }
}
