import java.io.IOException;
import java.util.Arrays;
import java.util.Random;

// PARTE 3: Relógios Vetoriais
// Este programa demonstra o algoritmo de relógios vetoriais.
// Cada processo tem um vetor V[i] de tamanho N (número de processos):
// - Evento local: V[i][i]++
// - Envio de mensagem: envia cópia de V[i]
// - Recepção: V[i][j] = max(V[i][j], Vmsg[j]) para todo j, depois V[i][i]++
// Objetivo: Determinar a concorrência entre eventos usando vetores.
public class Simulation {
    
    // Portas UDP para os 3 processos (diferentes das partes anteriores)
    private static final int PORT_P1 = 7001;
    private static final int PORT_P2 = 7002;
    private static final int PORT_P3 = 7003;
    
    private static final int NUM_PROCESSES = 3; // Número total de processos
    
    private static ProcessVectorClock process1, process2, process3;
    
    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println("PARTE 3: Relogios Vetoriais");
        System.out.println("============================================\n");
        System.out.println("Algoritmo de Relogios Vetoriais:");
        System.out.println("1. Cada processo tem vetor V[i] de tamanho N");
        System.out.println("2. Evento local: V[i][i]++");
        System.out.println("3. Envio: envia cópia de V[i]");
        System.out.println("4. Recepção: V[i][j] = max(V[i][j], Vmsg[j]) para todo j, depois V[i][i]++\n");
        
        try {
            // Configurar processo 1: pode enviar para processo 2 e 3
            // IDs dos processos: P1=0, P2=1, P3=2 (índices do vetor)
            int[] portsP1 = {PORT_P2, PORT_P3};
            process1 = new ProcessVectorClock(0, PORT_P1, portsP1, NUM_PROCESSES);
            
            // Configurar processo 2: pode enviar para processo 1 e 3
            int[] portsP2 = {PORT_P1, PORT_P3};
            process2 = new ProcessVectorClock(1, PORT_P2, portsP2, NUM_PROCESSES);
            
            // Configurar processo 3: pode enviar para processo 1 e 2
            int[] portsP3 = {PORT_P1, PORT_P2};
            process3 = new ProcessVectorClock(2, PORT_P3, portsP3, NUM_PROCESSES);
            
            // Inicializar todos os processos (criar sockets)
            process1.start();
            process2.start();
            process3.start();
            
            // Aguardar um pouco para garantir que todos os sockets estão prontos
            Thread.sleep(300);
            
            // Iniciar threads de recebimento para cada processo
            process1.startReceiving();
            process2.startReceiving();
            process3.startReceiving();
            
            // Aguardar um pouco mais para garantir que as threads iniciaram
            Thread.sleep(300);
            
            System.out.println("Iniciando simulacao com relogios vetoriais...\n");
            
            // Criar threads para cada processo executar eventos
            Thread threadP1 = new Thread(() -> simularProcesso(process1, "Processo 1"));
            Thread threadP2 = new Thread(() -> simularProcesso(process2, "Processo 2"));
            Thread threadP3 = new Thread(() -> simularProcesso(process3, "Processo 3"));
            
            // Iniciar todas as threads
            threadP1.start();
            threadP2.start();
            threadP3.start();
            
            // Aguardar todas as threads terminarem
            threadP1.join();
            threadP2.join();
            threadP3.join();
            
            // Aguardar um pouco para garantir que todas as mensagens foram recebidas
            System.out.println("\nAguardando recebimento de todas as mensagens...");
            Thread.sleep(2000);
            
            System.out.println("\n============================================");
            System.out.println("Simulacao concluida!");
            System.out.println("============================================");
            System.out.println("\nVetores finais:");
            System.out.println(String.format("Processo 1: %s", Arrays.toString(process1.getVectorClock())));
            System.out.println(String.format("Processo 2: %s", Arrays.toString(process2.getVectorClock())));
            System.out.println(String.format("Processo 3: %s", Arrays.toString(process3.getVectorClock())));
            
        } catch (Exception e) {
            System.err.println("Erro na simulação: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Encerrar todos os processos
            if (process1 != null) process1.stop();
            if (process2 != null) process2.stop();
            if (process3 != null) process3.stop();
        }
    }
    
    // Simula o comportamento de um processo com eventos locais e envio de mensagens
    private static void simularProcesso(ProcessVectorClock process, String processName) {
        Random random = new Random();
        int numEventos = 5; // Cada processo executa 5 eventos (locais ou envio)
        
        try {
            for (int i = 1; i <= numEventos; i++) {
                // Escolher aleatoriamente: evento local ou envio de mensagem
                boolean isLocal = random.nextBoolean();
                
                if (isLocal && i > 1) {
                    // Evento local: V[i][i]++
                    String descricao = String.format("Processamento local #%d", i);
                    process.localEvent(descricao);
                } else {
                    // Envio de mensagem
                    int destino = random.nextInt(2); // 0 ou 1
                    String mensagem = String.format("MSG-%d", i);
                    process.sendMessage(destino, mensagem);
                }
                
                // Sleep variando: entre 200ms e 800ms
                int sleepTime = 200 + random.nextInt(600);
                Thread.sleep(sleepTime);
            }
            
            System.out.println(String.format("[%s] Finalizou execucao | Vetor final: %s", 
                                            processName, Arrays.toString(process.getVectorClock())));
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println(String.format("[%s] Erro ao enviar mensagem: %s", processName, e.getMessage()));
        }
    }
}
