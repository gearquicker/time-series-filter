package org.gearcode.tsfilter;

/**
 * MinMax-фильтр.
 * Из каждой корзины берёт минимум и максимум по значению.
 * Сохраняет все пики и провалы, но теряет распределение внутри корзины.
 * Возвращает double[2][count]: [0] — time, [1] — value.
 */
public final class MinMaxFilter {

    private MinMaxFilter() {}

    public static double[][] downsample(double[] times, double[] values, int targetSize) {
        // Если прореживать нечего — данных меньше, чем бюджет
        int n = times.length;
        if (n <= targetSize) {
            return new double[][]{times.clone(), values.clone()};
        }

        // По 2 точки на корзину (min + max)
        int buckets = targetSize / 2;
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

            // Выводим в хронологическом порядке
            int first = Math.min(minIdx, maxIdx);
            int second = Math.max(minIdx, maxIdx);

            tmpT[count] = times[first];
            tmpV[count] = values[first];
            count++;

            if (second != first) {
                tmpT[count] = times[second];
                tmpV[count] = values[second];
                count++;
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
