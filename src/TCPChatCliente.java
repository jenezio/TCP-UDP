import java.io.*;
import java.net.*;
import java.util.Scanner;

public class TCPChatCliente {
    private static final String SERVER_HOST = "localhost";
    private static final int SERVER_PORT = 12345;

    public static void main(String[] args) {
        System.out.println("=== CLIENTE TCP CHAT ===");
        System.out.println("Conectando ao servidor " + SERVER_HOST +
                ":" + SERVER_PORT + "...");

        try (Socket socket = new Socket(SERVER_HOST, SERVER_PORT);
             BufferedReader reader = new BufferedReader(new InputStreamReader(
                     socket.getInputStream()));
             PrintWriter writer = new PrintWriter(socket.getOutputStream(),
                     true);
             Scanner scanner = new Scanner(System.in)) {

            System.out.println("Conectado com sucesso!");

            Thread messageReceiver = new Thread(() -> {
                try {
                    String serverMessage;
                    while ((serverMessage = reader.readLine()) != null) {
                        System.out.println(serverMessage);
                    }
                } catch (IOException e) {
                    System.err.println("Conexão com servidor perdida: " +
                            e.getMessage());
                }
            });

            messageReceiver.setDaemon(true);
            messageReceiver.start();

            String userInput;
            while (!(userInput = scanner.nextLine()).equalsIgnoreCase("sair")) {
                writer.println(userInput);
            }

            writer.println("sair");
            System.out.println("Desconectando...");

        } catch (IOException e) {
            System.err.println("Erro de conexão: " + e.getMessage());
            System.err.println("Verifique se o servidor está executando.");
        }
    }
}