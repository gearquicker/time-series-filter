package org.gearcode.tsfilter;

import java.util.Arrays;

/**
 * M4-фильтр.
 * Из каждой корзины берёт 4 точки: первую, последнюю, минимум и максимум.
 * Даёт pixel-perfect результат на линейных графиках.
 * Возвращает double[2][count]: [0] — time, [1] — value.
 */
public final class M4Filter {

    private M4Filter() {}

    public static double[][] downsample(double[] times, double[] values, int targetSize) {
        // Если прореживать нечего — данных меньше, чем бюджет
        int n = times.length;
        if (n <= targetSize) {
            return new double[][]{times.clone(), values.clone()};
        }

        // По 4 точки на корзину (first, last, min, max)
        int buckets = targetSize / 4;
        if (buckets < 1) buckets = 1;
        double bucketSize = (double) n / buckets;

        double[] tmpT = new double[targetSize];
        double[] tmpV = new double[targetSize];
        int count = 0;

        for (int b = 0; b < buckets; b++) {
            int start = (int) (b * bucketSize);
            int end = (int) ((b + 1) * bucketSize);
            if (end > n) end = n;
            if (start >= end) continue;

            int minIdx = start, maxIdx = start;
            for (int i = start + 1; i < end; i++) {
                if (values[i] < values[minIdx]) minIdx = i;
                if (values[i] > values[maxIdx]) maxIdx = i;
            }

            // Сортируем индексы по позиции, дедуплицируем
            int[] indices = {start, end - 1, minIdx, maxIdx};
            Arrays.sort(indices);

            int prev = -1;
            for (int idx : indices) {
                if (idx != prev) {
                    tmpT[count] = times[idx];
                    tmpV[count] = values[idx];
                    count++;
                    prev = idx;
                }
            }
        }

        // Обрезаем буферы до реального количества
        double[] outT = new double[count];
        double[] outV = new double[count];
        System.arraycopy(tmpT, 0, outT, 0, count);
        System.arraycopy(tmpV, 0, outV, 0, count);
        return new double[][]{outT, outV};
    }
}
