package ru.sortviz.integration;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.context.ConfigurableWebServerApplicationContext;
import ru.sortviz.SortVizApplication;

final class IntegrationServer implements AutoCloseable {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ConfigurableWebServerApplicationContext context = (ConfigurableWebServerApplicationContext)
            SpringApplication.from(SortVizApplication::main).run(
                    "--server.port=0", "--spring.application.name=sortviz-integration",
                    "--spring.main.banner-mode=off", "--logging.level.root=WARN").getApplicationContext();

    ConfigurableWebServerApplicationContext context() {
        return context;
    }

    HttpResponse<String> get(String path) throws IOException, InterruptedException {
        return client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    HttpResponse<String> sort(String json) throws IOException, InterruptedException {
        return client.send(request("/api/sort").header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path) {
        int port = context.getWebServer().getPort();
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10));
    }

    @Override
    public void close() {
        context.close();
    }
}
