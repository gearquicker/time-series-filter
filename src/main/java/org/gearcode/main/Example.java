package org.gearcode.main;

import org.gearcode.tsfilter.*;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Пример использования всех фильтров.
 */
public class Example {

    public static void main(String[] args) {
        // double[][] data = generateSine(1_000_000);
        // double[][] data = loadFromFile(Paths.get("path/to/data.txt"));
        double[][] data = generateSine(1_000_000);

        double[] times = data[0];
        double[] values = data[1];

        System.out.printf("Вход: %,d точек%n%n", times.length);

        // MatrixFilter — двумерная сетка, идеален для scatter
        double[][] matrix = MatrixFilter.downsample(times, values, 1920, 1080);
        System.out.printf("MatrixFilter 1920x1080       : %,d точек%n", matrix[0].length);

        // LTTB — сохраняет силуэт линии
        double[][] lttb = LTTBFilter.downsample(times, values, 5000);
        System.out.printf("LTTB (target=5000)           : %,d точек%n", lttb[0].length);

        // MinMax — сохраняет пики и провалы
        double[][] minmax = MinMaxFilter.downsample(times, values, 5000);
        System.out.printf("MinMax (target=5000)         : %,d точек%n", minmax[0].length);

        // M4 — first/last/min/max, pixel-perfect для line chart
        double[][] m4 = M4Filter.downsample(times, values, 5000);
        System.out.printf("M4 (target=5000)             : %,d точек%n", m4[0].length);

        // MinMaxLTTB — гибрид, MinMax фиксирует экстремумы, LTTB сглаживает
        double[][] mmlttb = MinMaxLTTBFilter.downsample(times, values, 5000, 4);
        System.out.printf("MinMaxLTTB (target=5000, x4) : %,d точек%n", mmlttb[0].length);
    }

    /** Зашумлённая синусоида: 10 периодов, гауссов шум 5%. */
    static double[][] generateSine(int n) {
        double[] times = new double[n];
        double[] values = new double[n];
        Random rng = new Random(42);
        for (int i = 0; i < n; i++) {
            times[i] = (double) i / n;
            values[i] = Math.sin(2 * Math.PI * 10 * times[i]) + rng.nextGaussian() * 0.05;
        }
        return new double[][]{times, values};
    }

    /** Чтение из файла: две колонки через табуляцию, заголовки пропускаются. */
    static double[][] loadFromFile(Path path) {
        List<Double> times = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                char first = line.charAt(0);
                if (first != '-' && (first < '0' || first > '9')) continue;
                String[] parts = line.split("\t");
                if (parts.length < 2) continue;
                times.add(Double.parseDouble(parts[0].trim()));
                values.add(Double.parseDouble(parts[1].trim()));
            }
        } catch (IOException e) {
            throw new RuntimeException("Не удалось прочитать файл: " + path, e);
        }
        return new double[][]{
                times.stream().mapToDouble(Double::doubleValue).toArray(),
                values.stream().mapToDouble(Double::doubleValue).toArray()
        };
    }
}
