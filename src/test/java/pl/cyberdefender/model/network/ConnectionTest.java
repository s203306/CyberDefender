package pl.cyberdefender.model.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ConnectionTest {

    @Test
    void storesBothIds() {
        Connection connection = new Connection("ROUTER", "PC1");

        assertEquals("ROUTER", connection.firstId());
        assertEquals("PC1", connection.secondId());
    }

    @Test
    void rejectsConnectionToItself() {
        assertThrows(IllegalArgumentException.class, () -> new Connection("PC1", "PC1"));
    }

    @Test
    void rejectsNullId() {
        assertThrows(IllegalArgumentException.class, () -> new Connection(null, "PC1"));
    }

    @Test
    void recordsWithSameIdsAreEqual() {
        assertEquals(new Connection("SRV", "DB"), new Connection("SRV", "DB"));
    }
}
