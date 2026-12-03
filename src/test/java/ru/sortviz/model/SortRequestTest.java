package ru.sortviz.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.sortviz.model.SortRequest.Algorithm;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortRequest.Pivot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SortRequestTest {
    private final ObjectMapper json = new ObjectMapper();

    @ParameterizedTest
    @CsvSource({
            "2, 1, BUBBLE, ASC, FIRST",
            "5, -3, QUICK, DESC, LAST",
            "0, 0, MERGE, DESC, MIDDLE",
            "-7, 8, INSERTION, ASC, RANDOM",
            "-2147483648, 2147483647, SELECTION, ASC, MIDDLE",
            "7, 7, QUICK, DESC, null"
    })
    void readsNumbersAndOptions(int first, int second, Algorithm algorithm, Order order, String pivotName)
            throws JsonProcessingException {
        String pivotJson = pivotName.equals("null") ? "null" : "\"" + pivotName + "\"";
        String body = """
                {"data":[%d,%d],"algorithm":"%s","order":"%s","pivot":%s}
                """.formatted(first, second, algorithm, order, pivotJson);

        var request = json.readValue(body, SortRequest.class);
        assertArrayEquals(new int[] {first, second}, request.data());
        assertEquals(algorithm, request.algorithm());
        assertEquals(order, request.order());
        assertEquals(pivotName.equals("null") ? null : Pivot.valueOf(pivotName), request.pivot());
    }
}
