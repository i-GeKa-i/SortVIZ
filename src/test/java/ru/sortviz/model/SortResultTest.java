package ru.sortviz.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.sortviz.model.SortResult.Metrics;
import ru.sortviz.model.SortResult.Operation;
import ru.sortviz.model.SortResult.Step;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SortResultTest {
    private final ObjectMapper json = new ObjectMapper();

    @ParameterizedTest
    @CsvSource({
            "COMPARE, 0, 1, 1, 0, 0, 0.0",
            "COMPARE, 0, 99, 1, 0, 0, 0.125",
            "SWAP, 4, 3, 0, 1, 0, 0.5",
            "SWAP, 2, 9, 0, 1, 0, 1.0",
            "WRITE, 0, -2147483648, 0, 0, 1, 2.25",
            "WRITE, 99, 2147483647, 0, 0, 1, 12.0"
    })
    void writesTheResponseContract(Operation operation, int first, int second, int comparisons, int swaps, int writes,
            double milliseconds) throws JsonProcessingException {
        var result = new SortResult(new int[] {-5, 6}, List.of(new Step(operation, first, second)),
                new Metrics(comparisons, swaps, writes, 1, milliseconds));
        String expected = """
                {
                  "sorted": [-5, 6],
                  "steps": [{"operation":"%s","first":%d,"second":%d}],
                  "metrics": {"comparisons":%d,"swaps":%d,"writes":%d,"steps":1,"milliseconds":%s}
                }
                """.formatted(operation, first, second, comparisons, swaps, writes, milliseconds);

        assertEquals(json.readTree(expected), json.valueToTree(result));
    }
}
