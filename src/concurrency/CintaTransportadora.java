package concurrency;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

// La cinta guarda les bateries que deixen els AGV i que després recullen els robots.
public final class CintaTransportadora {
    private final int capacitat;
    private final Queue<Integer> bateries = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock();
    private final Condition cintaNoPlena = lock.newCondition();
    private final Condition cintaNoBuida = lock.newCondition();

    public CintaTransportadora(int capacitat) {
        if (capacitat < 1) {
            throw new IllegalArgumentException("La cinta ha de tenir almenys una plaça.");
        }
        this.capacitat = capacitat;
    }

    public void deixarBateria(int idBateria) throws InterruptedException {
        lock.lockInterruptibly();
        try {
            // Si la cinta és plena, l'AGV espera i deixa anar el lock.
            while (bateries.size() == capacitat) {
                cintaNoPlena.await();
            }
            bateries.add(idBateria);

            // Ara hi ha una bateria disponible. Avisam un robot que estigui esperant.
            cintaNoBuida.signal();
        } finally {
            lock.unlock();
        }
    }

    public int recollirBateria() throws InterruptedException {
        lock.lockInterruptibly();
        try {
            // Quan el robot es desperta, torna a mirar si hi ha cap bateria.
            while (bateries.isEmpty()) {
                cintaNoBuida.await();
            }
            int idBateria = bateries.remove();

            // Hem fet lloc per a una altra bateria. Avisam un AGV que estigui esperant.
            cintaNoPlena.signal();
            return idBateria;
        } finally {
            lock.unlock();
        }
    }

    public int consultarOcupacio() {
        // El dashboard consulta la mida amb el mateix lock que fan servir els robots i els AGV.
        lock.lock();
        try {
            return bateries.size();
        } finally {
            lock.unlock();
        }
    }

    public int consultarCapacitat() {
        return capacitat;
    }
}
