package org.gearcode.tsfilter;

/**
 * Largest Triangle Three Buckets.
 * Разбивает ряд на корзины, из каждой берёт точку, образующую треугольник
 * максимальной площади с соседними корзинами. Сохраняет визуальный силуэт линии.
 * Возвращает double[2][targetSize]: [0] — time, [1] — value.
 */
public final class LTTBFilter {

    private LTTBFilter() {}

    public static double[][] downsample(double[] times, double[] values, int targetSize) {
        // Если прореживать нечего — данных меньше, чем бюджет
        int n = times.length;
        if (n <= targetSize) {
            return new double[][]{times.clone(), values.clone()};
        }
        // Минимум 3 точки: первая, одна внутренняя, последняя
        if (targetSize < 3) targetSize = 3;

        double[] outT = new double[targetSize];
        double[] outV = new double[targetSize];

        // Первая точка всегда в выборке
        outT[0] = times[0];
        outV[0] = values[0];
        int count = 1;

        double bucketSize = (double) (n - 2) / (targetSize - 2);
        int prevSelected = 0;

        for (int bucket = 1; bucket < targetSize - 1; bucket++) {
            // Границы текущей корзины
            int bucketStart = (int) Math.round(1 + (bucket - 1) * bucketSize);
            int bucketEnd = (int) Math.round(1 + bucket * bucketSize);
            if (bucketEnd > n - 1) bucketEnd = n - 1;

            // Среднее следующей корзины — вершина «целевого» треугольника
            int nextStart = (int) Math.round(1 + bucket * bucketSize);
            int nextEnd = (int) Math.round(1 + (bucket + 1) * bucketSize);
            if (nextEnd > n - 1) nextEnd = n - 1;

            double avgT = 0, avgV = 0;
            int nextLen = nextEnd - nextStart;
            if (nextLen <= 0) {
                avgT = times[nextStart];
                avgV = values[nextStart];
            } else {
                for (int i = nextStart; i < nextEnd; i++) {
                    avgT += times[i];
                    avgV += values[i];
                }
                avgT /= nextLen;
                avgV /= nextLen;
            }

            // Ищем точку с максимальной площадью треугольника
            double maxArea = -1;
            int bestIdx = bucketStart;
            double pT = times[prevSelected];
            double pV = values[prevSelected];

            for (int i = bucketStart; i < bucketEnd; i++) {
                double area = Math.abs(
                        (pT - avgT) * (values[i] - pV) -
                        (pT - times[i]) * (avgV - pV));
                if (area > maxArea) {
                    maxArea = area;
                    bestIdx = i;
                }
            }

            outT[count] = times[bestIdx];
            outV[count] = values[bestIdx];
            count++;
            prevSelected = bestIdx;
        }

        // Последняя точка всегда в выборке
        outT[count] = times[n - 1];
        outV[count] = values[n - 1];

        return new double[][]{outT, outV};
    }
}
