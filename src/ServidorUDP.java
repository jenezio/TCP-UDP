import java.io.*;
import java.net.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ServidorUDP {
    private static final int PORT = 54321;
    private static final int BUFFER_SIZE = 1024;
    private static Map<String, InetSocketAddress> connectedClients =
            new ConcurrentHashMap<>();
    private static DatagramSocket socket;

    public static void main(String[] args) {
        System.out.println("=== SERVIDOR UDP TRANSMISSÃO INICIADO ===");
        System.out.println("Escutando na porta " + PORT + "...");

        try {
            socket = new DatagramSocket(PORT);
            byte[] buffer = new byte[BUFFER_SIZE];

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer,
                        buffer.length);
                socket.receive(packet);

                String receivedMessage = new String(packet.getData(), 0,
                        packet.getLength()).trim();
                InetSocketAddress clientAddress = new InetSocketAddress(
                        packet.getAddress(), packet.getPort());

                System.out.println("Mensagem recebida de " + clientAddress +
                        ": " + receivedMessage);

                processMessage(receivedMessage, clientAddress);
            }
        } catch (IOException e) {
            System.err.println("Erro no servidor UDP: " + e.getMessage());
        } finally {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        }
    }

    private static void processMessage(String message,
                                       InetSocketAddress clientAddress) {
        String[] parts = message.split(":", 2);

        if (parts.length < 2) {
            sendResponse("ERRO: Formato inválido. Use COMANDO:dados",
                    clientAddress);
            return;
        }

        String command = parts[0].toUpperCase().trim();
        String data = parts[1].trim();

        switch (command) {
            case "REGISTER":
                registerClient(data, clientAddress);
                break;
            case "BROADCAST":
                broadcastMessage(data, clientAddress);
                break;
            case "INFO":
                sendServerInfo(clientAddress);
                break;
            case "LIST":
                sendClientList(clientAddress);
                break;
            case "PING":
                sendResponse("PONG: " + getCurrentTimestamp(), clientAddress);
                break;
            case "DISCONNECT":
                disconnectClient(data, clientAddress);
                break;
            default:
                sendResponse("ERRO: Comando desconhecido. Comandos " +
                        "disponíveis: REGISTER, BROADCAST, INFO, LIST, PING, " +
                        "DISCONNECT", clientAddress);
        }
    }

    private static void registerClient(String clientName,
                                       InetSocketAddress clientAddress) {
        connectedClients.put(clientName, clientAddress);
        String response = "REGISTRADO: Bem-vindo, " + clientName +
                "! Você foi registrado com sucesso.";
        sendResponse(response, clientAddress);

        System.out.println("Cliente registrado: " + clientName +
                " (" + clientAddress + ")");
        System.out.println("Total de clientes: " + connectedClients.size());
    }

    private static void broadcastMessage(String message,
                                         InetSocketAddress senderAddress) {
        String senderName = findClientName(senderAddress);
        String broadcastMsg = "BROADCAST de " +
                (senderName != null ? senderName : senderAddress) +
                ": " + message;

        int sentCount = 0;
        for (Map.Entry<String, InetSocketAddress> entry :
                connectedClients.entrySet()) {
            if (!entry.getValue().equals(senderAddress)) {
                sendResponse(broadcastMsg, entry.getValue());
                sentCount++;
            }
        }

        sendResponse("BROADCAST_SENT: Mensagem enviada para " + sentCount +
                " cliente(s)", senderAddress);
        System.out.println("Broadcast enviado para " + sentCount +
                " clientes: " + message);
    }

    private static void sendServerInfo(InetSocketAddress clientAddress) {
        String info = String.format(
                "INFO_SERVER: Servidor UDP ativo | Porta: %d | " +
                        "Clientes conectados: %d | Timestamp: %s",
                PORT, connectedClients.size(), getCurrentTimestamp()
        );
        sendResponse(info, clientAddress);
    }

    private static void sendClientList(InetSocketAddress clientAddress) {
        StringBuilder clientList = new StringBuilder("CLIENT_LIST: ");
        if (connectedClients.isEmpty()) {
            clientList.append("Nenhum cliente conectado");
        } else {
            clientList.append("Clientes conectados: ");
            connectedClients.keySet().forEach(name ->
                    clientList.append(name).append(", "));
            clientList.setLength(clientList.length() - 2);
        }
        sendResponse(clientList.toString(), clientAddress);
    }

    private static void disconnectClient(String clientName,
                                         InetSocketAddress clientAddress) {
        if (connectedClients.remove(clientName) != null) {
            sendResponse("DISCONNECTED: Até logo, " + clientName + "!",
                    clientAddress);
            System.out.println("Cliente desconectado: " + clientName);
        } else {
            sendResponse("ERRO: Cliente não encontrado para desconexão",
                    clientAddress);
        }
    }

    private static String findClientName(InetSocketAddress address) {
        for (Map.Entry<String, InetSocketAddress> entry :
                connectedClients.entrySet()) {
            if (entry.getValue().equals(address)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static void sendResponse(String response,
                                     InetSocketAddress clientAddress) {
        try {
            byte[] responseBytes = response.getBytes();
            DatagramPacket responsePacket = new DatagramPacket(
                    responseBytes, responseBytes.length,
                    clientAddress.getAddress(), clientAddress.getPort());
            socket.send(responsePacket);
        } catch (IOException e) {
            System.err.println("Erro ao enviar resposta para " +
                    clientAddress + ": " + e.getMessage());
        }
    }

    private static String getCurrentTimestamp() {
        return LocalDateTime.now().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
    }
}