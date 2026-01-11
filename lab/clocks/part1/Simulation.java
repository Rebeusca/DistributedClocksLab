import java.io.IOException;
import java.util.Random;

// PARTE 1: Simulando Eventos Distribuídos com Relógios Físicos
// Este programa cria 3 processos que trocam mensagens via UDP.
// Cada processo mantém seu relógio físico local (System.currentTimeMillis())
// e registra cada evento (envio/recebimento) com timestamp físico.
// Objetivo: Mostrar que a ordem dos eventos pode parecer incorreta
// sem controle lógico, devido à falta de sincronização dos relógios físicos.
public class Simulation {
    
    // Portas UDP para os 3 processos
    private static final int PORT_P1 = 5001;
    private static final int PORT_P2 = 5002;
    private static final int PORT_P3 = 5003;
    
    private static Process process1, process2, process3;
    
    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println("PARTE 1: Eventos Distribuídos - Relógios Físicos");
        System.out.println("============================================\n");
        System.out.println("Criando 3 processos que trocam mensagens via UDP...");
        System.out.println("Cada processo usa seu próprio relógio físico.\n");
        
        try {
            // Configurar processo 1: pode enviar para processo 2 e 3
            int[] portsP1 = {PORT_P2, PORT_P3};
            process1 = new Process(1, PORT_P1, portsP1);
            
            // Configurar processo 2: pode enviar para processo 1 e 3
            int[] portsP2 = {PORT_P1, PORT_P3};
            process2 = new Process(2, PORT_P2, portsP2);
            
            // Configurar processo 3: pode enviar para processo 1 e 2
            int[] portsP3 = {PORT_P1, PORT_P2};
            process3 = new Process(3, PORT_P3, portsP3);
            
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
            
            System.out.println("Iniciando simulação de troca de mensagens...\n");
            
            // Criar threads para cada processo enviar mensagens
            Thread threadP1 = new Thread(() -> simularEnvio(process1, "Processo 1"));
            Thread threadP2 = new Thread(() -> simularEnvio(process2, "Processo 2"));
            Thread threadP3 = new Thread(() -> simularEnvio(process3, "Processo 3"));
            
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
            System.out.println("Simulação concluída!");
            System.out.println("============================================");
            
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
    
    // Simula o comportamento de um processo enviando mensagens
    // com intervalos de tempo variáveis (sleep variando)
    // @param process O processo que vai enviar mensagens
    // @param processName Nome do processo para logs
    private static void simularEnvio(Process process, String processName) {
        Random random = new Random();
        int numMensagens = 4;
        
        try {
            for (int i = 1; i <= numMensagens; i++) {
                // Escolher destino aleatório (0 = primeiro processo, 1 = segundo)
                int destino = random.nextInt(2);
                
                // Enviar mensagem
                String mensagem = String.format("MSG-%d", i);
                process.sendMessage(destino, mensagem);
                
                // Sleep variando: entre 200ms e 800ms
                int sleepTime = 200 + random.nextInt(600);
                Thread.sleep(sleepTime);
            }
            
            System.out.println(String.format("[%s] Finalizou envio de mensagens", processName));
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (IOException e) {
            System.err.println(String.format("[%s] Erro ao enviar mensagem: %s", processName, e.getMessage()));
        }
    }
}
