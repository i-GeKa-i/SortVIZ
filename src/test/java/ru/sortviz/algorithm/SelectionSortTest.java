package ru.sortviz.algorithm;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import ru.sortviz.model.SortRequest.Order;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SelectionSortTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("ru.sortviz.algorithm.AlgorithmCases#inputs")
    void sorts(String scenario, Order order, int[] input, int[] expected) {
        var trace = new SortTrace(input, order);
        SelectionSort.sort(trace);
        assertArrayEquals(expected, trace.result(0).sorted());
    }
}
