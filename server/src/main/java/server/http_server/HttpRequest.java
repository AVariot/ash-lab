package server.http_server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class HttpRequest {
    private record Req(/*String client, */String method, String path, String version, String host,  Map<String, String> headers) {}
    private record Res(String headers, String body) {}

    public static void gateway(Socket client) throws IOException {
        String request = handleClient(client);
        Req req = parseRequest(request);
        if (req == null) {
            clientResponse(req, client, new Res("HTTP/1.1 400 Bad Request\r\nContent-Type: text/html\r\n", "<b>Bad Request</b>"));
            return;
        }
        resolver(req, client);
    }

    private static void resolver(Req req, Socket client) throws IOException {
        if ("/".equals(req.path)) {
            clientResponse(req, client, new Res("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\n", "<b>Hello World</b>"));
        } else {
            clientResponse(req, client, new Res("HTTP/1.1 404 Not Found\r\nContent-Type: text/html\r\n", "<b>Page Not Found</b>"));
        }
    }

    private static void clientResponse(Req req, Socket client, Res res) throws IOException {
        OutputStream clientOutput = client.getOutputStream();
        clientOutput.write(res.headers.getBytes(StandardCharsets.UTF_8));   // se termine déjà par \r\n
        byte[] body = res.body.getBytes(StandardCharsets.UTF_8);
        clientOutput.write(("Content-Length: " + body.length + "\r\n").getBytes(StandardCharsets.UTF_8));
        clientOutput.write("\r\n".getBytes(StandardCharsets.UTF_8));        // la seule ligne vide
        clientOutput.write(body);
        clientOutput.flush();
        client.close();
    }

    private static Req parseRequest(String request) {
        String[] requestsLines = request.split("\r\n");
        String[] requestLine = requestsLines[0].split(" ");
        if (requestLine.length != 3) {
            return null;
        }
        String method = requestLine[0];
        String path = requestLine[1];
        String version = requestLine[2];
        Map<String, String> headers = new HashMap<>();

        for (int i = 1; i < requestsLines.length; i++) {
            int colon = requestsLines[i].indexOf(':');
            if (colon > 0) {
                headers.put(requestsLines[i].substring(0, colon).trim().toLowerCase(),
                            requestsLines[i].substring(colon + 1).trim());
            }
        }

        return new Req(method, path, version, headers.get("host"), headers);
    }

    private static String handleClient(Socket client) throws IOException {
        System.out.println("Debug: got new client " + client.toString());
        BufferedReader br = new BufferedReader(new InputStreamReader(client.getInputStream()));

        StringBuilder requestBuilder = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null && !line.isBlank()) {
            requestBuilder.append(line + "\r\n");
        }

        String request = requestBuilder.toString();

        return request;
    }
}
