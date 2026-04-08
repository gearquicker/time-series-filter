package org.gearcode.tsfilter;

import org.gearcode.tsfilter.eval.PixelRenderer;
import org.gearcode.tsfilter.eval.QualityMetrics;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Тест на реальных данных.
 *
 * Ожидает файлы в папке customData.
 * Формат: две колонки через табуляцию — time\tvalue.
 * Заголовок опционален (строки, не начинающиеся с цифры или минуса, пропускаются).
 *
 * Запуск:
 *   mvn test -Dtest=RealDataBenchmark
 *
 * Если папка пуста или не существует — тест пропускается.
 */
class RealDataBenchmark {

    private static final Path DATA_DIR = Paths.get("C:\\Users\\Gearquicker\\Desktop\\data\\medium");
    private static final int W = 1920;
    private static final int H = 1080;

    private static final String[] ALG_NAMES = {
            "MatrixFilter 1920x1080", "MatrixFilter 800x600",
            "LTTB", "MinMax", "M4", "MinMaxLTTB (x4)"
    };

    // Аккумуляторы средних: [алгоритм][scatter=0/line=1] -> список метрик по файлам
    private final Map<String, List<double[]>> scatterStats = new LinkedHashMap<>();
    private final Map<String, List<double[]>> lineStats = new LinkedHashMap<>();
    private final Map<String, List<Long>> scatterMs = new LinkedHashMap<>();
    private final Map<String, List<Long>> lineMs = new LinkedHashMap<>();
    private final Map<String, List<Integer>> scatterOut = new LinkedHashMap<>();
    private final Map<String, List<Integer>> lineOut = new LinkedHashMap<>();

    {
        for (String name : ALG_NAMES) {
            scatterStats.put(name, new ArrayList<>());
            lineStats.put(name, new ArrayList<>());
            scatterMs.put(name, new ArrayList<>());
            lineMs.put(name, new ArrayList<>());
            scatterOut.put(name, new ArrayList<>());
            lineOut.put(name, new ArrayList<>());
        }
    }

    @Test
    void runOnRealFiles() throws IOException {
        Assumptions.assumeTrue(Files.isDirectory(DATA_DIR),
                "Папка с данными не найдена: " + DATA_DIR.toAbsolutePath());

        List<Path> dataFiles;
        try (Stream<Path> walk = Files.list(DATA_DIR)) {
            dataFiles = walk.sorted().collect(java.util.stream.Collectors.toList());
        }

        Assumptions.assumeFalse(dataFiles.isEmpty(),
                "В папке " + DATA_DIR.toAbsolutePath() + " нет файлов");

        int fileCount = 0;
        for (Path file : dataFiles) {
            if (processFile(file)) fileCount++;
        }

        if (fileCount > 1) {
            printSummary(fileCount);
        }
    }

    private boolean processFile(Path file) throws IOException {
        double[][] raw = readTsv(file);
        int n = raw[0].length;
        if (n < 10) return false;

        double[] times = raw[0];
        double[] values = raw[1];

        double tMin = times[0], tMax = times[0];
        double vMin = values[0], vMax = values[0];
        for (int i = 1; i < n; i++) {
            if (times[i] < tMin) tMin = times[i];
            if (times[i] > tMax) tMax = times[i];
            if (values[i] < vMin) vMin = values[i];
            if (values[i] > vMax) vMax = values[i];
        }

        boolean[] refScatter = PixelRenderer.scatter(times, values, n, W, H, tMin, tMax, vMin, vMax);
        boolean[] refLine = PixelRenderer.line(times, values, n, W, H, tMin, tMax, vMin, vMax);

        int ts = MatrixFilter.downsample(times, values, W, H)[0].length;

        final double fTMin = tMin, fTMax = tMax, fVMin = vMin, fVMax = vMax;

        System.out.printf("%n=== %s (%,d points) ===%n", file.getFileName(), n);

        System.out.println();
        printHeader("SCATTER (2x2 px)");
        runAlg("MatrixFilter 1920x1080", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> MatrixFilter.downsample(times, values, W, H));
        runAlg("MatrixFilter 800x600", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> MatrixFilter.downsample(times, values, 800, 600));
        runAlg("LTTB", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> LTTBFilter.downsample(times, values, ts));
        runAlg("MinMax", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> MinMaxFilter.downsample(times, values, ts));
        runAlg("M4", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> M4Filter.downsample(times, values, ts));
        runAlg("MinMaxLTTB (x4)", refScatter, fTMin, fTMax, fVMin, fVMax, true,
                () -> MinMaxLTTBFilter.downsample(times, values, ts, 4));

        System.out.println();
        printHeader("LINE (1px Bresenham)");
        runAlg("MatrixFilter 1920x1080", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> MatrixFilter.downsample(times, values, W, H));
        runAlg("MatrixFilter 800x600", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> MatrixFilter.downsample(times, values, 800, 600));
        runAlg("LTTB", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> LTTBFilter.downsample(times, values, ts));
        runAlg("MinMax", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> MinMaxFilter.downsample(times, values, ts));
        runAlg("M4", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> M4Filter.downsample(times, values, ts));
        runAlg("MinMaxLTTB (x4)", refLine, fTMin, fTMax, fVMin, fVMax, false,
                () -> MinMaxLTTBFilter.downsample(times, values, ts, 4));

        return true;
    }

    private void printHeader(String mode) {
        System.out.println("  " + mode);
        System.out.println("  Algorithm              |   ms   |  Out pts |  Cover |  Prec  | F1     | Visual");
        System.out.println("  -----------------------+--------+----------+--------+--------+--------+-------");
    }

    private void runAlg(
            String name, boolean[] refBuf,
            double tMin, double tMax, double vMin, double vMax,
            boolean scatter, Supplier<double[][]> filter) {

        long start = System.nanoTime();
        double[][] result = filter.get();
        long elapsed = System.nanoTime() - start;

        int count = result[0].length;

        boolean[] candBuf = scatter
                ? PixelRenderer.scatter(result[0], result[1], count, W, H, tMin, tMax, vMin, vMax)
                : PixelRenderer.line(result[0], result[1], count, W, H, tMin, tMax, vMin, vMax);

        QualityMetrics m = QualityMetrics.compute(refBuf, candBuf, W, H);

        System.out.printf("  %-23s | %5.1f  | %,8d | %5.1f%% | %5.1f%% | %5.1f%% | %5.1f%%%n",
                name, elapsed / 1e6, count,
                m.coverage * 100, m.precision * 100, m.f1 * 100, m.visual * 100);

        // Накапливаем для сводки
        double[] metrics = {m.coverage, m.precision, m.f1, m.visual};
        if (scatter) {
            scatterStats.get(name).add(metrics);
            scatterMs.get(name).add(elapsed);
            scatterOut.get(name).add(count);
        } else {
            lineStats.get(name).add(metrics);
            lineMs.get(name).add(elapsed);
            lineOut.get(name).add(count);
        }
    }

    private void printSummary(int fileCount) {
        System.out.printf("%n%n========== SUMMARY (avg over %d files) ==========%n", fileCount);

        System.out.println();
        printHeader("SCATTER (avg)");
        for (String name : ALG_NAMES) {
            printAvgRow(name, scatterStats.get(name), scatterMs.get(name), scatterOut.get(name));
        }

        System.out.println();
        printHeader("LINE (avg)");
        for (String name : ALG_NAMES) {
            printAvgRow(name, lineStats.get(name), lineMs.get(name), lineOut.get(name));
        }
    }

    private void printAvgRow(String name, List<double[]> stats, List<Long> ms, List<Integer> outs) {
        int n = stats.size();
        if (n == 0) return;

        double avgCov = 0, avgPrec = 0, avgF1 = 0, avgVis = 0;
        long totalMs = 0;
        long totalOut = 0;
        for (int i = 0; i < n; i++) {
            avgCov += stats.get(i)[0];
            avgPrec += stats.get(i)[1];
            avgF1 += stats.get(i)[2];
            avgVis += stats.get(i)[3];
            totalMs += ms.get(i);
            totalOut += outs.get(i);
        }

        System.out.printf("  %-23s | %5.1f  | %,8d | %5.1f%% | %5.1f%% | %5.1f%% | %5.1f%%%n",
                name, totalMs / n / 1e6, (int) (totalOut / n),
                avgCov / n * 100, avgPrec / n * 100, avgF1 / n * 100, avgVis / n * 100);
    }

    private double[][] readTsv(Path file) throws IOException {
        List<Double> times = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                char first = line.charAt(0);
                if (first != '-' && (first < '0' || first > '9')) continue;
                String[] parts = line.split("\t");
                if (parts.length < 2) continue;
                try {
                    times.add(Double.parseDouble(parts[0].trim()));
                    values.add(Double.parseDouble(parts[1].trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        double[] t = times.stream().mapToDouble(Double::doubleValue).toArray();
        double[] v = values.stream().mapToDouble(Double::doubleValue).toArray();
        return new double[][]{t, v};
    }
}
