package shop.metrics;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class MetricsServer {

    private static final int PORT = 8081;

    private MetricsServer() {
    }

    public static void start() {
        try {
            HttpServer server = HttpServer.create(
                    new InetSocketAddress(PORT),
                    0
            );

            server.createContext("/metrics", exchange -> {
                String response = AppMetrics.getRegistry().scrape();

                byte[] data = response.getBytes(StandardCharsets.UTF_8);

                exchange.getResponseHeaders().set(
                        "Content-Type",
                        "text/plain; charset=UTF-8"
                );

                exchange.sendResponseHeaders(200, data.length);

                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(data);
                }
            });

            server.start();

            System.out.println(
                    "Metrics endpoint: http://localhost:" + PORT + "/metrics"
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Не удалось запустить metrics server",
                    e
            );
        }
    }
}