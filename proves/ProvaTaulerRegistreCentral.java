import concurrency.TaulerRegistreCentral;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

// Quatre robots intenten signar al mateix tauler.
public class ProvaTaulerRegistreCentral {
    public static void main(String[] args) throws Exception {
        TaulerRegistreCentral tauler = new TaulerRegistreCentral();
        CountDownLatch inici = new CountDownLatch(1);
        int certificatsPerRobot = 100;
        Thread[] robots = new Thread[4];
        List<FutureTask<List<Integer>>> tasques = new ArrayList<>();

        try {
            for (int i = 0; i < robots.length; i++) {
                String nom = "Robot-" + (i + 1);
                FutureTask<List<Integer>> tasca = new FutureTask<>(() -> {
                    inici.await();
                    List<Integer> numeros = new ArrayList<>();
                    for (int certificat = 0; certificat < certificatsPerRobot; certificat++) {
                        numeros.add(tauler.signarCertificat(nom));
                    }
                    return numeros;
                });
                tasques.add(tasca);
                robots[i] = new Thread(tasca, nom);
                robots[i].start();
            }

            // Donam el mateix senyal de sortida als quatre robots.
            inici.countDown();
            List<List<Integer>> numerosPerRobot = new ArrayList<>();
            for (FutureTask<List<Integer>> tasca : tasques) {
                numerosPerRobot.add(tasca.get(5, TimeUnit.SECONDS));
            }

            List<String> signatures = tauler.consultarSignatures();
            if (signatures.size() != robots.length * certificatsPerRobot) {
                throw new AssertionError("El tauler ha de contenir tots els certificats.");
            }

            // Cada número ha de ser únic i ha d'apuntar al robot que l'ha rebut.
            boolean[] comprovat = new boolean[signatures.size()];
            for (int i = 0; i < robots.length; i++) {
                for (int numero : numerosPerRobot.get(i)) {
                    int posicio = numero - 1;
                    if (posicio < 0 || posicio >= comprovat.length || comprovat[posicio]
                            || !robots[i].getName().equals(signatures.get(posicio))) {
                        throw new AssertionError("Número de certificat incorrecte: " + numero);
                    }
                    comprovat[posicio] = true;
                }
            }
            System.out.printf("Prova correcta: %d certificats signats per %d robots.%n",
                    signatures.size(), robots.length);
        } finally {
            // Si la prova falla, interrompem els fils que encara puguin estar esperant.
            for (Thread robot : robots) {
                if (robot != null) {
                    robot.interrupt();
                    robot.join(5000);
                }
            }
        }
    }
}
