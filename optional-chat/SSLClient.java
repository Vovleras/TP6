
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
import javax.net.ssl.*;
import java.security.GeneralSecurityException;

public class SSLClient {

    private String host;
    private int port;
    private boolean trustAll;

    public SSLClient(String host, int port, boolean trustAll) {
        this.host = host;
        this.port = port;
        this.trustAll = trustAll;
    }

    public SSLClient() {
        this("localhost", 8443, false);
    }

    private SSLSocketFactory createSocketFactory()
            throws GeneralSecurityException {

        if (!trustAll) {
            return (SSLSocketFactory) SSLSocketFactory.getDefault();
        }

        throw new GeneralSecurityException(
            "Use the Step 5 client for local testing mode.");
    }

    public void start() {

        try (SSLSocket socket = (SSLSocket)
                createSocketFactory().createSocket(host, port)) {

            if (!trustAll) {
                SSLParameters parameters = socket.getSSLParameters();
                parameters.setEndpointIdentificationAlgorithm("HTTPS");
                socket.setSSLParameters(parameters);
            }

            socket.startHandshake();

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

            // Optional chat: Receive incoming messages asynchronously
            Thread receiverThread = new Thread(() -> {

                try {
                    String message;

                    while ((message = fromServer.readLine()) != null) {
                        System.out.println("\n" + message);
                    }

                } catch (IOException e) {
                    if (!socket.isClosed()) {
                        System.err.println("Receiver error: " +
                                           e.getMessage());
                    }
                }
            });

            // Optional chat: Allow the receiver thread to stop with the client
            receiverThread.setDaemon(true);
            receiverThread.start();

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

                // Optional chat: Notify the server before disconnecting
                if (line == null || line.equals("/quit")) {
                    toServer.println("quit");
                    break;
                }

                // Optional chat: Send without waiting for an echo
                toServer.println(line);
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

        } catch (GeneralSecurityException e) {
            System.err.println("TLS error: " + e.getMessage());
        }
    }

    public static void main(String[] args) {

        SSLClient client;

        if (args.length >= 2) {
            try {
                client = new SSLClient(
                    args[0],
                    Integer.parseInt(args[1]),
                    false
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
