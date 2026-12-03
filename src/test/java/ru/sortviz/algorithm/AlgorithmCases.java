package ru.sortviz.algorithm;

import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import ru.sortviz.model.SortRequest.Order;

final class AlgorithmCases {
    private AlgorithmCases() {}

    static Stream<Arguments> inputs() {
        return Stream.of(
                Arguments.of("empty array", Order.ASC, new int[0], new int[0]),
                Arguments.of("single value", Order.DESC, new int[] {7}, new int[] {7}),
                Arguments.of("ascending input", Order.ASC, new int[] {-2, 0, 3}, new int[] {-2, 0, 3}),
                Arguments.of("reversed input", Order.ASC, new int[] {4, 3, 2, 1}, new int[] {1, 2, 3, 4}),
                Arguments.of("equal values", Order.DESC, new int[] {5, 5, 5}, new int[] {5, 5, 5}),
                Arguments.of("duplicates and negatives", Order.DESC, new int[] {-3, 5, 0, -3},
                        new int[] {5, 0, -3, -3}),
                Arguments.of("integer limits", Order.ASC, new int[] {Integer.MAX_VALUE, -1, Integer.MIN_VALUE},
                        new int[] {Integer.MIN_VALUE, -1, Integer.MAX_VALUE}));
    }
}
