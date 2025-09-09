import java.io.*;
import java.net.*;
import java.util.Scanner;

public class ClienteUDP {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 54321;
    private static final int BUFFER_SIZE = 1024;
    private static DatagramSocket socket;
    private static InetAddress serverAddress;
    private static Scanner scanner;
    private static String clientName;

    public static void main(String[] args) {
        System.out.println("=== CLIENTE UDP TRANSMISSÃO ===");
        scanner = new Scanner(System.in);

        try {
            socket = new DatagramSocket();
            serverAddress = InetAddress.getByName(SERVER_HOST);

            System.out.println("Conectado ao servidor " + SERVER_HOST +
                    ":" + SERVER_PORT);

            registerClient();
            showMenu();

            String choice;
            while (!(choice = scanner.nextLine()).equals("6")) {
                processChoice(choice);
                if (!choice.equals("6")) {
                    System.out.println("\nPressione Enter para continuar...");
                    scanner.nextLine();
                    showMenu();
                }
            }

            if (clientName != null) {
                sendMessage("DISCONNECT:" + clientName);
                receiveResponse();
            }

        } catch (IOException e) {
            System.err.println("Erro de conexão: " + e.getMessage());
        } finally {
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
            scanner.close();
        }
    }

    private static void registerClient() throws IOException {
        System.out.print("Digite seu nome para registro: ");
        clientName = scanner.nextLine().trim();

        if (clientName.isEmpty()) {
            clientName = "Cliente_" + System.currentTimeMillis();
        }

        sendMessage("REGISTER:" + clientName);
        String response = receiveResponse();
        System.out.println("Resposta do servidor: " + response);
    }

    private static void showMenu() {
        System.out.println("\n" + "=".repeat(50));
        System.out.println("           MENU CLIENTE UDP");
        System.out.println("=".repeat(50));
        System.out.println("1. Enviar mensagem broadcast");
        System.out.println("2. Solicitar informações do servidor");
        System.out.println("3. Listar clientes conectados");
        System.out.println("4. Ping no servidor");
        System.out.println("5. Enviar mensagem personalizada");
        System.out.println("6. Sair");
        System.out.println("=".repeat(50));
        System.out.print("Escolha uma opção (1-6): \n");
    }

    private static void processChoice(String choice) throws IOException {
        switch (choice) {
            case "1":
                sendBroadcastMessage();
                break;
            case "2":
                requestServerInfo();
                break;
            case "3":
                requestClientList();
                break;
            case "4":
                pingServer();
                break;
            case "5":
                sendCustomMessage();
                break;
            default:
                System.out.println("Opção inválida! Tente novamente.");
                return;
        }
    }

    private static void sendBroadcastMessage() throws IOException {
        System.out.print("Digite a mensagem para broadcast: ");
        String message = scanner.nextLine();

        sendMessage("BROADCAST:" + message);
        String response = receiveResponse();
        System.out.println("Resposta: " + response);

        System.out.println("Aguardando possíveis mensagens de outros clientes (timeout: 3 segundos)...");
        socket.setSoTimeout(3000);

        try {
            while (true) {
                String additionalResponse = receiveResponse();
                if (additionalResponse.startsWith("BROADCAST de")) {
                    System.out.println("Recebido: " + additionalResponse);
                }
            }
        } catch (SocketTimeoutException e) {
            System.out.println("Timeout - não há mais mensagens.");
        } finally {
            socket.setSoTimeout(0);
        }
    }

    private static void requestServerInfo() throws IOException {
        sendMessage("INFO:");
        String response = receiveResponse();
        System.out.println("Informações do servidor:\n" + response.replace("INFO_SERVER: ", ""));
    }

    private static void requestClientList() throws IOException {
        sendMessage("LIST:");
        String response = receiveResponse();
        System.out.println("Lista de clientes:\n" + response.replace("CLIENT_LIST: ", ""));
    }

    private static void pingServer() throws IOException {
        long startTime = System.currentTimeMillis();
        sendMessage("PING:teste");
        String response = receiveResponse();
        long endTime = System.currentTimeMillis();

        System.out.println("Resposta do ping: " + response);
        System.out.println("Tempo de resposta: " + (endTime - startTime) + " ms");
    }

    private static void sendCustomMessage() throws IOException {
        System.out.println("Formato: COMANDO:dados");
        System.out.println("Comandos disponíveis: REGISTER, BROADCAST, INFO, LIST, PING, DISCONNECT");
        System.out.print("Digite sua mensagem personalizada: ");

        String customMessage = scanner.nextLine();
        sendMessage(customMessage);
        String response = receiveResponse();
        System.out.println("Resposta: " + response);
    }

    private static void sendMessage(String message) throws IOException {
        byte[] messageBytes = message.getBytes();
        DatagramPacket packet = new DatagramPacket(
                messageBytes, messageBytes.length, serverAddress, SERVER_PORT);
        socket.send(packet);
        System.out.println("Mensagem enviada: " + message);
    }

    private static String receiveResponse() throws IOException {
        byte[] buffer = new byte[BUFFER_SIZE];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);

        return new String(packet.getData(), 0, packet.getLength()).trim();
    }
}