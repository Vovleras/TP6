
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import javax.net.ssl.SSLSocket; 
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class ConnectionThread extends Thread {

    private static final DateTimeFormatter TIME_FORMAT =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

        log("Client #" + clientId + " connected: " + clientIp + ":" + clientSocket.getPort());

        try {

            clientSocket.startHandshake();
            log("TLS handshake completed for client #" + clientId);
            log("Protocol: " + clientSocket.getSession().getProtocol());
            log("Cipher suite: " + clientSocket.getSession().getCipherSuite());

            reader = new BufferedReader(
                new InputStreamReader(clientSocket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(
                new OutputStreamWriter(clientSocket.getOutputStream(), StandardCharsets.UTF_8),
                true);

            writer.println("Welcome! You are client #" + clientId);

            String line;
            while ((line = reader.readLine()) != null) {

                if (line.equals("quit")) {
                    writer.println("Goodbye, client #" + clientId);
                    break;
                }

                System.out.println("#" + clientId + " [" + clientIp + "] " + line);
                writer.println("[" + clientIp + "] " + line);
            }

        } catch (IOException e) {
            System.err.println("Client " + clientId + " error: " + e.getMessage());

        } finally {
            cleanup();
        }
    }

    private void cleanup() {
        try {
            if (reader != null)
                reader.close();
        } catch (IOException e) {
        }

        if (writer != null) writer.close();

        try {
            if (clientSocket != null && !clientSocket.isClosed()) clientSocket.close();
        } catch (IOException e) {
            System.err.println("Client " + clientId + " close error: " + e.getMessage());
        }

        log("Client #" + clientId + " disconnected: " + clientIp);
    }

    private void log(String message) {
        System.out.println(LocalDateTime.now().format(TIME_FORMAT) + " " + message);
    }
}
