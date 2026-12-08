package simulation;

import concurrency.CentralSoldadura;
import concurrency.CintaTransportadora;
import concurrency.SupervisorCentral;
import concurrency.TaulerRegistreCentral;

// Cada robot solda una peça, canvia la bateria i en signa el certificat.
public final class RobotTask implements Runnable {
    private final String nom;
    private final int peces;
    private final SupervisorCentral supervisor;
    private final CentralSoldadura soldadura;
    private final CintaTransportadora cinta;
    private final TaulerRegistreCentral tauler;

    // El dashboard llegeix l'estat i la bateria des d'un altre fil.
    private volatile String estat = "preparat";
    private volatile int bateria;

    public RobotTask(String nom, int peces, int bateriaInicial, SupervisorCentral supervisor,
            CentralSoldadura soldadura, CintaTransportadora cinta, TaulerRegistreCentral tauler) {
        this.nom = nom;
        this.peces = peces;
        this.bateria = bateriaInicial;
        this.supervisor = supervisor;
        this.soldadura = soldadura;
        this.cinta = cinta;
        this.tauler = tauler;
    }

    @Override
    public void run() {
        try {
            for (int peca = 0; peca < peces; peca++) {
                puntDeControl();
                estat = "esperant estació";
                int estacio = soldadura.ocuparEstacio(nom, bateria);
                try {
                    puntDeControl();
                    estat = "soldant a l'estació " + (estacio + 1);
                    Thread.sleep(600);
                    bateria = Math.max(0, bateria - 5);
                } finally {
                    // Si s'interromp el robot mentre solda, l'estació torna a quedar lliure.
                    soldadura.alliberarEstacio(estacio, nom);
                }

                puntDeControl();
                estat = "esperant bateria";
                // Canviam la bateria després de soldar. Les bateries dels AGV arriben carregades.
                cinta.recollirBateria();
                bateria = 100;

                puntDeControl();
                estat = "signant el certificat";
                tauler.signarCertificat(nom);
            }
            estat = "acabat";
        } catch (InterruptedException error) {
            estat = "interromput";
            Thread.currentThread().interrupt();
        }
    }

    private void puntDeControl() throws InterruptedException {
        estat = "al punt de control";
        supervisor.esperarFiEmergencia();
    }

    public String consultarEstat() {
        return estat;
    }

    public int consultarBateria() {
        return bateria;
    }
}
