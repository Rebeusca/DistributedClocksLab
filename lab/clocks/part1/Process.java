import java.io.IOException;
import java.net.*;

// Representa um processo distribuído.
// Cada processo mantém seu próprio relógio físico usando System.currentTimeMillis()
public class Process {
    private final int processId;        // ID do processo (1, 2 ou 3)
    private final int port;             // Porta UDP deste processo
    private final int[] otherPorts;     // Portas dos outros processos
    private DatagramSocket socket;      // Socket UDP
    private boolean running;            // Flag para controlar o loop de recebimento
    
    public Process(int processId, int port, int[] otherPorts) {
        this.processId = processId;
        this.port = port;
        this.otherPorts = otherPorts;
        this.running = false;
    }
    
    // Inicializa o socket UDP
    public void start() throws SocketException {
        socket = new DatagramSocket(port);
        running = true;
        System.out.println(String.format("[Processo %d] Iniciado na porta %d", processId, port));
    }
    
    // Para o processo e fecha o socket
    public void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
    
    public long getPhysicalTime() {
        return System.currentTimeMillis();
    }
    
    // Envia uma mensagem para outro processo
    // @param targetIndex indice do array otherPorts (0 = primeiro processo, 1 = segundo)
    // @param message mensagem a ser enviada
    public void sendMessage(int targetIndex, String message) throws IOException {
        if (targetIndex >= otherPorts.length) {
            System.err.println(String.format("[Processo %d] Erro: índice de destino inválido", processId));
            return;
        }
        
        int targetPort = otherPorts[targetIndex];
        int targetProcessId = targetPort - 5000; // Assume portas 5001, 5002, 5003
        
        long timestamp = getPhysicalTime();
        
        String fullMessage = String.format("P%d:%s", processId, message);
        byte[] buffer = fullMessage.getBytes();
        
        InetAddress address = InetAddress.getByName("localhost");
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, address, targetPort);
        socket.send(packet);
        
        System.out.println(String.format(
            "[Processo %d] ENVIO -> Processo %d | Timestamp Físico: %d | Mensagem: %s",
            processId, targetProcessId, timestamp, message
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
                    
                    long timestamp = getPhysicalTime();
                    
                    String received = new String(packet.getData(), 0, packet.getLength());
                    
                    String[] parts = received.split(":", 2);
                    if (parts.length == 2) {
                        int senderId = Integer.parseInt(parts[0].substring(1)); // Remove "P" e converte
                        String message = parts[1];
                        
                        System.out.println(String.format(
                            "[Processo %d] RECEBIMENTO <- Processo %d | Timestamp Físico: %d | Mensagem: %s",
                            processId, senderId, timestamp, message
                        ));
                    }
                } catch (IOException e) {
                    if (running) {
                        System.err.println(String.format("[Processo %d] Erro ao receber: %s", processId, e.getMessage()));
                    }
                }
            }
        });
        
        receiverThread.setDaemon(true); // Thread termina quando programa principal termina
        receiverThread.start();
    }
    
    public int getProcessId() {
        return processId;
    }
}
