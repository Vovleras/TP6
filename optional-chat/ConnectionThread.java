
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import javax.net.ssl.SSLSocket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Optional chat: Imports for the shared thread-safe list
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ConnectionThread extends Thread {

    private static final DateTimeFormatter TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Optional chat: Shared thread-safe list of connected clients
    private static final List<PrintWriter> clients =
        new CopyOnWriteArrayList<>();

    private SSLSocket clientSocket;
    private int clientId;
    private String clientIp;
    private BufferedReader reader;
    private PrintWriter writer;

    public ConnectionThread(SSLSocket clientSocket, int clientId) {
        this.clientSocket = clientSocket;
        this.clientId = clientId;
        this.clientIp = clientSocket.getInetAddress().getHostAddress();
        setName("ClientHandler-" + clientId);
    }

    @Override
    public void run() {

        log("Client #" + clientId + " connected: " +
            clientIp + ":" + clientSocket.getPort());

        try {

            clientSocket.startHandshake();

            log("TLS handshake completed for client #" + clientId);
            log("Protocol: " + clientSocket.getSession().getProtocol());
            log("Cipher suite: " + clientSocket.getSession().getCipherSuite());

            reader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream(),
                                       StandardCharsets.UTF_8));

            writer = new PrintWriter(
                new OutputStreamWriter(clientSocket.getOutputStream(),
                                       StandardCharsets.UTF_8),
                true);

            // Optional chat: Updated welcome message
            writer.println("Welcome to the secure chat! You are client #"
                           + clientId);

            // Optional chat: Register the connected client
            clients.add(writer);

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.equals("quit")) {
                    writer.println("Goodbye, client #" + clientId);
                    break;
                }

                System.out.println("#" + clientId +
                                   " [" + clientIp + "] " + line);

                // Optional chat: Broadcast messages instead of echoing them
                broadcast("Client #" + clientId + ": " + line);
            }
        } catch (IOException e) {
            System.err.println("Client " + clientId +
                               " error: " + e.getMessage());

        } finally {
            cleanup();
        }
    }
    // Optional chat: Send the message to all other connected clients
    private void broadcast(String message) {

        for (PrintWriter client : clients) {
            if (client != writer) {
                client.println(message);
            }
        }
    }

    private void cleanup() {

        // Optional chat: Remove the disconnected client from the shared list
        if (writer != null) {
            clients.remove(writer);
        }

        try {
            if (reader != null)
                reader.close();
        } catch (IOException e) {
        }

        if (writer != null)
            writer.close();

        try {
            if (clientSocket != null && !clientSocket.isClosed())
                clientSocket.close();

        } catch (IOException e) {
            System.err.println("Client " + clientId +
                               " close error: " + e.getMessage());
        }

        log("Client #" + clientId + " disconnected: " + clientIp);
    }

    private void log(String message) {
        System.out.println(LocalDateTime.now().format(TIME_FORMAT)
                           + " " + message);
    }
}
