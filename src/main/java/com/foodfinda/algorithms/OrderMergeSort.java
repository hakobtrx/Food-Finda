package com.foodfinda.algorithms;

import com.foodfinda.models.FoodOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Merge sort for orders, using the same priority rules as the dispatch queue. */
public final class OrderMergeSort {
    private OrderMergeSort() { }

    /** Returns a new list ordered by urgency, placement time, then order ID. */
    public static List<FoodOrder> sort(List<FoodOrder> orders) {
        List<FoodOrder> result = new ArrayList<>(orders);
        if (result.size() < 2) return List.copyOf(result);

        List<FoodOrder> buffer = new ArrayList<>(result);
        mergeSort(result, buffer, 0, result.size(), OrderPriority.comparator());
        return List.copyOf(result);
    }

    private static void mergeSort(List<FoodOrder> orders, List<FoodOrder> buffer,
                                  int start, int end, Comparator<FoodOrder> comparator) {
        if (end - start < 2) return;

        int middle = start + (end - start) / 2;
        mergeSort(orders, buffer, start, middle, comparator);
        mergeSort(orders, buffer, middle, end, comparator);
        merge(orders, buffer, start, middle, end, comparator);
    }

    private static void merge(List<FoodOrder> orders, List<FoodOrder> buffer,
                              int start, int middle, int end,
                              Comparator<FoodOrder> comparator) {
        int left = start;
        int right = middle;

        for (int index = start; index < end; index++) {
            if (left < middle && (right >= end
                    || comparator.compare(orders.get(left), orders.get(right)) <= 0)) {
                buffer.set(index, orders.get(left++));
            } else {
                buffer.set(index, orders.get(right++));
            }
        }

        for (int index = start; index < end; index++) {
            orders.set(index, buffer.get(index));
        }
    }
}
