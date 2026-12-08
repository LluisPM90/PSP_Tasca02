package concurrency;

// Controla la parada d'emergència que comparteixen els robots i els AGV.
public final class SupervisorCentral {
    private boolean emergenciaActiva;

    public synchronized void activarEmergencia() {
        emergenciaActiva = true;
    }

    public synchronized void esperarFiEmergencia() throws InterruptedException {
        // Els robots i els AGV criden aquest mètode quan arriben a un punt de control.
        // Amb wait deixen anar el monitor perquè el supervisor pugui resoldre l'emergència.
        while (emergenciaActiva) {
            wait();
        }
    }

    public synchronized void resoldreEmergencia() {
        emergenciaActiva = false;
        // Despertam tots els fils perquè tornin a comprovar si poden continuar.
        notifyAll();
    }

    public synchronized boolean hiHaEmergencia() {
        return emergenciaActiva;
    }
}
