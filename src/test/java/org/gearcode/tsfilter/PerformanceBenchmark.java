package org.gearcode.tsfilter;

import org.gearcode.tsfilter.eval.PixelRenderer;
import org.gearcode.tsfilter.eval.QualityMetrics;
import org.gearcode.tsfilter.gen.SyntheticData;
import org.junit.jupiter.api.Test;

import java.util.function.Supplier;

public class PerformanceBenchmark {

    private static final int W = 1920;
    private static final int H = 1080;
    private static final int WARMUP = 5;
    private static final int ROUNDS = 10;
    private static final int[] SIZES = {100_000, 1_000_000, 10_000_000, 50_000_000};

    @Test
    void benchmarkAll() {
        System.out.println("=== Performance Benchmark ===");

        for (int size : SIZES) {
            System.out.printf("%n--- %,d points ---%n", size);
            SyntheticData data = SyntheticData.randomWalk(size, 42L);

            // Границы для рендера
            double tMin = data.times[0], tMax = data.times[0];
            double vMin = data.values[0], vMax = data.values[0];
            for (int i = 1; i < size; i++) {
                if (data.times[i] < tMin) tMin = data.times[i];
                if (data.times[i] > tMax) tMax = data.times[i];
                if (data.values[i] < vMin) vMin = data.values[i];
                if (data.values[i] > vMax) vMax = data.values[i];
            }

            // Эталонные рендеры по сырым данным
            boolean[] refScatter = PixelRenderer.scatter(data.times, data.values, size, W, H, tMin, tMax, vMin, vMax);
            boolean[] refLine = PixelRenderer.line(data.times, data.values, size, W, H, tMin, tMax, vMin, vMax);

            // MatrixFilter определяет бюджет для остальных
            int targetSize = MatrixFilter.downsample(data.times, data.values, W, H)[0].length;

            final double fTMin = tMin, fTMax = tMax, fVMin = vMin, fVMax = vMax;
            final int ts = targetSize;

            System.out.println();
            printHeader("SCATTER (2x2 px)");

            runAlgorithm("MatrixFilter 1920x1080", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> MatrixFilter.downsample(data.times, data.values, W, H));
            runAlgorithm("MatrixFilter 800x600", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> MatrixFilter.downsample(data.times, data.values, 800, 600));
            runAlgorithm("LTTB", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> LTTBFilter.downsample(data.times, data.values, ts));
            runAlgorithm("MinMax", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> MinMaxFilter.downsample(data.times, data.values, ts));
            runAlgorithm("M4", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> M4Filter.downsample(data.times, data.values, ts));
            runAlgorithm("MinMaxLTTB (x4)", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                    () -> MinMaxLTTBFilter.downsample(data.times, data.values, ts, 4));

            System.out.println();
            printHeader("LINE (1px Bresenham)");

            runAlgorithm("MatrixFilter 1920x1080", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> MatrixFilter.downsample(data.times, data.values, W, H));
            runAlgorithm("MatrixFilter 800x600", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> MatrixFilter.downsample(data.times, data.values, 800, 600));
            runAlgorithm("LTTB", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> LTTBFilter.downsample(data.times, data.values, ts));
            runAlgorithm("MinMax", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> MinMaxFilter.downsample(data.times, data.values, ts));
            runAlgorithm("M4", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> M4Filter.downsample(data.times, data.values, ts));
            runAlgorithm("MinMaxLTTB (x4)", refLine, fTMin, fTMax, fVMin, fVMax, false,
                    () -> MinMaxLTTBFilter.downsample(data.times, data.values, ts, 4));
        }
    }

    private void printHeader(String mode) {
        System.out.println("  " + mode);
        System.out.println("  Algorithm              |   ms   |  Out pts |  Cover |  Prec  | F1     | Visual");
        System.out.println("  -----------------------+--------+----------+--------+--------+--------+-------");
    }

    private void runAlgorithm(
            String name,
            boolean[] refBuf,
            double tMin, double tMax, double vMin, double vMax,
            boolean scatter,
            Supplier<double[][]> filter) {

        // Прогрев
        for (int i = 0; i < WARMUP; i++) filter.get();

        // Замер
        long best = Long.MAX_VALUE;
        double[][] result = null;
        for (int i = 0; i < ROUNDS; i++) {
            long start = System.nanoTime();
            result = filter.get();
            long elapsed = System.nanoTime() - start;
            if (elapsed < best) best = elapsed;
        }

        int count = result[0].length;

        // Рендер результата и сравнение с эталоном
        boolean[] candBuf = scatter
                ? PixelRenderer.scatter(result[0], result[1], count, W, H, tMin, tMax, vMin, vMax)
                : PixelRenderer.line(result[0], result[1], count, W, H, tMin, tMax, vMin, vMax);

        QualityMetrics m = QualityMetrics.compute(refBuf, candBuf, W, H);

        System.out.printf("  %-23s | %5.1f  | %,8d | %5.1f%% | %5.1f%% | %5.1f%% | %5.1f%%%n",
                name, best / 1e6, count,
                m.coverage * 100, m.precision * 100, m.f1 * 100, m.visual * 100);
    }
}
