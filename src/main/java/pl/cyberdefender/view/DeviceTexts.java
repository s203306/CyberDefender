package pl.cyberdefender.view;

import pl.cyberdefender.model.network.Device;
import pl.cyberdefender.model.network.DeviceType;
import pl.cyberdefender.model.network.KnownStatus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Teksty i klasy CSS opisujące urządzenie: typ, status wiedzy gracza i znaczniki.
 * <p>
 * Używają ich zarówno mapa sieci, jak i panel urządzenia, więc oba miejsca
 * zawsze pokazują ten sam symbol, podpis i kolor (legenda z {@code docs/gui.md} §8).
 * Same teksty są w {@code messages.properties}.
 */
public class DeviceTexts {

    /**
     * Znacznik urządzenia do wyświetlenia (np. „ODIZOLOWANE”).
     *
     * @param text       podpis znacznika
     * @param styleClass klasa CSS nadająca mu wygląd
     */
    public record Marker(String text, String styleClass) {
    }

    /** Klasy CSS wszystkich statusów – przydatne, gdy trzeba zdjąć poprzedni status z etykiety. */
    public static final List<String> STATUS_STYLES = Arrays.stream(KnownStatus.values())
            .map(DeviceTexts::statusStyle)
            .toList();

    private final ResourceBundle messages;

    /**
     * Tworzy pomocnika dla podanych tekstów interfejsu.
     *
     * @param messages teksty interfejsu
     */
    public DeviceTexts(ResourceBundle messages) {
        this.messages = messages;
    }

    /**
     * Zwraca nazwę rodzaju urządzenia, np. „Stacja robocza”.
     *
     * @param type rodzaj urządzenia
     * @return nazwa dla gracza
     */
    public String type(DeviceType type) {
        // switch po enumie bez "default": nowa wartość w DeviceType bez tekstu = błąd kompilacji
        String key = switch (type) {
            case ROUTER -> "device.type.ROUTER";
            case WORKSTATION -> "device.type.WORKSTATION";
            case SERVER -> "device.type.SERVER";
            case DATABASE -> "device.type.DATABASE";
        };
        return messages.getString(key);
    }

    /**
     * Zwraca status z symbolem, np. „⚠ PODEJRZANE”.
     *
     * @param status status wiedzy gracza
     * @return symbol i nazwa statusu
     */
    public String status(KnownStatus status) {
        String key = switch (status) {
            case UNKNOWN -> "status.UNKNOWN";
            case SUSPICIOUS -> "status.SUSPICIOUS";
            case CLEAN -> "status.CLEAN";
            case INFECTED -> "status.INFECTED";
        };
        return messages.getString(key);
    }

    /**
     * Zwraca klasę CSS koloru statusu, np. {@code status-suspicious}.
     *
     * @param status status wiedzy gracza
     * @return nazwa klasy CSS
     */
    public static String statusStyle(KnownStatus status) {
        return "status-" + status.name().toLowerCase(Locale.ROOT);
    }

    /**
     * Zwraca znaczniki urządzenia w stałej kolejności: odizolowane, w naprawie,
     * konto zablokowane. Znacznik „krytyczne” (★) jest dopisywany do nazwy osobno.
     *
     * @param device urządzenie
     * @return lista znaczników (pusta, jeśli urządzenie nie ma żadnego)
     */
    public List<Marker> markers(Device device) {
        List<Marker> markers = new ArrayList<>();
        if (device.isIsolated()) {
            markers.add(new Marker(messages.getString("marker.isolated"), "marker-isolated-text"));
        }
        if (device.isInRepair()) {
            markers.add(new Marker(messages.getString("marker.inRepair"), "marker-repair"));
        }
        if (device.isAccountBlocked()) {
            markers.add(new Marker(messages.getString("marker.accountBlocked"), "marker-account-blocked"));
        }
        return markers;
    }

    /**
     * Zwraca nazwę urządzenia, z gwiazdką ★ dla urządzeń krytycznych.
     *
     * @param device urządzenie
     * @return nazwa do wyświetlenia
     */
    public String name(Device device) {
        return device.isCritical() ? device.getName() + " ★" : device.getName();
    }
}
