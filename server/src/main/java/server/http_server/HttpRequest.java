package server.http_server;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class HttpRequest {
    private record Req(/*String client, */String method, String path, String version, String host, String headers) {}
    private record Res(String headers, String body) {}

    public static void gateway(Socket client) throws IOException {
        String request = handleClient(client);
        Req req = parseRequest(request);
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
        clientOutput.write(res.headers.getBytes());
        clientOutput.write("\r\n".getBytes());
        byte[] body = res.body.getBytes(StandardCharsets.UTF_8);
        clientOutput.write(("Content-Length: " + body.length + "\r\n").getBytes());
        clientOutput.write("\r\n".getBytes());
        clientOutput.write(body);
        clientOutput.flush();
        client.close();
    }

    private static Req parseRequest(String request) {
        String[] requestsLines = request.split("\r\n");
        String[] requestLine = requestsLines[0].split(" ");
        String method = requestLine[0];
        String path = requestLine[1];
        String version = requestLine[2];
        String host = requestsLines[1].split(" ")[1];

        List<String> headers = new ArrayList<>();
        for (int h = 2; h < requestsLines.length; h++) {
            String header = requestsLines[h];
            headers.add(header);
        }

        return new Req(/*client.toString(), */method, path, version, host, headers.toString());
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
