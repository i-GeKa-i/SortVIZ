package ru.sortviz.service;

import java.util.Arrays;
import java.util.Random;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.sortviz.model.SortRequest;
import ru.sortviz.model.SortRequest.Algorithm;
import ru.sortviz.model.SortRequest.Order;
import ru.sortviz.model.SortRequest.Pivot;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SortServiceTest {
    private final SortService service = new SortService();

    @ParameterizedTest(name = "{0}, {1}: {2}")
    @MethodSource("sortingCases")
    void sortsAndRecordsReplayableSteps(Algorithm algorithm, Order order, String scenario, int[] data) {
        checkRun(data, algorithm, order, Pivot.MIDDLE);
    }

    static Stream<Arguments> sortingCases() {
        return Arrays.stream(Algorithm.values()).flatMap(algorithm ->
                Arrays.stream(Order.values()).flatMap(order -> Stream.of(
                        Arguments.of(algorithm, order, "mixed with integer limits",
                                new int[] {Integer.MAX_VALUE, -4, 0, 9, -4, Integer.MIN_VALUE, 9}),
                        Arguments.of(algorithm, order, "minimum length", new int[] {2, 1}),
                        Arguments.of(algorithm, order, "equal values", new int[] {3, 3, 3}),
                        Arguments.of(algorithm, order, "ascending input", new int[] {-5, 0, 2, 4, 12}),
                        Arguments.of(algorithm, order, "descending input", new int[] {12, 4, 2, 0, -5}),
                        Arguments.of(algorithm, order, "maximum length",
                                new Random(42).ints(100, -50, 51).toArray()))));
    }

    @ParameterizedTest(name = "{0}, {1}")
    @MethodSource("pivotCases")
    void quickSortSupportsAllPivots(Pivot pivot, Order order) {
        checkRun(new int[] {10, 2, 10, -7, 4}, Algorithm.QUICK, order, pivot);
    }

    static Stream<Arguments> pivotCases() {
        return Arrays.stream(Pivot.values()).flatMap(pivot ->
                Arrays.stream(Order.values()).map(order -> Arguments.of(pivot, order)));
    }

    @Test
    void quickSortUsesMiddlePivotWhenOmitted() {
        int[] data = {10, 2, 10, -7, 4};
        var implicit = service.sort(new SortRequest(data, Algorithm.QUICK, Order.ASC, null));
        var explicit = service.sort(new SortRequest(data, Algorithm.QUICK, Order.ASC, Pivot.MIDDLE));
        assertArrayEquals(explicit.sorted(), implicit.sorted());
        assertEquals(explicit.steps(), implicit.steps());
    }

    @ParameterizedTest(name = "length {0}")
    @ValueSource(ints = {0, 1, 101, 1000})
    void rejectsArrayLengthsOutsideTheAllowedRange(int length) {
        assertThrows(IllegalArgumentException.class,
                () -> service.sort(new SortRequest(new int[length], Algorithm.BUBBLE, Order.ASC, null)));
    }

    @Test
    void rejectsMissingRequest() {
        assertThrows(IllegalArgumentException.class, () -> service.sort(null));
    }

    @Test
    void rejectsMissingData() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sort(new SortRequest(null, Algorithm.BUBBLE, Order.ASC, null)));
    }

    @Test
    void rejectsMissingAlgorithm() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sort(new SortRequest(new int[] {2, 1}, null, Order.ASC, null)));
    }

    @Test
    void rejectsMissingOrder() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sort(new SortRequest(new int[] {2, 1}, Algorithm.BUBBLE, null, null)));
    }

    @Test
    void insertionMovesTheNewElementAcrossTheSortedPrefix() {
        var result = service.sort(new SortRequest(new int[] {2, 3, 1}, Algorithm.INSERTION, Order.ASC, null));
        assertArrayEquals(new int[] {1, 2, 3}, result.sorted());
        assertEquals(3, result.metrics().comparisons());
        assertEquals(2, result.metrics().swaps());
    }

    @Test
    void selectionSwapsTheExtremumIntoPlaceAfterScanning() {
        var result = service.sort(new SortRequest(new int[] {3, 2, 1}, Algorithm.SELECTION, Order.ASC, null));
        assertArrayEquals(new int[] {1, 2, 3}, result.sorted());
        assertEquals(3, result.metrics().comparisons());
        assertEquals(1, result.metrics().swaps());
    }

    private void checkRun(int[] input, Algorithm algorithm, Order order, Pivot pivot) {
        int[] data = input.clone();
        int[] expected = Arrays.stream(input).boxed()
                .sorted(order == Order.ASC ? Integer::compare : (a, b) -> Integer.compare(b, a))
                .mapToInt(Integer::intValue)
                .toArray();
        var result = service.sort(new SortRequest(data, algorithm, order, pivot));

        int comparisons = 0;
        int swaps = 0;
        int writes = 0;
        int[] replay = input.clone();
        for (var step : result.steps()) {
            int first = step.first();
            int second = step.second();
            assertTrue(first >= 0 && first < replay.length);
            switch (step.operation()) {
                case COMPARE -> {
                    assertTrue(second >= 0 && second < replay.length);
                    comparisons++;
                }
                case SWAP -> {
                    int value = replay[first];
                    replay[first] = replay[second];
                    replay[second] = value;
                    swaps++;
                }
                case WRITE -> {
                    replay[first] = second;
                    writes++;
                }
            }
        }
        assertArrayEquals(input, data);
        assertArrayEquals(expected, result.sorted());
        assertArrayEquals(expected, replay);
        assertEquals(comparisons, result.metrics().comparisons());
        assertEquals(swaps, result.metrics().swaps());
        assertEquals(writes, result.metrics().writes());
        assertEquals(result.steps().size(), result.metrics().steps());
        assertEquals(comparisons + swaps + writes, result.metrics().steps());
    }
}
