package ru.sortviz.integration;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortVizApplicationIntegrationTest {
    private static IntegrationServer server;

    @BeforeAll
    static void startApplication() {
        server = new IntegrationServer();
    }

    @AfterAll
    static void stopApplication() {
        if (server != null) {
            server.close();
        }
    }

    @ParameterizedTest
    @CsvSource({
            "/, text/html, SortViz",
            "/index.html, text/html, chart-title",
            "/styles.css, text/css, .workspace",
            "/app.js, javascript, /api/sort"
    })
    void servesTheUserInterface(String path, String contentType, String expected) throws Exception {
        var response = server.get(path);
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains(contentType));
        assertTrue(response.body().contains(expected));
    }

    @Test
    void returnsNotFoundForAnUnknownResource() throws Exception {
        assertEquals(404, server.get("/does-not-exist").statusCode());
    }

    @Test
    void appliesStartupArgumentsPassedToMain() {
        assertEquals("sortviz-integration", server.context().getEnvironment().getProperty("spring.application.name"));
        assertEquals("0", server.context().getEnvironment().getProperty("server.port"));
        assertTrue(server.context().getWebServer().getPort() > 0);
    }
}
