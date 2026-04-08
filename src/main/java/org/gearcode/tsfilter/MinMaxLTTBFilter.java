package org.gearcode.tsfilter;

/**
 * Гибрид MinMax + LTTB.
 * Первый проход: MinMax с расширенным бюджетом фиксирует экстремумы.
 * Второй проход: LTTB сглаживает результат до целевого размера.
 * Возвращает double[2][targetSize]: [0] — time, [1] — value.
 */
public final class MinMaxLTTBFilter {

    private MinMaxLTTBFilter() {}

    public static double[][] downsample(double[] times, double[] values, int targetSize, int expansionFactor) {
        // Если прореживать нечего — данных меньше, чем бюджет
        int n = times.length;
        if (n <= targetSize) {
            return new double[][]{times.clone(), values.clone()};
        }

        // Расширенный MinMax: берём в expansionFactor раз больше точек
        double[][] mm = MinMaxFilter.downsample(times, values, targetSize * expansionFactor);

        // LTTB сглаживает до целевого размера
        return LTTBFilter.downsample(mm[0], mm[1], targetSize);
    }
}
