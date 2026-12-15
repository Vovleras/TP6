
import java.io.IOException;
import java.io.FileInputStream;
import java.security.KeyStore;
import javax.net.ssl.*;

public class SSLTCPServer {

    private int port;
    private boolean running;
    private int nextClientId = 0;

    private String keystorePath;
    private String password;

    public SSLTCPServer(int port, String keystorePath, String password) {
        this.port = port;
        this.running = false;
        this.keystorePath = keystorePath;
        this.password = password;
    }

    public SSLTCPServer() {
        // Optional chat: Access the keystore in the parent directory
        this(8443, "../server.p12", "password123");
    }

    private SSLContext createSSLContext(String keystorePath, String password)
            throws Exception {

        KeyStore ks = KeyStore.getInstance("PKCS12");

        try (FileInputStream fis = new FileInputStream(keystorePath)) {
            ks.load(fis, password.toCharArray());
        }

        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(ks, password.toCharArray());

        SSLContext context = SSLContext.getInstance("TLS");
        context.init(kmf.getKeyManagers(), null, null);

        return context;
    }

    public void launch() {

        try {
            SSLServerSocketFactory f =
                createSSLContext(keystorePath, password)
                .getServerSocketFactory();

            try (SSLServerSocket serverSocket =
                    (SSLServerSocket) f.createServerSocket(port)) {

                running = true;
                System.out.println("SSL multithreaded server started on port " + port);

                while (true) {
                    SSLSocket clientSocket =
                        (SSLSocket) serverSocket.accept();

                    int clientId = ++nextClientId;
                    new ConnectionThread(clientSocket, clientId).start();
                    System.out.println("Active threads: " + Thread.activeCount());
                }
            }

        } catch (Exception e) {
            System.err.println("Server error: " + e.getMessage());

        } finally {
            running = false;
        }
    }

    @Override
    public String toString() {
        return "SSLTCPServer [port=" + port +
               ", running=" + running + "]";
    }

    public static void main(String[] args) {

        SSLTCPServer server;

        if (args.length > 0) {
            server = new SSLTCPServer(
                Integer.parseInt(args[0]),
                "../server.p12", // Optional chat: Updated keystore path
                "password123"
            );
        } else {
            server = new SSLTCPServer();
        }

        System.out.println(server);
        server.launch();
    }
}
