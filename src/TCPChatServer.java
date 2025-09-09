import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;

public class TCPChatServer {
    private static final int PORT = 12345;
    private static Set<ClientHandler> clients = ConcurrentHashMap.newKeySet();
    private static ExecutorService executor = Executors.newCachedThreadPool();

    public static void main(String[] args) {
        System.out.println("=== SERVIDOR TCP CHAT INICIADO ===");
        System.out.println("Aguardando conexões na porta " + PORT + "...");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket clientSocket = serverSocket.accept();
                ClientHandler clientHandler = new ClientHandler(clientSocket);
                clients.add(clientHandler);
                executor.submit(clientHandler);

                System.out.println("Nova conexão estabelecida: " +
                        clientSocket.getRemoteSocketAddress());
                System.out.println("Clientes conectados: " + clients.size());
            }
        } catch (IOException e) {
            System.err.println("Erro no servidor: " + e.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    public static void broadcastMessage(String message, ClientHandler sender) {
        System.out.println("Transmitindo mensagem: " + message);
        for (ClientHandler client : clients) {
            if (client != sender && client.isConnected()) {
                client.sendMessage(message);
            }
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        System.out.println("Cliente desconectado. Clientes ativos: " +
                clients.size());
    }
}

class ClientHandler implements Runnable {
    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String clientName;
    private boolean connected = true;

    public ClientHandler(Socket socket) {
        this.socket = socket;
        try {
            reader = new BufferedReader(new InputStreamReader(
                    socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            System.err.println("Erro ao configurar manipulador de cliente: " + e.getMessage());
        }
    }

    @Override
    public void run() {
        try {
            writer.println("Digite seu nome:");
            clientName = reader.readLine();

            if (clientName == null || clientName.trim().isEmpty()) {
                clientName = "Cliente_" + socket.getPort();
            }

            writer.println("Bem-vindo ao chat, " + clientName + "!");
            writer.println("Digite 'sair' para encerrar a conexão.");

            TCPChatServer.broadcastMessage(
                    "[SISTEMA] " + clientName + " entrou no chat", this);

            String message;
            while ((message = reader.readLine()) != null && connected) {
                if ("sair".equalsIgnoreCase(message.trim())) {
                    break;
                }

                String formattedMessage = "[" + clientName + "] " + message;
                TCPChatServer.broadcastMessage(formattedMessage, this);
            }
        } catch (IOException e) {
            System.err.println("Erro na comunicação com cliente " +
                    clientName + ": " + e.getMessage());
        } finally {
            disconnect();
        }
    }

    public void sendMessage(String message) {
        if (connected && writer != null) {
            writer.println(message);
        }
    }

    public boolean isConnected() {
        return connected && !socket.isClosed();
    }

    private void disconnect() {
        connected = false;
        try {
            if (clientName != null) {
                TCPChatServer.broadcastMessage(
                        "[SISTEMA] " + clientName + " saiu do chat", this);
            }

            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null) socket.close();
        } catch (IOException e) {
            System.err.println("Erro ao desconectar cliente: " + e.getMessage());
        }

        TCPChatServer.removeClient(this);
    }
}