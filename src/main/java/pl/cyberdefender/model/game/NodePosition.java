package pl.cyberdefender.model.game;

/**
 * Położenie urządzenia na mapie sieci, zapisane w scenariuszu.
 * <p>
 * Układ mapy nie jest liczony automatycznie – autor scenariusza ustawia węzły ręcznie
 * (patrz {@code docs/gui.md} §6.2). Współrzędne są w pikselach obszaru mapy.
 *
 * @param x odległość od lewej krawędzi mapy
 * @param y odległość od górnej krawędzi mapy
 */
public record NodePosition(double x, double y) {

    /**
     * Sprawdza, czy położenie leży w obszarze mapy.
     *
     * @throws IllegalArgumentException jeśli któraś współrzędna jest ujemna
     */
    public NodePosition {
        if (x < 0 || y < 0) {
            throw new IllegalArgumentException("Współrzędne nie mogą być ujemne: (" + x + ", " + y + ")");
        }
    }
}
