import concurrency.SupervisorCentral;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Simulam dos robots i un AGV que coincideixen en una parada d'emergència.
public class ProvaSupervisorCentral {
    public static void main(String[] args) throws InterruptedException {
        SupervisorCentral supervisor = new SupervisorCentral();
        String[] noms = {"Robot-1", "Robot-2", "AGV-1"};
        Thread[] fils = new Thread[noms.length];
        CountDownLatch hanContinuat = new CountDownLatch(noms.length);

        supervisor.activarEmergencia();
        try {
            for (int i = 0; i < noms.length; i++) {
                fils[i] = new Thread(() -> passarPuntControl(supervisor, hanContinuat), noms[i]);
                fils[i].start();
            }

            esperarQueSAturin(fils);
            if (!supervisor.hiHaEmergencia() || hanContinuat.getCount() != fils.length) {
                throw new AssertionError("Cap fil hauria de passar el punt de control.");
            }
            System.out.println("Emergència activa: els dos robots i l'AGV esperen.");

            supervisor.resoldreEmergencia();
            if (!hanContinuat.await(5, TimeUnit.SECONDS) || supervisor.hiHaEmergencia()) {
                throw new AssertionError("Tots els fils haurien de poder continuar.");
            }
            System.out.println("Prova correcta: tots els fils han reprès la feina.");
        } finally {
            // Si la prova falla, desbloquejam i esperam els fils abans de sortir.
            supervisor.resoldreEmergencia();
            for (Thread fil : fils) {
                if (fil != null) {
                    fil.interrupt();
                    fil.join(5000);
                }
            }
        }
    }

    private static void passarPuntControl(SupervisorCentral supervisor, CountDownLatch hanContinuat) {
        try {
            supervisor.esperarFiEmergencia();
            hanContinuat.countDown();
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }

    private static void esperarQueSAturin(Thread[] fils) throws InterruptedException {
        // Esperam que cada fil arribi al wait abans de resoldre l'emergència.
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        for (Thread fil : fils) {
            while (fil.isAlive() && fil.getState() != Thread.State.WAITING
                    && System.nanoTime() < limit) {
                Thread.sleep(5);
            }
            if (fil.getState() != Thread.State.WAITING) {
                throw new AssertionError(fil.getName() + " hauria d'estar esperant.");
            }
        }
    }
}
