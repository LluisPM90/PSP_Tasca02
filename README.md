# CyberAssembly

Pràctica 02 de Programació de Serveis i Processos, DAM, curs 2026–2027.  
**Autor** Lluís Pérez Muñoz

CyberAssembly simula una línia de producció amb quatre robots, dos AGV, tres estacions de soldadura i una cinta amb capacitat per a dues bateries. Cada robot solda dues peces i signa un certificat de qualitat per peça.

## Com executar-la

1. Obre la carpeta del projecte a VS Code amb un JDK 21 i l’extensió **Extension Pack for Java**.
2. Ves a **Run and Debug**, selecciona **Simulació CyberAssembly** i prem **F5**.
3. Observa el dashboard del terminal. Mostra les estacions, l’ocupació de la cinta i l’estat i la càrrega de cada robot. Durant l’execució, el supervisor simula un sobreescalfament i després resol la incidència.

Al final, han d’aparèixer **8 de 8 certificats signats**. L’ordre en què treballen els robots pot variar entre execucions.

## Sincronització

| Component | Com coordina els fils |
| --- | --- |
| Estacions de soldadura | Un `Semaphore(N)` limita el nombre de robots que poden ocupar una estació. Un `ReentrantLock` protegeix la cua i l’assignació d’estacions concretes. |
| Cinta transportadora | Un `ReentrantLock` i les condicions `cintaNoPlena` i `cintaNoBuida` fan esperar els AGV quan la cinta és plena i els robots quan és buida. |
| Tauler de registre | Un `Semaphore(1)` permet que només un robot signi cada vegada. |
| Emergència | El supervisor comprova l’estat del monitor amb `synchronized` i fa servir `wait()` dins un `while`. En resoldre l’emergència, `notifyAll()` desperta els fils que esperen en un punt de control. |
| Tancament | `MainApp` espera els fils amb `join()`. Els fils gestionen les interrupcions i cada robot allibera l’estació dins un bloc `finally`. |

### Opció A. Prioritat per bateria

Quan es desocupa una estació, els robots amb **menys del 10 %** de bateria tenen prioritat sobre els robots normals que estan fent cua. Dins cada grup, entren per ordre d’arribada. Un robot amb un 10 % exacte entra al grup normal.

## Proves a VS Code

| Configuració de Run and Debug | Què comprova |
| --- | --- |
| Prova de soldadura | Dos robots ocupen dues estacions diferents i tots quatre poden acabar. |
| Prova de prioritat per bateria | Els robots amb un 9 % i un 5 % entren abans dels que tenen un 10 % i un 60 %, tot i haver arribat més tard. |
| Prova de la cinta transportadora | Amb una plaça, el robot espera si la cinta és buida i l’AGV espera si és plena. |
| Prova del tauler de registre | Quatre robots signen 400 certificats amb números únics. |
| Prova de parada d’emergència | Dos robots i un AGV esperen al punt de control i continuen quan es resol la incidència. |
