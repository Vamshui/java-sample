package com.college.frontend;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.Executors;

/** Web UI ("frontend" service): serves the page and proxies /api/* to API_URL. */
public class FrontendServer {
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private final String apiUrl;

    FrontendServer(String apiUrl) {
        this.apiUrl = apiUrl.replaceAll("/+$", "");
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "3000"));
        String apiUrl = System.getenv().getOrDefault("API_URL", "http://localhost:4000");
        FrontendServer fe = new FrontendServer(apiUrl);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", fe::proxy);
        server.createContext("/", fe::page);
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("Frontend on http://localhost:" + port + " -> API_URL=" + apiUrl);
    }

    private void page(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (!path.equals("/") && !path.equals("/index.html")) {
            ex.sendResponseHeaders(404, -1);
            ex.close();
            return;
        }
        try (InputStream in = FrontendServer.class.getResourceAsStream("/static/index.html")) {
            byte[] bytes = in.readAllBytes();
            ex.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
        }
        ex.close();
    }

    private void proxy(HttpExchange ex) throws IOException {
        String target = apiUrl + ex.getRequestURI().getRawPath().substring("/api".length())
                + (ex.getRequestURI().getRawQuery() != null ? "?" + ex.getRequestURI().getRawQuery() : "");
        try {
            byte[] body = ex.getRequestBody().readAllBytes();
            HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(target))
                    .header("Content-Type", "application/json")
                    .method(ex.getRequestMethod(), body.length == 0
                            ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofByteArray(body));
            HttpResponse<byte[]> resp = CLIENT.send(rb.build(), HttpResponse.BodyHandlers.ofByteArray());
            ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            byte[] out = resp.body();
            boolean empty = resp.statusCode() == 204 || out.length == 0;
            ex.sendResponseHeaders(resp.statusCode(), empty ? -1 : out.length);
            if (!empty) {
                ex.getResponseBody().write(out);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail(ex);
        } catch (IOException | RuntimeException e) {
            fail(ex);
        }
        ex.close();
    }

    private static void fail(HttpExchange ex) throws IOException {
        byte[] msg = "{\"error\":\"API unavailable\"}".getBytes();
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(502, msg.length);
        ex.getResponseBody().write(msg);
    }
}
