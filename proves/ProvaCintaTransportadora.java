import concurrency.CintaTransportadora;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

// Amb una sola plaça podem comprovar els dos casos d'espera.
public class ProvaCintaTransportadora {
    public static void main(String[] args) throws Exception {
        provarCintaBuida();
        provarCintaPlena();
        System.out.println("Prova correcta: el robot i l'AGV han esperat quan tocava.");
    }

    private static void provarCintaBuida() throws Exception {
        CintaTransportadora cinta = new CintaTransportadora(1);
        FutureTask<Integer> recollida = new FutureTask<>(cinta::recollirBateria);
        Thread robot = new Thread(recollida, "Robot");
        robot.setDaemon(true);
        robot.start();

        try {
            esperarQueEsBloquegi(robot);
            System.out.println("Cinta buida: el robot espera una bateria.");

            // Quan deixam la bateria, el robot s'ha de despertar i recollir-la.
            cinta.deixarBateria(1);
            if (recollida.get(5, TimeUnit.SECONDS) != 1) {
                throw new AssertionError("El robot no ha recollit la bateria esperada.");
            }
        } finally {
            robot.interrupt();
            robot.join(5000);
        }
    }

    private static void provarCintaPlena() throws Exception {
        CintaTransportadora cinta = new CintaTransportadora(1);
        cinta.deixarBateria(1);
        FutureTask<Void> lliurament = new FutureTask<>(() -> {
            cinta.deixarBateria(2);
            return null;
        });
        Thread agv = new Thread(lliurament, "AGV");
        agv.setDaemon(true);
        agv.start();

        try {
            esperarQueEsBloquegi(agv);
            System.out.println("Cinta plena: l'AGV espera que quedi una plaça lliure.");

            // Primer recollim la bateria que ja hi havia. Això permet que l'AGV deixi la segona.
            if (cinta.recollirBateria() != 1) {
                throw new AssertionError("La primera bateria encara hauria de ser a la cinta.");
            }
            lliurament.get(5, TimeUnit.SECONDS);
            if (cinta.recollirBateria() != 2) {
                throw new AssertionError("L'AGV no ha deixat la segona bateria.");
            }
        } finally {
            agv.interrupt();
            agv.join(5000);
        }
    }

    private static void esperarQueEsBloquegi(Thread fil) throws InterruptedException {
        // Esperam fins que el fil estigui aturat a la condició, amb un límit de cinc segons.
        long limit = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (fil.isAlive() && System.nanoTime() < limit) {
            if (fil.getState() == Thread.State.WAITING) {
                return;
            }
            Thread.sleep(5);
        }
        throw new AssertionError("El fil " + fil.getName() + " hauria d'estar esperant.");
    }
}
