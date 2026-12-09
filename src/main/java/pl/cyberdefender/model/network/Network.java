package pl.cyberdefender.model.network;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Sieć firmowa jako graf nieskierowany: urządzenia to wierzchołki,
 * połączenia to krawędzie.
 * <p>
 * Graf jest zapisany jako <b>lista sąsiedztwa</b> – dla każdego urządzenia
 * zbiór identyfikatorów jego sąsiadów. Wszystkie kolekcje zachowują kolejność
 * dodawania ({@code LinkedHashMap}, {@code LinkedHashSet}), dzięki czemu
 * losowa propagacja z tym samym ziarnem (seed) zawsze daje ten sam przebieg gry.
 * <p>
 * Metody zwracają kolekcje tylko do odczytu – sieć można zmienić wyłącznie
 * przez {@link #addDevice(Device)} i {@link #connect(String, String)}, które
 * pilnują poprawności danych.
 */
public class Network {

    /** Urządzenia według identyfikatora, w kolejności dodania. */
    private final Map<String, Device> devices = new LinkedHashMap<>();

    /** Lista sąsiedztwa: id urządzenia → id jego sąsiadów. */
    private final Map<String, Set<String>> neighbors = new LinkedHashMap<>();

    /** Każda krawędź zapisana dokładnie raz, w kolejności dodania. */
    private final List<Connection> connections = new ArrayList<>();

    /**
     * Dodaje urządzenie do sieci (na razie bez połączeń).
     *
     * @param device urządzenie do dodania
     * @throws IllegalArgumentException jeśli {@code device} jest {@code null}
     *         albo w sieci jest już urządzenie o tym samym identyfikatorze
     */
    public void addDevice(Device device) {
        if (device == null) {
            throw new IllegalArgumentException("device nie może być null");
        }
        String id = device.getId();
        if (devices.containsKey(id)) {
            throw new IllegalArgumentException("W sieci jest już urządzenie o id " + id);
        }
        devices.put(id, device);
        neighbors.put(id, new LinkedHashSet<>());
    }

    /**
     * Łączy dwa urządzenia w obie strony. Ponowne połączenie tej samej pary
     * (w dowolnej kolejności) niczego nie zmienia.
     *
     * @param idA identyfikator pierwszego urządzenia
     * @param idB identyfikator drugiego urządzenia
     * @throws IllegalArgumentException jeśli któregoś urządzenia nie ma w sieci
     *         albo {@code idA} i {@code idB} są takie same
     */
    public void connect(String idA, String idB) {
        requireDevice(idA);
        requireDevice(idB);
        Connection connection = new Connection(idA, idB); // sprawdza też idA != idB
        if (areConnected(idA, idB)) {
            return;
        }
        neighbors.get(idA).add(idB);
        neighbors.get(idB).add(idA);
        connections.add(connection);
    }

    /**
     * Zwraca urządzenie o podanym identyfikatorze.
     *
     * @param id identyfikator urządzenia
     * @return urządzenie
     * @throws IllegalArgumentException jeśli urządzenia nie ma w sieci
     */
    public Device getDevice(String id) {
        requireDevice(id);
        return devices.get(id);
    }

    /**
     * Zwraca wszystkie urządzenia w kolejności dodania.
     *
     * @return lista urządzeń tylko do odczytu
     */
    public List<Device> getDevices() {
        return List.copyOf(devices.values());
    }

    /**
     * Zwraca bezpośrednich sąsiadów urządzenia, bez względu na izolację.
     *
     * @param id identyfikator urządzenia
     * @return sąsiedzi w kolejności dodania połączeń, lista tylko do odczytu
     * @throws IllegalArgumentException jeśli urządzenia nie ma w sieci
     */
    public List<Device> getNeighbors(String id) {
        requireDevice(id);
        return neighbors.get(id).stream()
                .map(devices::get)
                .toList();
    }

    /**
     * Zwraca sąsiadów, do których zagrożenie może przejść po sieci.
     * Izolacja przecina połączenia: pomijani są odizolowani sąsiedzi,
     * a odizolowane urządzenie nie ma żadnych aktywnych sąsiadów.
     *
     * @param id identyfikator urządzenia
     * @return nieodizolowani sąsiedzi, lista tylko do odczytu
     * @throws IllegalArgumentException jeśli urządzenia nie ma w sieci
     */
    public List<Device> getActiveNeighbors(String id) {
        if (getDevice(id).isIsolated()) {
            return List.of();
        }
        return getNeighbors(id).stream()
                .filter(neighbor -> !neighbor.isIsolated())
                .toList();
    }

    /**
     * Sprawdza, czy dwa urządzenia są bezpośrednio połączone.
     *
     * @param idA identyfikator pierwszego urządzenia
     * @param idB identyfikator drugiego urządzenia
     * @return {@code true}, jeśli istnieje połączenie między nimi
     * @throws IllegalArgumentException jeśli któregoś urządzenia nie ma w sieci
     */
    public boolean areConnected(String idA, String idB) {
        requireDevice(idA);
        requireDevice(idB);
        return neighbors.get(idA).contains(idB);
    }

    /**
     * Zwraca wszystkie połączenia; każde występuje dokładnie raz.
     *
     * @return lista połączeń w kolejności dodania, tylko do odczytu
     */
    public List<Connection> getConnections() {
        return List.copyOf(connections);
    }

    private void requireDevice(String id) {
        if (!devices.containsKey(id)) {
            throw new IllegalArgumentException("Brak urządzenia o id " + id + " w sieci");
        }
    }
}
