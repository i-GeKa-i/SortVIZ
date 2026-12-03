package ru.sortviz.algorithm;

public final class InsertionSort {
    private InsertionSort() {}

    public static void sort(SortTrace trace) {
        for (int end = 1; end < trace.size(); end++) {
            for (int index = end; index > 0 && !trace.inOrder(index - 1, index); index--) {
                trace.swap(index - 1, index);
            }
        }
    }
}
