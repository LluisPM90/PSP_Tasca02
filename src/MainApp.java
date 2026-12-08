import concurrency.CentralSoldadura;
import concurrency.CintaTransportadora;
import concurrency.SupervisorCentral;
import concurrency.TaulerRegistreCentral;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.concurrent.atomic.AtomicReference;
import simulation.AGVTask;
import simulation.RobotTask;

// Posa en marxa la simulació i espera que acabin tots els fils.
public class MainApp {
    public static void main(String[] args) throws InterruptedException {
        SupervisorCentral supervisor = new SupervisorCentral();
        CentralSoldadura soldadura = new CentralSoldadura(3);
        CintaTransportadora cinta = new CintaTransportadora(2);
        TaulerRegistreCentral tauler = new TaulerRegistreCentral();
        int pecesPerRobot = 2;
        int totalAgvs = 2;
        int[] bateriesInicials = {75, 55, 10, 5};
        RobotTask[] robots = new RobotTask[bateriesInicials.length];
        List<Thread> treballadors = new ArrayList<>();

        for (int i = 0; i < robots.length; i++) {
            String nom = "Robot-" + (i + 1);
            robots[i] = new RobotTask(nom, pecesPerRobot, bateriesInicials[i], supervisor,
                    soldadura, cinta, tauler);
            treballadors.add(new Thread(robots[i], nom));
        }

        // Preparam una bateria per peça i repartim els lliuraments entre els AGV.
        int totalPeces = robots.length * pecesPerRobot;
        for (int i = 0; i < totalAgvs; i++) {
            int inici = i * totalPeces / totalAgvs;
            int fi = (i + 1) * totalPeces / totalAgvs;
            AGVTask agv = new AGVTask(supervisor, cinta, inici + 1, fi - inici);
            treballadors.add(new Thread(agv, "AGV-" + (i + 1)));
        }

        Thread filPrincipal = Thread.currentThread();
        AtomicReference<Throwable> error = new AtomicReference<>();
        for (Thread fil : treballadors) {
            // Si un treballador falla, avisam el main perquè no quedi esperant els altres.
            fil.setUncaughtExceptionHandler((treballador, causa) -> {
                error.compareAndSet(null, causa);
                filPrincipal.interrupt();
            });
        }

        Thread dashboard = new Thread(() -> mostrarEstatPeriodic(supervisor, soldadura, cinta, robots),
                "Dashboard");
        try {
            treballadors.forEach(Thread::start);
            dashboard.start();

            Thread.sleep(350);
            supervisor.activarEmergencia();
            System.out.println("Supervisor: parada d'emergència per sobreescalfament.");
            Thread.sleep(900);
            supervisor.resoldreEmergencia();
            System.out.println("Supervisor: emergència resolta.");

            for (Thread fil : treballadors) {
                fil.join();
            }
        } catch (InterruptedException interrupcio) {
            if (error.get() != null) {
                throw new IllegalStateException("Ha fallat un treballador.", error.get());
            }
            throw interrupcio;
        } finally {
            // Això també s'executa si el main s'interromp amb algun fil encara en marxa.
            treballadors.forEach(Thread::interrupt);
            dashboard.interrupt();
            supervisor.resoldreEmergencia();
            for (Thread fil : treballadors) {
                fil.join();
            }
            dashboard.join();
        }

        int certificats = tauler.consultarSignatures().size();
        if (certificats != totalPeces || cinta.consultarOcupacio() != 0) {
            throw new IllegalStateException("La simulació ha acabat amb feina pendent.");
        }
        System.out.printf("Simulació acabada: %d de %d certificats signats.%n", certificats, totalPeces);
    }

    private static void mostrarEstatPeriodic(SupervisorCentral supervisor, CentralSoldadura soldadura,
            CintaTransportadora cinta, RobotTask[] robots) {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                String[] estacions = soldadura.consultarEstacions();
                StringJoiner ocupacio = new StringJoiner(", ");
                for (int i = 0; i < estacions.length; i++) {
                    String robot = estacions[i] == null ? "lliure" : estacions[i];
                    ocupacio.add((i + 1) + "=" + robot);
                }

                StringJoiner estats = new StringJoiner(", ");
                for (int i = 0; i < robots.length; i++) {
                    estats.add("Robot-" + (i + 1) + "=" + robots[i].consultarEstat()
                            + " (" + robots[i].consultarBateria() + " %)");
                }
                String fabrica = supervisor.hiHaEmergencia() ? "EMERGÈNCIA" : "EN MARXA";
                System.out.printf("[%s] Estacions %s | Cinta %d/%d | %s%n", fabrica, ocupacio,
                        cinta.consultarOcupacio(), cinta.consultarCapacitat(), estats);
                Thread.sleep(300);
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
