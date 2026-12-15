
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

// NEW: TLS imports
import javax.net.ssl.*;
import java.security.cert.X509Certificate;
import java.security.GeneralSecurityException;

public class SSLClient { // MODIFIED

    private String host;
    private int port;
    private boolean trustAll; // NEW

    // MODIFIED: Constructor
    public SSLClient(String host, int port, boolean trustAll) {
        this.host = host;
        this.port = port;
        this.trustAll = trustAll;
    }

    // MODIFIED: Default constructor
    public SSLClient() {
        this("localhost", 8443, true);
    }

    // NEW: Create the SSL socket factory
    private SSLSocketFactory createSocketFactory()
            throws GeneralSecurityException {

        if (!trustAll || !"localhost".equalsIgnoreCase(host)) {
            throw new GeneralSecurityException(
                "This test is restricted to local testing mode.");
        }

        TrustManager[] trustManagers = { new X509TrustManager() {
        public void checkClientTrusted(X509Certificate[] c, String t) { }
        public void checkServerTrusted(X509Certificate[] c, String t) { } // accepts everything
        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        } };
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, trustManagers, null);

        return context.getSocketFactory();
    }

    public void start() {

        // MODIFIED: Create an SSL socket
        try (SSLSocket socket = (SSLSocket)
                createSocketFactory().createSocket(host, port)) {

            // NEW: TLS handshake
            socket.startHandshake();

            // NEW: Display TLS information
            System.out.println("Protocol: " +
                socket.getSession().getProtocol());

            System.out.println("Cipher suite: " +
                socket.getSession().getCipherSuite());

            System.out.println("Connected to " + host + ":" + port +
                               " (type /quit to stop)");

            BufferedReader fromServer = new BufferedReader(
                new InputStreamReader(socket.getInputStream(),
                                      StandardCharsets.UTF_8));

            PrintWriter toServer = new PrintWriter(
                new OutputStreamWriter(socket.getOutputStream(),
                                       StandardCharsets.UTF_8),
                true);

            System.out.println(fromServer.readLine());

            BufferedReader keyboard = null;

            if (System.console() == null) {
                keyboard = new BufferedReader(
                    new InputStreamReader(System.in,
                                          StandardCharsets.UTF_8));
            }

            while (true) {

                System.out.print("> ");
                System.out.flush();

                String line = (keyboard != null)
                    ? keyboard.readLine()
                    : System.console().readLine();

                if (line == null || line.equals("/quit")) {
                    System.out.println();
                    break;
                }

                toServer.println(line);

                String answer = fromServer.readLine();

                if (answer == null) {
                    System.err.println("The server closed the connection.");
                    break;
                }

                System.out.println(answer);
            }

            System.out.println("Disconnected from " + host + ":" + port);

        } catch (UnknownHostException e) {
            System.err.println("Unknown host: " + host);

        } catch (ConnectException e) {
            System.err.println("Cannot connect to " + host + ":" + port +
                ": no server is listening there (is it started?).");

        } catch (NoRouteToHostException e) {
            System.err.println("No route to host " + host + ".");

        } catch (SocketException e) {
            System.err.println("Connection lost: " + e.getMessage());

        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());

        } catch (GeneralSecurityException e) { // NEW
            System.err.println("TLS error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {

        SSLClient client; // MODIFIED

        if (args.length >= 2) {
            try {
                client = new SSLClient(
                    args[0],
                    Integer.parseInt(args[1]),
                    true
                );
            } catch (NumberFormatException e) {
                System.err.println("Invalid port: " + args[1]);
                return;
            }
        } else {
            client = new SSLClient();
        }

        client.start();
    }
}
