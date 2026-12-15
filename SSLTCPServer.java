
import java.io.IOException;
import java.io.FileInputStream; // NEW
import java.security.KeyStore; // NEW
import javax.net.ssl.*; // NEW

public class SSLTCPServer { // MODIFIED

    private int port;
    private boolean running;
    private int nextClientId = 0;

    // NEW: Keystore information
    private String keystorePath;
    private String password;

    // MODIFIED: Constructor
    public SSLTCPServer(int port, String keystorePath, String password) {
        this.port = port;
        this.running = false;
        this.keystorePath = keystorePath;
        this.password = password;
    }

    // MODIFIED: Default constructor
    public SSLTCPServer() {
        this(8443, "server.p12", "password123");
    }

    // NEW: Create the SSLContext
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
            // NEW: Create the SSLServerSocketFactory
            SSLServerSocketFactory f =
                createSSLContext(keystorePath, password)
                .getServerSocketFactory();

            // MODIFIED: Create a secure server socket
            try (SSLServerSocket serverSocket =
                    (SSLServerSocket) f.createServerSocket(port)) {

                running = true;
                System.out.println("SSL multithreaded server started on port " + port);

                while (true) {
                    // MODIFIED: Accept a secure socket
                    SSLSocket clientSocket =
                        (SSLSocket) serverSocket.accept();

                    int clientId = ++nextClientId;
                    new ConnectionThread(clientSocket, clientId).start();
                    System.out.println("Active threads: " + Thread.activeCount());
                }
            }

        } catch (Exception e) { // MODIFIED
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

        SSLTCPServer server; // MODIFIED

        if (args.length > 0) {
            server = new SSLTCPServer(
                Integer.parseInt(args[0]),
                "server.p12",
                "password123"
            );
        } else {
            server = new SSLTCPServer();
        }

        System.out.println(server);
        server.launch();
    }
}
