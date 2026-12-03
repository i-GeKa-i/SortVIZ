package ru.sortviz.service;

import java.util.Map;
import java.util.function.BiConsumer;
import org.springframework.stereotype.Service;
import ru.sortviz.algorithm.BubbleSort;
import ru.sortviz.algorithm.InsertionSort;
import ru.sortviz.algorithm.MergeSort;
import ru.sortviz.algorithm.QuickSort;
import ru.sortviz.algorithm.SelectionSort;
import ru.sortviz.algorithm.SortTrace;
import ru.sortviz.model.SortRequest;
import ru.sortviz.model.SortRequest.Algorithm;
import ru.sortviz.model.SortRequest.Pivot;
import ru.sortviz.model.SortResult;

@Service
public class SortService {
    private static final Map<Algorithm, BiConsumer<SortTrace, Pivot>> ALGORITHMS = Map.of(
            Algorithm.BUBBLE, (trace, pivot) -> BubbleSort.sort(trace),
            Algorithm.QUICK, QuickSort::sort,
            Algorithm.MERGE, (trace, pivot) -> MergeSort.sort(trace),
            Algorithm.INSERTION, (trace, pivot) -> InsertionSort.sort(trace),
            Algorithm.SELECTION, (trace, pivot) -> SelectionSort.sort(trace));

    public SortResult sort(SortRequest request) {
        if (request == null || request.data() == null || request.data().length < 2 || request.data().length > 100) {
            throw new IllegalArgumentException("Введите от 2 до 100 целых чисел.");
        }
        if (request.algorithm() == null || request.order() == null) {
            throw new IllegalArgumentException("Выберите алгоритм и порядок сортировки.");
        }

        var trace = new SortTrace(request.data(), request.order());
        Pivot pivot = request.pivot() == null ? Pivot.MIDDLE : request.pivot();
        long start = System.nanoTime();
        ALGORITHMS.get(request.algorithm()).accept(trace, pivot);
        return trace.result(System.nanoTime() - start);
    }
}
