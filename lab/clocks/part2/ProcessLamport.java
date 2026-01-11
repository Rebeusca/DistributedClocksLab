import java.io.IOException;
import java.net.*;

// Representa um processo distribuído usando Relógio Lógico de Lamport.
// Cada processo mantém um contador L(p) que começa em 0.
// Regras do algoritmo de Lamport:
// - Incrementa L(p) a cada evento interno
// - Ao enviar mensagem, envia o valor de L(p)
// - Ao receber, L(p) = max(L(recebido), L(p)) + 1
public class ProcessLamport {
    private final int processId;        // ID do processo (1, 2 ou 3)
    private final int port;             // Porta UDP deste processo
    private final int[] otherPorts;     // Portas dos outros processos
    private DatagramSocket socket;      // Socket UDP
    private boolean running;            // Flag para controlar o loop de recebimento
    private long logicalClock;          // Relógio lógico L(p) do algoritmo de Lamport
    
    public ProcessLamport(int processId, int port, int[] otherPorts) {
        this.processId = processId;
        this.port = port;
        this.otherPorts = otherPorts;
        this.running = false;
        this.logicalClock = 0;  // Inicializa L(p) = 0
    }
    
    // Inicializa o socket UDP
    public void start() throws SocketException {
        socket = new DatagramSocket(port);
        running = true;
        System.out.println(String.format("[Processo %d] Iniciado na porta %d | Relogio Logico: %d", 
                                         processId, port, logicalClock));
    }
    
    // Para o processo e fecha o socket
    public void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
    
    // Retorna o valor atual do relógio lógico L(p)
    public long getLogicalClock() {
        return logicalClock;
    }
    
    // Incrementa o relógio lógico (evento interno)
    // Chamado antes de qualquer evento interno do processo
    public void tick() {
        logicalClock++;
    }
    
    // Envia uma mensagem para outro processo
    // Regra de Lamport: envia o valor atual de L(p) junto com a mensagem
    public void sendMessage(int targetIndex, String message) throws IOException {
        if (targetIndex >= otherPorts.length) {
            System.err.println(String.format("[Processo %d] Erro: índice de destino inválido", processId));
            return;
        }
        
        int targetPort = otherPorts[targetIndex];
        int targetProcessId = targetPort - 5000; // Assume portas 5001, 5002, 5003
        
        // Obter timestamp físico para comparação
        long physicalTime = System.currentTimeMillis();
        
        // Criar mensagem com formato: "P{id}:{L(p)}:{mensagem}"
        // Envia o valor atual do relógio lógico L(p)
        String fullMessage = String.format("P%d:%d:%s", processId, logicalClock, message);
        byte[] buffer = fullMessage.getBytes();
        
        // Criar e enviar pacote UDP
        InetAddress address = InetAddress.getByName("localhost");
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, address, targetPort);
        socket.send(packet);
        
        // Log do evento de ENVIO com relógio lógico e físico
        System.out.println(String.format(
            "[Processo %d] ENVIO -> Processo %d | L(p)=%d | Timestamp Fisico: %d | Mensagem: %s",
            processId, targetProcessId, logicalClock, physicalTime, message
        ));
    }
    
    // Inicia thread de recebimento de mensagens
    public void startReceiving() {
        Thread receiverThread = new Thread(() -> {
            byte[] buffer = new byte[1024];
            
            while (running) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    
                    long physicalTime = System.currentTimeMillis();
                    
                    String received = new String(packet.getData(), 0, packet.getLength());
                    
                    String[] parts = received.split(":", 3);
                    if (parts.length == 3) {
                        int senderId = Integer.parseInt(parts[0].substring(1)); // Remove "P"
                        long receivedClock = Long.parseLong(parts[1]); // L(p) do processo remetente
                        String message = parts[2];
                        
                        // Regra de Lamport ao receber:
                        // L(p) = max(L(recebido), L(p)) + 1
                        long oldClock = logicalClock;
                        logicalClock = Math.max(receivedClock, logicalClock) + 1;
                        
                        // Log do evento de RECEBIMENTO
                        System.out.println(String.format(
                            "[Processo %d] RECEBIMENTO <- Processo %d | L(recebido)=%d | L(p): %d -> %d | Timestamp Fisico: %d | Mensagem: %s",
                            processId, senderId, receivedClock, oldClock, logicalClock, physicalTime, message
                        ));
                    }
                } catch (IOException e) {
                    if (running) {
                        System.err.println(String.format("[Processo %d] Erro ao receber: %s", processId, e.getMessage()));
                    }
                }
            }
        });
        
        receiverThread.setDaemon(true);
        receiverThread.start();
    }
    
    // Executa um evento interno (incrementa relógio lógico)
    public void internalEvent(String eventDescription) {
        tick(); // Incrementa L(p) antes do evento interno
        long physicalTime = System.currentTimeMillis();
        System.out.println(String.format(
            "[Processo %d] EVENTO INTERNO | L(p)=%d | Timestamp Fisico: %d | Descricao: %s",
            processId, logicalClock, physicalTime, eventDescription
        ));
    }
    
    public int getProcessId() {
        return processId;
    }
}
