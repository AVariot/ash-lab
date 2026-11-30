package server;

import server.ash_db.AshDb;
import server.ash_db.Repl;
import server.http_server.HttpServer;
import server.socket_server.SocketServer;

public class Server {
    public static void main(String[] args) throws Exception {
        AshDb db = new AshDb();                       // une seule instance pour tout le programme

        if (args.length > 0 && args[0].equals("repl")) {
            Repl.start(db);                           // mode terminal : make repl
            return;
        }

        HttpServer httpServer = new HttpServer(3000);
        SocketServer socketServer = new SocketServer(3001);

        Thread http   = Thread.ofVirtual().start(httpServer::start);
        Thread socket = Thread.ofVirtual().start(socketServer::start);

        http.join();
        socket.join();
    }

}
