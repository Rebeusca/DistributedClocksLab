import java.io.IOException;
import java.net.*;
import java.util.Arrays;

// Representa um processo distribuído usando Relógios Vetoriais.
// Cada processo tem um vetor V[i] de tamanho N (número de processos).
// Regras dos relógios vetoriais:
// - Evento local: V[i][i]++
// - Envio de mensagem: envia cópia de V[i]
// - Recepção: V[i][j] = max(V[i][j], Vmsg[j]) para todo j, depois V[i][i]++
// Objetivo: Determinar a concorrência entre eventos usando vetores.
public class ProcessVectorClock {
    private final int processId;        // ID do processo (0, 1 ou 2)
    private final int port;             // Porta UDP deste processo
    private final int[] otherPorts;     // Portas dos outros processos
    private final int numProcesses;     // Número total de processos (N)
    private DatagramSocket socket;      // Socket UDP
    private boolean running;            // Flag para controlar o loop de recebimento
    private long[] vectorClock;         // Vetor V[i] do relógio vetorial
    
    public ProcessVectorClock(int processId, int port, int[] otherPorts, int numProcesses) {
        this.processId = processId;
        this.port = port;
        this.otherPorts = otherPorts;
        this.numProcesses = numProcesses;
        this.running = false;
        // Inicializa vetor com zeros: V[i] = [0, 0, 0, ...]
        this.vectorClock = new long[numProcesses];
        Arrays.fill(vectorClock, 0);
    }
    
    // Inicializa o socket UDP
    public void start() throws SocketException {
        socket = new DatagramSocket(port);
        running = true;
        System.out.println(String.format("[Processo %d] Iniciado na porta %d | Vetor: %s", 
                                         processId, port, vectorToString()));
    }
    
    // Para o processo e fecha o socket
    public void stop() {
        running = false;
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
    }
    
    // Retorna uma cópia do vetor do relógio vetorial
    public long[] getVectorClock() {
        return vectorClock.clone();
    }
    
    // Converte o vetor em string para exibição
    private String vectorToString() {
        return Arrays.toString(vectorClock);
    }
    
    // Evento local: V[i][i]++
    // Incrementa o valor no índice correspondente ao próprio processo
    public void localEvent(String eventDescription) {
        vectorClock[processId]++; // V[i][i]++
        
        long physicalTime = System.currentTimeMillis();
        System.out.println(String.format(
            "[Processo %d] EVENTO LOCAL | Vetor: %s | Timestamp Fisico: %d | Descricao: %s",
            processId, vectorToString(), physicalTime, eventDescription
        ));
    }
    
    // Envia uma mensagem para outro processo
    // Regra: envia cópia de V[i] junto com a mensagem
    public void sendMessage(int targetIndex, String message) throws IOException {
        if (targetIndex >= otherPorts.length) {
            System.err.println(String.format("[Processo %d] Erro: índice de destino inválido", processId));
            return;
        }
        
        int targetPort = otherPorts[targetIndex];
        int targetProcessId = getProcessIdFromPort(targetPort);
        
        // Obter timestamp físico para comparação
        long physicalTime = System.currentTimeMillis();
        
        // Criar string do vetor para envio: "V0,V1,V2,..."
        String vectorString = vectorToString().replaceAll("[\\[\\] ]", ""); // Remove [ ] e espaços
        
        // Criar mensagem com formato: "P{id}:{V[0]},{V[1]},{V[2]},...:{mensagem}"
        // Envia cópia do vetor V[i]
        String fullMessage = String.format("P%d:%s:%s", processId, vectorString, message);
        byte[] buffer = fullMessage.getBytes();
        
        // Criar e enviar pacote UDP
        InetAddress address = InetAddress.getByName("localhost");
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length, address, targetPort);
        socket.send(packet);
        
        // Log do evento de ENVIO com vetor e timestamp físico
        System.out.println(String.format(
            "[Processo %d] ENVIO -> Processo %d | Vetor: %s | Timestamp Fisico: %d | Mensagem: %s",
            processId, targetProcessId, vectorToString(), physicalTime, message
        ));
    }
    
    // Inicia thread de recebimento de mensagens
    public void startReceiving() {
        Thread receiverThread = new Thread(() -> {
            byte[] buffer = new byte[2048]; // Buffer maior para acomodar vetor
            
            while (running) {
                try {
                    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                    socket.receive(packet);
                    
                    long physicalTime = System.currentTimeMillis();
                    
                    String received = new String(packet.getData(), 0, packet.getLength());
                    
                    // Parse: formato "P{id}:{V[0]},{V[1]},{V[2]},...:{mensagem}"
                    String[] parts = received.split(":", 3);
                    if (parts.length == 3) {
                        int senderId = Integer.parseInt(parts[0].substring(1)); // Remove "P"
                        String vectorString = parts[1]; // Vetor do remetente
                        String message = parts[2];
                        
                        // Parse do vetor recebido: "V0,V1,V2,..."
                        String[] vectorValues = vectorString.split(",");
                        long[] receivedVector = new long[numProcesses];
                        for (int i = 0; i < numProcesses && i < vectorValues.length; i++) {
                            receivedVector[i] = Long.parseLong(vectorValues[i]);
                        }
                        
                        // Guardar vetor antigo para exibição
                        long[] oldVector = vectorClock.clone();
                        
                        // Regra de recepção:
                        // V[i][j] = max(V[i][j], Vmsg[j]) para todo j
                        for (int j = 0; j < numProcesses; j++) {
                            vectorClock[j] = Math.max(vectorClock[j], receivedVector[j]);
                        }
                        
                        // Depois V[i][i]++
                        vectorClock[processId]++;
                        
                        // Log do evento de RECEBIMENTO
                        System.out.println(String.format(
                            "[Processo %d] RECEBIMENTO <- Processo %d | Vetor recebido: %s | Vetor: %s -> %s | Timestamp Fisico: %d | Mensagem: %s",
                            processId, senderId, Arrays.toString(receivedVector), 
                            Arrays.toString(oldVector), vectorToString(), physicalTime, message
                        ));
                    }
                } catch (IOException e) {
                    if (running) {
                        System.err.println(String.format("[Processo %d] Erro ao receber: %s", processId, e.getMessage()));
                    }
                } catch (NumberFormatException e) {
                    System.err.println(String.format("[Processo %d] Erro ao parsear vetor: %s", processId, e.getMessage()));
                }
            }
        });
        
        receiverThread.setDaemon(true);
        receiverThread.start();
    }
    
    // Obtém o ID do processo a partir da porta
    private int getProcessIdFromPort(int port) {
        // Para portas 7001 (ID=0), 7002 (ID=1), 7003 (ID=2)
        return port - 7001;
    }
    
    public int getProcessId() {
        return processId;
    }
}
