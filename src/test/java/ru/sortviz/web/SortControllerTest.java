package ru.sortviz.web;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.sortviz.model.SortRequest;
import ru.sortviz.model.SortRequest.Algorithm;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortResult;
import ru.sortviz.model.SortResult.Metrics;
import ru.sortviz.service.SortService;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class SortControllerTest {
    @ParameterizedTest
    @CsvSource({"BUBBLE, ASC", "QUICK, ASC", "MERGE, ASC", "INSERTION, ASC", "SELECTION, ASC", "QUICK, DESC"})
    void forwardsTheRequestAndReturnsTheServiceResult(Algorithm algorithm, Order order) {
        var request = new SortRequest(new int[] {1, 1}, algorithm, order, null);
        var expected = new SortResult(new int[] {1, 1}, List.of(), new Metrics(0, 0, 0, 0, 0));
        var service = new SortService() {
            @Override
            public SortResult sort(SortRequest received) {
                assertSame(request, received);
                return expected;
            }
        };
        assertSame(expected, new SortController(service).sort(request));
    }

    @ParameterizedTest
    @ValueSource(strings = {"нет массива", "слишком короткий", "слишком длинный", "нет алгоритма", "нет порядка", "error"})
    void mapsTheExceptionMessageToAnErrorField(String message) {
        var controller = new SortController(new SortService());
        assertEquals(Map.of("error", message), controller.invalidArguments(new IllegalArgumentException(message)));
    }

    @Test
    void invalidJsonHasTheExpectedErrorMessage() {
        var controller = new SortController(new SortService());
        assertEquals(Map.of("error", "Проверьте, что массив содержит целые числа, а настройки заданы верно."),
                controller.invalidJson());
    }
}
