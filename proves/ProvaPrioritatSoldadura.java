import concurrency.CentralSoldadura;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

// Mantenim una estació ocupada perquè els robots hagin de fer cua.
public class ProvaPrioritatSoldadura {
    public static void main(String[] args) throws InterruptedException {
        CentralSoldadura central = new CentralSoldadura(1);
        List<String> ordre = new ArrayList<>();
        Thread[] robots = {
            crearRobot(central, ordre, "Normal-10", 10),
            crearRobot(central, ordre, "Normal-60", 60),
            crearRobot(central, ordre, "Crític-9", 9),
            crearRobot(central, ordre, "Crític-5", 5)
        };
        int estacio = central.ocuparEstacio("Robot-inicial");

        try {
            try {
                for (Thread robot : robots) {
                    robot.start();
                    esperarQueFaciCua(robot);
                }
            } finally {
                central.alliberarEstacio(estacio, "Robot-inicial");
            }

            for (Thread robot : robots) {
                robot.join(5000);
                if (robot.isAlive()) {
                    throw new AssertionError(robot.getName() + " encara està esperant.");
                }
            }

            // El 10 % és normal. Entre robots del mateix grup, entra el que ha arribat primer.
            List<String> esperat = List.of("Crític-9", "Crític-5", "Normal-10", "Normal-60");
            if (!ordre.equals(esperat)) {
                throw new AssertionError("Ordre incorrecte: " + ordre);
            }
            System.out.println("Ordre d'arribada: Normal-10, Normal-60, Crític-9, Crític-5");
            System.out.println("Ordre d'entrada: " + String.join(", ", ordre));
            System.out.println("Prova correcta: els robots amb menys del 10 % entren primer.");
        } finally {
            for (Thread robot : robots) {
                robot.interrupt();
            }
            for (Thread robot : robots) {
                robot.join(5000);
            }
        }
    }

    private static Thread crearRobot(CentralSoldadura central, List<String> ordre,
            String nom, int bateria) {
        return new Thread(() -> {
            try {
                int estacio = central.ocuparEstacio(nom, bateria);
                try {
                    // Com que només hi ha una estació, entra un sol fil a la vegada en aquesta part.
                    ordre.add(nom);
                } finally {
                    central.alliberarEstacio(estacio, nom);
                }
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
            }
        }, nom);
    }

    private static void esperarQueFaciCua(Thread robot) throws InterruptedException {
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (robot.isAlive() && System.nanoTime() < limit) {
            if (robot.getState() == Thread.State.WAITING) {
                return;
            }
            Thread.sleep(5);
        }
        throw new AssertionError(robot.getName() + " hauria d'estar fent cua.");
    }
}
