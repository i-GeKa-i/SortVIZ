package ru.sortviz.algorithm;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortResult.Metrics;
import ru.sortviz.model.SortResult.Operation;
import ru.sortviz.model.SortResult.Step;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SortTraceTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 6, 50, 100})
    void reportsArrayLength(int length) {
        assertEquals(length, new SortTrace(new int[length], Order.ASC).size());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 4, 5})
    void readsValuesFromItsOwnCopy(int index) {
        int[] input = {Integer.MIN_VALUE, -2, 0, 5, 5, Integer.MAX_VALUE};
        int expected = input[index];
        var trace = new SortTrace(input, Order.ASC);
        input[index] = 123;
        assertEquals(expected, trace.valueAt(index));
    }

    @ParameterizedTest
    @MethodSource("comparisons")
    void comparesAndRecordsPositions(Order order, int first, int second, boolean expected) {
        var trace = new SortTrace(new int[] {Integer.MIN_VALUE, -2, -2, Integer.MAX_VALUE}, order);
        assertEquals(expected, trace.inOrder(first, second));
        var result = trace.result(0);
        assertEquals(List.of(new Step(Operation.COMPARE, first, second)), result.steps());
        assertEquals(new Metrics(1, 0, 0, 1, 0), result.metrics());
    }

    static Stream<Arguments> comparisons() {
        return Stream.of(
                Arguments.of(Order.ASC, 0, 3, true),
                Arguments.of(Order.ASC, 3, 0, false),
                Arguments.of(Order.ASC, 1, 2, true),
                Arguments.of(Order.DESC, 0, 3, false),
                Arguments.of(Order.DESC, 3, 0, true),
                Arguments.of(Order.DESC, 1, 2, true));
    }

    @ParameterizedTest
    @MethodSource("swaps")
    void swapsValuesAndRecordsOnlyDifferentPositions(int first, int second, int[] expected, int count) {
        var trace = new SortTrace(new int[] {Integer.MIN_VALUE, -2, -2, 0, Integer.MAX_VALUE}, Order.ASC);
        trace.swap(first, second);
        var result = trace.result(0);
        assertArrayEquals(expected, result.sorted());
        List<Step> steps = count == 0 ? List.of() : List.of(new Step(Operation.SWAP, first, second));
        assertEquals(steps, result.steps());
        assertEquals(new Metrics(0, count, 0, count, 0), result.metrics());
    }

    static Stream<Arguments> swaps() {
        int low = Integer.MIN_VALUE;
        int high = Integer.MAX_VALUE;
        return Stream.of(
                Arguments.of(0, 1, new int[] {-2, low, -2, 0, high}, 1),
                Arguments.of(0, 4, new int[] {high, -2, -2, 0, low}, 1),
                Arguments.of(4, 2, new int[] {low, -2, high, 0, -2}, 1),
                Arguments.of(1, 2, new int[] {low, -2, -2, 0, high}, 1),
                Arguments.of(3, 3, new int[] {low, -2, -2, 0, high}, 0),
                Arguments.of(3, 4, new int[] {low, -2, -2, high, 0}, 1));
    }

    @ParameterizedTest
    @MethodSource("writes")
    void recordsTheWrittenValue(int index, int value, int[] expected) {
        var trace = new SortTrace(new int[] {1, 2, 3}, Order.ASC);
        trace.write(index, value);
        var result = trace.result(0);
        assertArrayEquals(expected, result.sorted());
        assertEquals(List.of(new Step(Operation.WRITE, index, value)), result.steps());
        assertEquals(new Metrics(0, 0, 1, 1, 0), result.metrics());
    }

    static Stream<Arguments> writes() {
        return Stream.of(
                Arguments.of(0, -8, new int[] {-8, 2, 3}),
                Arguments.of(1, 0, new int[] {1, 0, 3}),
                Arguments.of(2, 12, new int[] {1, 2, 12}),
                Arguments.of(0, Integer.MIN_VALUE, new int[] {Integer.MIN_VALUE, 2, 3}),
                Arguments.of(2, Integer.MAX_VALUE, new int[] {1, 2, Integer.MAX_VALUE}),
                Arguments.of(1, 2, new int[] {1, 2, 3}));
    }

    @ParameterizedTest
    @MethodSource("durations")
    void returnsASnapshotWithMilliseconds(long nanos, double expectedMilliseconds) {
        var trace = new SortTrace(new int[] {2, 1}, Order.ASC);
        trace.inOrder(0, 1);
        trace.swap(0, 1);
        trace.write(1, 7);
        var snapshot = trace.result(nanos);
        trace.write(0, -5);

        assertArrayEquals(new int[] {1, 7}, snapshot.sorted());
        assertEquals(List.of(new Step(Operation.COMPARE, 0, 1), new Step(Operation.SWAP, 0, 1),
                new Step(Operation.WRITE, 1, 7)), snapshot.steps());
        assertEquals(new Metrics(1, 1, 1, 3, expectedMilliseconds), snapshot.metrics());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.steps().clear());
        snapshot.sorted()[1] = -9;
        assertArrayEquals(new int[] {-5, 7}, trace.result(nanos).sorted());
    }

    static Stream<Arguments> durations() {
        return Stream.of(
                Arguments.of(0L, 0.0),
                Arguments.of(1L, 0.000001),
                Arguments.of(1_000L, 0.001),
                Arguments.of(500_000L, 0.5),
                Arguments.of(1_000_000L, 1.0),
                Arguments.of(2_250_000L, 2.25));
    }
}
