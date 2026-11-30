package server;

import java.util.concurrent.ExecutionException;

import server.http_server.HttpServer;
import server.socket_server.SocketServer;

public class Server {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        HttpServer httpServer = new HttpServer(3000);
        SocketServer socketServer = new SocketServer(3001);

        Thread http   = Thread.ofVirtual().start(httpServer::start);
        Thread socket = Thread.ofVirtual().start(socketServer::start);

        http.join();
        socket.join();
    }

}
