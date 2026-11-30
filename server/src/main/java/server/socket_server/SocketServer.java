package server.socket_server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SocketServer {
    private final int port;
    private final ExecutorService executor;
    private static final Logger LOGGER = System.getLogger("HttpServer");

    public SocketServer(int port) {
        this.port = port;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            ExecutorService clientExecutor = Executors.newVirtualThreadPerTaskExecutor();
            while (true) {
                Socket client = serverSocket.accept();
                clientExecutor.submit(() -> handleClient(client));
            }
        } catch (IOException e) {
            LOGGER.log(Level.ERROR, () -> "Failed to start server: " + e.getMessage());
        }
    }

    private static void handleClient(Socket client) {
        try (client;
             var in  = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             var out = new PrintWriter(new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)) {
            client.setSoTimeout(60_000);                  // déconnecte un client muet après 60 s
            String line;
            while ((line = in.readLine()) != null) {
                out.println("echo: " + line);
            }
        } catch (SocketTimeoutException e) {
            System.err.println("Client inactif : " + client.getRemoteSocketAddress());
        } catch (IOException e) {
            System.err.println("Erreur client : " + e.getMessage());
        } catch (Exception e) {
            System.err.println("Bug inattendu : " + e);
        }
    }
}
