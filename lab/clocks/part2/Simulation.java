import java.io.IOException;
import java.util.Random;

// PARTE 2: Relógio Lógico de Lamport
// Este programa demonstra o algoritmo de relógio lógico de Lamport.
// Cada processo mantém um contador L(p) começando em 0:
// - Incrementa L(p) a cada evento interno
// - Ao enviar uma mensagem, envia o valor de L(p)
// - Ao receber, L(p) = max(L(recebido), L(p)) + 1
// Objetivo: Observar a consistência causal entre eventos.
public class Simulation {
    
    // Portas UDP para os 3 processos (diferentes da Parte 1 para evitar conflito)
    private static final int PORT_P1 = 6001;
    private static final int PORT_P2 = 6002;
    private static final int PORT_P3 = 6003;
    
    private static ProcessLamport process1, process2, process3;
    
    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println("PARTE 2: Relogio Logico de Lamport");
        System.out.println("============================================\n");
        System.out.println("Algoritmo de Lamport:");
        System.out.println("1. L(p) inicia em 0");
        System.out.println("2. Evento interno: L(p)++");
        System.out.println("3. Envio: envia L(p) junto com a mensagem");
        System.out.println("4. Recebimento: L(p) = max(L(recebido), L(p)) + 1\n");
        
        try {
            // Configurar processo 1: pode enviar para processo 2 e 3
            int[] portsP1 = {PORT_P2, PORT_P3};
            process1 = new ProcessLamport(1, PORT_P1, portsP1);
            
            // Configurar processo 2: pode enviar para processo 1 e 3
            int[] portsP2 = {PORT_P1, PORT_P3};
            process2 = new ProcessLamport(2, PORT_P2, portsP2);
            
            // Configurar processo 3: pode enviar para processo 1 e 2
            int[] portsP3 = {PORT_P1, PORT_P2};
            process3 = new ProcessLamport(3, PORT_P3, portsP3);
            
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
            
            System.out.println("Iniciando simulacao com relogios logicos de Lamport...\n");
            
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
            System.out.println("\nRelogios logicos finais:");
            System.out.println(String.format("Processo 1: L(p) = %d", process1.getLogicalClock()));
            System.out.println(String.format("Processo 2: L(p) = %d", process2.getLogicalClock()));
            System.out.println(String.format("Processo 3: L(p) = %d", process3.getLogicalClock()));
            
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
    
    // Simula o comportamento de um processo com eventos internos e envio de mensagens
    private static void simularProcesso(ProcessLamport process, String processName) {
        Random random = new Random();
        int numEventos = 5; // Cada processo executa 5 eventos (internos ou envio)
        
        try {
            for (int i = 1; i <= numEventos; i++) {
                // Escolher aleatoriamente: evento interno ou envio de mensagem
                boolean isInternal = random.nextBoolean();
                
                if (isInternal && i > 1) {
                    // Evento interno: incrementa L(p) antes do evento
                    String descricao = String.format("Processamento interno #%d", i);
                    process.internalEvent(descricao);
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
            
            System.out.println(String.format("[%s] Finalizou execucao | L(p) final: %d", 
                                            processName, process.getLogicalClock()));
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println(String.format("[%s] Erro ao enviar mensagem: %s", processName, e.getMessage()));
        }
    }
}
