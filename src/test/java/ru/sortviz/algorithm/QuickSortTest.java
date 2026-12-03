package ru.sortviz.algorithm;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortRequest.Pivot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class QuickSortTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("ru.sortviz.algorithm.AlgorithmCases#inputs")
    void sorts(String scenario, Order order, int[] input, int[] expected) {
        var trace = new SortTrace(input, order);
        QuickSort.sort(trace, Pivot.MIDDLE);
        assertArrayEquals(expected, trace.result(0).sorted());
    }
}
