package server.http_server;

import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class HttpServer {
    private final int port;
    private final ExecutorService executor;
    private static final Logger LOGGER = System.getLogger("HttpServer");

    public HttpServer(int port) {
        this.port = port;
        this.executor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public void start() {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            LOGGER.log(Level.INFO, () -> "HTTP Server started on port " + port);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                executor.submit(() -> {
                    try (clientSocket) {
                        HttpRequest.gateway(clientSocket);
                    } catch (IOException e) {
                        LOGGER.log(Level.WARNING, () -> "Client error: " + e.getMessage());
                    }
                });
            }
        } catch (IOException e) {
            LOGGER.log(Level.ERROR, () -> "Failed to start server: " + e.getMessage());
        }
    }
}
