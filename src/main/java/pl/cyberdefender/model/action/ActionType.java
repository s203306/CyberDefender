package pl.cyberdefender.model.action;

/**
 * Rodzaje akcji gracza. Nazwy stałych odpowiadają polu {@code id} w {@code actions.json}.
 */
public enum ActionType {
    /** Sprawdź logi – wskazówka, może zmienić status na „Podejrzane”. */
    VIEW_LOGS,
    /** Skanuj – pewna odpowiedź: czyste albo zainfekowane. */
    SCAN,
    /** Izoluj – odłącza urządzenie od sieci. */
    ISOLATE,
    /** Zablokuj konto – zatrzymuje logowanie skradzionym hasłem. */
    BLOCK_ACCOUNT,
    /** Przywróć – czyści odizolowane urządzenie i po 1 rundzie podłącza je z powrotem. */
    RESTORE
}
