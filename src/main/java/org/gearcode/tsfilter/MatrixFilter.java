package org.gearcode.tsfilter;

/**
 * Двумерный пиксельный фильтр.
 * Проецирует точки на сетку W×H и оставляет по одной на каждый занятый пиксель.
 * Возвращает double[2][count]: [0] — time, [1] — value.
 */
public final class MatrixFilter {

    private MatrixFilter() {}

    public static double[][] downsample(double[] times, double[] values, int width, int height) {
        // Если пустой вход — нечего фильтровать
        int n = times.length;
        if (n == 0) return new double[][]{{}, {}};

        // Проход 1: границы данных
        double tMin = times[0], tMax = times[0];
        double vMin = values[0], vMax = values[0];
        for (int i = 1; i < n; i++) {
            if (times[i] < tMin) tMin = times[i];
            if (times[i] > tMax) tMax = times[i];
            if (values[i] < vMin) vMin = values[i];
            if (values[i] > vMax) vMax = values[i];
        }
        // Защита от вырожденных данных: все точки с одинаковым временем или значением
        double tRange = Math.max(tMax - tMin, 1e-15);
        double vRange = Math.max(vMax - vMin, 1e-15);

        // Булева сетка: занят ли пиксель
        int maxOut = width * height;
        boolean[] grid = new boolean[maxOut];
        double[] tmpT = new double[Math.min(n, maxOut)];
        double[] tmpV = new double[Math.min(n, maxOut)];
        int count = 0;

        // Проход 2: проекция каждой точки в пиксельные координаты
        for (int i = 0; i < n; i++) {
            int px = (int) Math.min(width - 1, (times[i] - tMin) / tRange * (width - 1));
            int py = (int) Math.min(height - 1, (values[i] - vMin) / vRange * (height - 1));
            int idx = py * width + px;
            if (!grid[idx]) {
                grid[idx] = true;
                tmpT[count] = times[i];
                tmpV[count] = values[i];
                count++;
            }
        }

        // Обрезаем буферы до реального количества отобранных точек
        double[] outT = new double[count];
        double[] outV = new double[count];
        System.arraycopy(tmpT, 0, outT, 0, count);
        System.arraycopy(tmpV, 0, outV, 0, count);
        return new double[][]{outT, outV};
    }
}
