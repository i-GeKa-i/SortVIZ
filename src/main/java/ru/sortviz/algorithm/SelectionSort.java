package ru.sortviz.algorithm;

public final class SelectionSort {
    private SelectionSort() {}

    public static void sort(SortTrace trace) {
        for (int start = 0; start < trace.size() - 1; start++) {
            int best = start;
            for (int index = start + 1; index < trace.size(); index++) {
                if (!trace.inOrder(best, index)) {
                    best = index;
                }
            }
            trace.swap(start, best);
        }
    }
}
