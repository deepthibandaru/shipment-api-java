import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/** A small read-only REST API over made-up shipment data. */
public class ShipmentApi {

    record Shipment(String id, String destination, String status) {
        String toJson() {
            return String.format("{\"id\":\"%s\",\"destination\":\"%s\",\"status\":\"%s\"}", id, destination, status);
        }
    }

    static final List<Shipment> SHIPMENTS = List.of(
        new Shipment("SH-1001", "Dallas", "DELIVERED"),
        new Shipment("SH-1002", "Chicago", "DELAYED"),
        new Shipment("SH-1003", "Austin", "IN_TRANSIT"),
        new Shipment("SH-1004", "Denver", "DELAYED"),
        new Shipment("SH-1005", "Atlanta", "IN_TRANSIT"));

    static String toJsonArray(List<Shipment> list) {
        return list.stream().map(Shipment::toJson).collect(Collectors.joining(",", "[", "]"));
    }

    static List<Shipment> byStatus(String status) {
        return SHIPMENTS.stream()
            .filter(s -> s.status().equalsIgnoreCase(status))
            .toList();
    }

    static void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) {
            send(exchange, 405, "{\"error\":\"only GET is supported\"}");
            return;
        }
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getQuery();

        if (path.equals("/shipments")) {
            boolean filtered = query != null && query.startsWith("status=");
            List<Shipment> result = filtered ? byStatus(query.substring("status=".length())) : SHIPMENTS;
            send(exchange, 200, toJsonArray(result));
        } else if (path.startsWith("/shipments/")) {
            String id = path.substring("/shipments/".length());
            SHIPMENTS.stream()
                .filter(s -> s.id().equalsIgnoreCase(id))
                .findFirst()
                .ifPresentOrElse(
                    s -> sendQuietly(exchange, 200, s.toJson()),
                    () -> sendQuietly(exchange, 404, "{\"error\":\"shipment not found\"}"));
        } else {
            send(exchange, 404, "{\"error\":\"not found\"}");
        }
    }

    static void send(HttpExchange exchange, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(code, bytes.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(bytes);
        }
    }

    static void sendQuietly(HttpExchange exchange, int code, String body) {
        try {
            send(exchange, code, body);
        } catch (IOException e) {
            System.err.println("Could not send response: " + e.getMessage());
        }
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 8080), 0);
        server.createContext("/", ShipmentApi::handle);
        server.start();
        System.out.println("Listening on http://localhost:8080/shipments");
    }
}
