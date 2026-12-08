import concurrency.CentralSoldadura;
import java.util.Arrays;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Prova amb quatre robots que comparteixen dues estacions de soldadura.
public class ProvaSoldadura {
    public static void main(String[] args) throws InterruptedException {
        CentralSoldadura central = new CentralSoldadura(2);
        // El main espera fins que hagin entrat dos robots.
        CountDownLatch primersDos = new CountDownLatch(2);
        // Els robots es queden dins les estacions fins que el main acabi la comprovació.
        CountDownLatch permetreSortida = new CountDownLatch(1);
        ConcurrentLinkedQueue<Throwable> errors = new ConcurrentLinkedQueue<>();
        Thread[] robots = new Thread[4];

        // Cada robot funciona en un fil diferent.
        for (int i = 0; i < robots.length; i++) {
            robots[i] = new Thread(() -> soldar(central, primersDos, permetreSortida),
                    "Robot-" + (i + 1));
            // Guardam els errors dels fils perquè el main els pugui comprovar.
            robots[i].setUncaughtExceptionHandler((fil, error) -> errors.add(error));
            robots[i].start();
        }

        try {
            // Si en cinc segons no han entrat dos robots, la prova falla.
            if (!primersDos.await(5, TimeUnit.SECONDS)) {
                throw new AssertionError("Dos robots haurien de poder soldar en paral·lel.");
            }

            // Comprovam que les dues estacions estan ocupades per robots diferents.
            String[] estacions = central.consultarEstacions();
            if (estacions[0] == null || estacions[1] == null || estacions[0].equals(estacions[1])) {
                throw new AssertionError("Les dues estacions han de tenir robots diferents.");
            }
            System.out.println("Dues estacions ocupades: " + Arrays.toString(estacions));
        } finally {
            // Encara que falli la comprovació, deixam sortir els robots i esperam que acabin.
            permetreSortida.countDown();
            for (Thread robot : robots) {
                robot.join(5000);
                // Si algun fil encara està actiu després de l’espera, interrompem els robots.
                if (robot.isAlive()) {
                    for (Thread fil : robots) {
                        fil.interrupt();
                    }
                    throw new AssertionError("Un robot encara està bloquejat.");
                }
            }
        }

        if (!errors.isEmpty()) {
            throw new AssertionError("Error en un robot.", errors.element());
        }
        // En acabar la prova, totes les estacions han de tornar a estar lliures.
        if (Arrays.stream(central.consultarEstacions()).anyMatch(robot -> robot != null)) {
            throw new AssertionError("Totes les estacions haurien de quedar lliures.");
        }
        System.out.println("Prova correcta: els quatre robots han acabat.");
    }

    // Això és el que fa cada robot per simular la soldadura.
    private static void soldar(CentralSoldadura central, CountDownLatch primersDos,
            CountDownLatch permetreSortida) {
        String robot = Thread.currentThread().getName();
        try {
            int estacio = central.ocuparEstacio(robot);
            try {
                System.out.printf("%s entra a l'estació %d.%n", robot, estacio + 1);
                // Avisam que el robot ha entrat i esperam el senyal per sortir.
                primersDos.countDown();
                permetreSortida.await();
                System.out.printf("%s acaba a l'estació %d.%n", robot, estacio + 1);
            } finally {
                // Alliberam l’estació encara que el fil s’interrompi mentre espera.
                central.alliberarEstacio(estacio, robot);
            }
        } catch (InterruptedException error) {
            // Restablim l’estat d’interrupció del fil abans de comunicar l’error.
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Robot interromput durant la prova.", error);
        }
    }
}
