package ru.sortviz.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.sortviz.model.SortRequest.Algorithm;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortRequest.Pivot;
import ru.sortviz.model.SortResult;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortApiIntegrationTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final int[] SAMPLE = {8, -3, 5, 5, 0, 2};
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

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("algorithmsAndOrders")
    void sortsThroughHttpAndReturnsAReplayableTrace(Algorithm algorithm, Order order) throws Exception {
        var result = requestSort(SAMPLE, algorithm, order, null);
        int[] expected = order == Order.ASC ? new int[] {-3, 0, 2, 5, 5, 8} : new int[] {8, 5, 5, 2, 0, -3};
        assertArrayEquals(expected, result.sorted());
        assertFalse(result.steps().isEmpty());
        assertEquals(result.steps().size(), result.metrics().steps());
        assertEquals(result.metrics().comparisons() + result.metrics().swaps() + result.metrics().writes(),
                result.metrics().steps());

        int[] replay = SAMPLE.clone();
        for (var step : result.steps()) {
            switch (step.operation()) {
                case COMPARE -> {
                    assertTrue(step.first() >= 0 && step.first() < replay.length);
                    assertTrue(step.second() >= 0 && step.second() < replay.length);
                }
                case SWAP -> {
                    int previous = replay[step.first()];
                    replay[step.first()] = replay[step.second()];
                    replay[step.second()] = previous;
                }
                case WRITE -> replay[step.first()] = step.second();
            }
        }
        assertArrayEquals(expected, replay);
    }

    static Stream<Arguments> algorithmsAndOrders() {
        return Arrays.stream(Algorithm.values()).flatMap(algorithm ->
                Arrays.stream(Order.values()).map(order -> Arguments.of(algorithm, order)));
    }

    @ParameterizedTest
    @EnumSource(Pivot.class)
    @NullSource
    void sortsWithAllPivotOptionsAndWithTheFieldOmitted(Pivot pivot) throws Exception {
        var result = requestSort(SAMPLE, Algorithm.QUICK, Order.ASC, pivot);
        assertArrayEquals(new int[] {-3, 0, 2, 5, 5, 8}, result.sorted());
        if (pivot == null) {
            assertEquals(requestSort(SAMPLE, Algorithm.QUICK, Order.ASC, Pivot.MIDDLE).steps(), result.steps());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 100})
    void acceptsBothAllowedArrayLengths(int length) throws Exception {
        int[] input = new Random(42).ints(length, -500, 500).toArray();
        var result = requestSort(input, Algorithm.MERGE, Order.ASC, null);
        assertArrayEquals(IntStream.of(input).sorted().toArray(), result.sorted());
        assertTrue(result.metrics().writes() >= length);
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void returnsAUsefulErrorForInvalidRequestData(String body, String message) throws Exception {
        assertBadRequest(body, message);
    }

    static Stream<Arguments> invalidRequests() throws Exception {
        String invalidLength = "Введите от 2 до 100 целых чисел.";
        String invalidOptions = "Выберите алгоритм и порядок сортировки.";
        return Stream.of(
                Arguments.of("{\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}", invalidLength),
                Arguments.of("{\"data\":null,\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}", invalidLength),
                Arguments.of("{\"data\":[],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}", invalidLength),
                Arguments.of("{\"data\":[1],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}", invalidLength),
                Arguments.of("{\"data\":" + JSON.writeValueAsString(new int[101])
                        + ",\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}", invalidLength),
                Arguments.of("{\"data\":[2,1],\"order\":\"ASC\"}", invalidOptions),
                Arguments.of("{\"data\":[2,1],\"algorithm\":\"BUBBLE\"}", invalidOptions));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{",
            "{\"data\":[1,2.4],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}",
            "{\"data\":[1,\"2\"],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}",
            "{\"data\":[1,null],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}",
            "{\"data\":[1,2147483648],\"algorithm\":\"BUBBLE\",\"order\":\"ASC\"}",
            "{\"data\":[2,1],\"algorithm\":\"MISSING\",\"order\":\"ASC\"}",
            "{\"data\":[2,1],\"algorithm\":0,\"order\":\"ASC\"}",
            "{\"data\":[2,1],\"algorithm\":\"QUICK\",\"order\":\"ASC\",\"pivot\":\"NONE\"}"
    })
    void rejectsMalformedJsonAndUnsupportedFieldValues(String body) throws Exception {
        assertBadRequest(body, "Проверьте, что массив содержит целые числа, а настройки заданы верно.");
    }

    @Test
    void keepsMetricsIndependentAcrossSeveralRequests() throws Exception {
        var first = requestSort(new int[] {2, 1}, Algorithm.BUBBLE, Order.ASC, null);
        var second = requestSort(new int[] {3, 2, 1}, Algorithm.MERGE, Order.DESC, null);
        var third = requestSort(new int[] {2, 1}, Algorithm.BUBBLE, Order.ASC, null);
        assertArrayEquals(new int[] {3, 2, 1}, second.sorted());
        assertTrue(second.metrics().writes() > 0);
        assertEquals(first.steps(), third.steps());
        assertEquals(1, third.metrics().comparisons());
        assertEquals(1, third.metrics().swaps());
        assertEquals(0, third.metrics().writes());
    }

    private SortResult requestSort(int[] input, Algorithm algorithm, Order order, Pivot pivot) throws Exception {
        var body = JSON.createObjectNode().put("algorithm", algorithm.name()).put("order", order.name());
        body.set("data", JSON.valueToTree(input));
        if (pivot != null) {
            body.put("pivot", pivot.name());
        }
        var response = server.sort(JSON.writeValueAsString(body));
        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").startsWith("application/json"));
        return JSON.readValue(response.body(), SortResult.class);
    }

    private void assertBadRequest(String body, String expected) throws Exception {
        var response = server.sort(body);
        assertEquals(400, response.statusCode());
        assertEquals(expected, JSON.readTree(response.body()).path("error").asText());
    }
}
