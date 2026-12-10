package pl.cyberdefender.model.network;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NetworkTest {

    private Network network;

    /**
     * Mała sieć testowa, budowana od nowa przed każdym testem:
     * <pre>
     *   PC1 ─┐
     *        ROUTER ── SRV ── DB
     *   PC2 ─┘
     * </pre>
     */
    @BeforeEach
    void setUp() {
        network = new Network();
        network.addDevice(new Device("ROUTER", "Router", DeviceType.ROUTER, true, null));
        network.addDevice(new Device("PC1", "PC1", DeviceType.WORKSTATION, false, "J. Kowalski"));
        network.addDevice(new Device("PC2", "PC2", DeviceType.WORKSTATION, false, "A. Nowak"));
        network.addDevice(new Device("SRV", "Serwer", DeviceType.SERVER, true, null));
        network.addDevice(new Device("DB", "Baza danych", DeviceType.DATABASE, true, null));

        network.connect("ROUTER", "PC1");
        network.connect("ROUTER", "PC2");
        network.connect("ROUTER", "SRV");
        network.connect("SRV", "DB");
    }

    // ---------- urządzenia ----------

    @Test
    void addedDeviceCanBeFoundById() {
        Device server = network.getDevice("SRV");

        assertEquals("Serwer", server.getName());
        assertEquals(DeviceType.SERVER, server.getType());
    }

    @Test
    void getDevicesKeepsInsertionOrder() {
        List<String> ids = network.getDevices().stream().map(Device::getId).toList();

        assertEquals(List.of("ROUTER", "PC1", "PC2", "SRV", "DB"), ids);
    }

    @Test
    void addingDuplicateIdThrows() {
        Device duplicate = new Device("PC1", "Inny PC1", DeviceType.WORKSTATION, false, null);

        assertThrows(IllegalArgumentException.class, () -> network.addDevice(duplicate));
    }

    @Test
    void getDeviceWithUnknownIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> network.getDevice("PC9"));
    }

    @Test
    void devicesListIsReadOnly() {
        List<Device> devices = network.getDevices();
        Device extra = new Device("PC3", "PC3", DeviceType.WORKSTATION, false, null);

        assertThrows(UnsupportedOperationException.class, () -> devices.add(extra));
    }

    // ---------- połączenia ----------

    @Test
    void connectionWorksInBothDirections() {
        assertTrue(network.areConnected("ROUTER", "PC1"));
        assertTrue(network.areConnected("PC1", "ROUTER"));
    }

    @Test
    void devicesWithoutDirectConnectionAreNotConnected() {
        assertFalse(network.areConnected("PC1", "PC2"));
        assertFalse(network.areConnected("ROUTER", "DB"));
    }

    @Test
    void connectWithUnknownIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> network.connect("ROUTER", "PC9"));
    }

    @Test
    void connectDeviceToItselfThrows() {
        assertThrows(IllegalArgumentException.class, () -> network.connect("PC1", "PC1"));
    }

    @Test
    void neighborsOfRouterAreAllDirectlyConnectedDevices() {
        List<String> ids = network.getNeighbors("ROUTER").stream().map(Device::getId).toList();

        assertEquals(List.of("PC1", "PC2", "SRV"), ids);
    }

    @Test
    void deviceWithoutConnectionsHasNoNeighbors() {
        network.addDevice(new Device("PC3", "PC3", DeviceType.WORKSTATION, false, null));

        assertTrue(network.getNeighbors("PC3").isEmpty());
    }

    @Test
    void eachConnectionIsListedOnce() {
        network.connect("ROUTER", "PC1"); // ta sama para jeszcze raz
        network.connect("PC1", "ROUTER"); // i w odwrotnej kolejności

        assertEquals(4, network.getConnections().size());
        assertEquals(new Connection("ROUTER", "PC1"), network.getConnections().getFirst());
    }

    // ---------- izolacja ----------

    @Test
    void activeNeighborsSkipIsolatedNeighbor() {
        network.getDevice("PC1").setIsolated(true);

        List<String> ids = network.getActiveNeighbors("ROUTER").stream().map(Device::getId).toList();

        assertEquals(List.of("PC2", "SRV"), ids);
    }

    @Test
    void isolatedDeviceHasNoActiveNeighbors() {
        network.getDevice("SRV").setIsolated(true);

        assertTrue(network.getActiveNeighbors("SRV").isEmpty());
    }

    @Test
    void isolationDoesNotRemoveConnections() {
        network.getDevice("SRV").setIsolated(true);

        assertTrue(network.areConnected("SRV", "DB"));
        assertEquals(2, network.getNeighbors("SRV").size());
    }
}
