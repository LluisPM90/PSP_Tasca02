package concurrency;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

// Guarda en ordre els certificats de qualitat que signen els robots.
public final class TaulerRegistreCentral {
    private final Semaphore permis = new Semaphore(1);
    private final List<String> signatures = new ArrayList<>();

    public int signarCertificat(String robot) throws InterruptedException {
        if (robot == null || robot.isBlank()) {
            throw new IllegalArgumentException("El robot ha de tenir un nom.");
        }

        // Només hi ha un permís. Si un robot està signant, els altres esperen.
        permis.acquire();
        try {
            signatures.add(robot);
            return signatures.size(); // La primera signatura té el número 1.
        } finally {
            permis.release();
        }
    }

    public List<String> consultarSignatures() throws InterruptedException {
        // Agafam el mateix permís per copiar la llista mentre ningú hi escriu.
        permis.acquire();
        try {
            return List.copyOf(signatures);
        } finally {
            permis.release();
        }
    }
}
