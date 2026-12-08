package concurrency;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

// Gestiona les estacions de soldadura que comparteixen els robots.
public final class CentralSoldadura {
    // El semàfor té un permís per cada estació disponible.
    private final Semaphore places;
    // Cada posició guarda el nom del robot. Si és null, l’estació està lliure.
    private final String[] robotsPerEstacio;
    private final ReentrantLock lock = new ReentrantLock(true);
    private final Condition canviDeTorn = lock.newCondition();
    private final PriorityQueue<Peticio> cua = new PriorityQueue<>(
            Comparator.comparing(Peticio::normal).thenComparingLong(Peticio::ordre));
    private long ordreSeguent;

    private record Peticio(boolean normal, long ordre) {
    }

    // Començam amb totes les estacions lliures.
    public CentralSoldadura(int nombreEstacions) {
        if (nombreEstacions < 1) {
            throw new IllegalArgumentException("Cal almenys una estació de soldadura.");
        }
        places = new Semaphore(nombreEstacions);
        robotsPerEstacio = new String[nombreEstacions];
    }

    public int ocuparEstacio(String robot) throws InterruptedException {
        return ocuparEstacio(robot, 100);
    }

    public int ocuparEstacio(String robot, int bateria) throws InterruptedException {
        if (robot == null || robot.isBlank()) {
            throw new IllegalArgumentException("El robot ha de tenir un nom.");
        }
        if (bateria < 0 || bateria > 100) {
            throw new IllegalArgumentException("El nivell de bateria ha d'estar entre 0 i 100.");
        }

        lock.lockInterruptibly();
        try {
            // Els robots amb menys del 10 % van primers. Dins cada grup, va per ordre d'arribada.
            Peticio peticio = new Peticio(bateria >= 10, ordreSeguent++);
            cua.add(peticio);
            try {
                // Només el primer de la cua pot agafar un permís del semàfor.
                while (cua.peek() != peticio || !places.tryAcquire()) {
                    canviDeTorn.await();
                }
                return reservarEstacioLliure(robot);
            } finally {
                // Si el fil s'interromp mentre espera, també retiram la seva petició.
                cua.remove(peticio);
                canviDeTorn.signalAll();
            }
        } finally {
            lock.unlock();
        }
    }

    private int reservarEstacioLliure(String robot) {
        for (int estacio = 0; estacio < robotsPerEstacio.length; estacio++) {
            if (robotsPerEstacio[estacio] == null) {
                robotsPerEstacio[estacio] = robot;
                return estacio;
            }
        }

        // Si no trobam cap estació lliure, retornam el permís abans de donar l’error.
        places.release();
        throw new IllegalStateException("S'ha obtingut un permís sense cap estació lliure.");
    }

    // Comprovam que l’estació pertany al robot abans de tornar-la a deixar lliure.
    public void alliberarEstacio(int estacio, String robot) {
        lock.lock();
        try {
            if (robot == null || !robot.equals(robotsPerEstacio[estacio])) {
                throw new IllegalStateException("El robot no ocupa aquesta estació.");
            }

            // Deixam l'estació lliure, retornam el permís i avisam els robots de la cua.
            robotsPerEstacio[estacio] = null;
            places.release();
            canviDeTorn.signalAll();
        } finally {
            lock.unlock();
        }
    }

    // Retornam una còpia perquè des de fora no es pugui modificar l’array original.
    public String[] consultarEstacions() {
        lock.lock();
        try {
            return robotsPerEstacio.clone();
        } finally {
            lock.unlock();
        }
    }
}
