package simulation;

import concurrency.CintaTransportadora;
import concurrency.SupervisorCentral;

// Cada AGV du un grup de bateries a la cinta.
public final class AGVTask implements Runnable {
    private final SupervisorCentral supervisor;
    private final CintaTransportadora cinta;
    private final int primeraBateria;
    private final int totalBateries;

    public AGVTask(SupervisorCentral supervisor, CintaTransportadora cinta, int primeraBateria,
            int totalBateries) {
        this.supervisor = supervisor;
        this.cinta = cinta;
        this.primeraBateria = primeraBateria;
        this.totalBateries = totalBateries;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < totalBateries; i++) {
                supervisor.esperarFiEmergencia();
                Thread.sleep(180); // Simulam el trajecte fins a la cinta.
                supervisor.esperarFiEmergencia();
                cinta.deixarBateria(primeraBateria + i);
            }
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
        }
    }
}
