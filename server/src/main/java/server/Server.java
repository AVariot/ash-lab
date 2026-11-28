package server;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import server.http_server.HttpServer;

public class Server {
    public static void main(String[] args) throws InterruptedException, ExecutionException {
        HttpServer httpServer = new HttpServer(3000);

        httpServer.start();
    }

}
