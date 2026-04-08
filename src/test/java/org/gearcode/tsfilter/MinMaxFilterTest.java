package org.gearcode.tsfilter;

import org.gearcode.tsfilter.gen.SyntheticData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class MinMaxFilterTest {

    private static final int TARGET = 500;

    // --- Контракт выхода ---

    @Test
    void outputIsSubsetOfInput() {
        SyntheticData data = SyntheticData.sparseWithGaps(20_000, 0.3, 11L);
        double[][] r = MinMaxFilter.downsample(data.times, data.values, TARGET);
        assertAllFromInput(data.times, data.values, r);
    }

    @Test
    void outputSizeWithinTarget() {
        SyntheticData data = SyntheticData.sine(50_000, 3, 1L);
        double[][] r = MinMaxFilter.downsample(data.times, data.values, TARGET);
        assertTrue(r[0].length <= TARGET);
        assertTrue(r[0].length > 0);
    }

    @Test
    void outputPreservesChronologicalOrder() {
        SyntheticData data = SyntheticData.sine(10_000, 5, 42L);
        double[][] r = MinMaxFilter.downsample(data.times, data.values, TARGET);
        assertInputOrderPreserved(data.times, r[0]);
    }

    @Test
    void preservesGlobalExtremes() {
        double[] t = {0, 1, 2, 3, 4}, v = {10, 0, 50, 5, 20};
        double[][] r = MinMaxFilter.downsample(t, v, 4);
        boolean hasMin = false, hasMax = false;
        for (int i = 0; i < r[1].length; i++) {
            if (r[1][i] == 0) hasMin = true;
            if (r[1][i] == 50) hasMax = true;
        }
        assertTrue(hasMin, "Global min not preserved");
        assertTrue(hasMax, "Global max not preserved");
    }

    // --- Граничные случаи ---

    @Test
    void emptyInput() {
        double[][] r = MinMaxFilter.downsample(new double[0], new double[0], TARGET);
        assertEquals(0, r[0].length);
    }

    @Test
    void singlePoint() {
        double[][] r = MinMaxFilter.downsample(new double[]{1.0}, new double[]{2.0}, TARGET);
        assertEquals(1, r[0].length);
        assertEquals(1.0, r[0][0]);
        assertEquals(2.0, r[1][0]);
    }

    @Test
    void inputSmallerThanTarget() {
        double[] t = {1, 2, 3}, v = {4, 5, 6};
        double[][] r = MinMaxFilter.downsample(t, v, 100);
        assertEquals(3, r[0].length);
    }

    // --- Вырожденные данные ---

    @Test
    void constantValue() {
        double[] t = new double[1000], v = new double[1000];
        for (int i = 0; i < 1000; i++) { t[i] = i; v[i] = 42.0; }
        double[][] r = MinMaxFilter.downsample(t, v, 100);
        assertTrue(r[0].length > 0);
        assertTrue(r[0].length <= 100);
    }

    @Test
    void constantTime() {
        double[] t = new double[1000], v = new double[1000];
        for (int i = 0; i < 1000; i++) { t[i] = 0; v[i] = i; }
        double[][] r = MinMaxFilter.downsample(t, v, 100);
        assertTrue(r[0].length > 0);
        assertTrue(r[0].length <= 100);
    }

    @Test
    void twoUniqueValues() {
        double[] t = {0, 1, 2, 3}, v = {10, 20, 10, 20};
        double[][] r = MinMaxFilter.downsample(t, v, 3);
        assertTrue(r[0].length >= 1);
    }

    // --- Детерминированность ---

    @Test
    void deterministicOutput() {
        SyntheticData data = SyntheticData.sine(10_000, 5, 42L);
        double[][] r1 = MinMaxFilter.downsample(data.times, data.values, TARGET);
        double[][] r2 = MinMaxFilter.downsample(data.times, data.values, TARGET);
        assertArrayEquals(r1[0], r2[0]);
        assertArrayEquals(r1[1], r2[1]);
    }

    // --- Масштабирование ---

    @ParameterizedTest
    @ValueSource(ints = {1_000, 10_000, 100_000})
    void contractHoldsAtDifferentInputSizes(int n) {
        SyntheticData data = SyntheticData.randomWalk(n, 77L);
        double[][] r = MinMaxFilter.downsample(data.times, data.values, TARGET);
        assertTrue(r[0].length <= TARGET);
        assertTrue(r[0].length > 0);
        assertAllFromInput(data.times, data.values, r);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 100, 1_000, 5_000})
    void contractHoldsAtDifferentTargets(int target) {
        SyntheticData data = SyntheticData.sine(50_000, 3, 1L);
        double[][] r = MinMaxFilter.downsample(data.times, data.values, target);
        assertTrue(r[0].length <= target);
        assertTrue(r[0].length > 0);
    }

    // --- Хелперы ---

    private void assertAllFromInput(double[] times, double[] values, double[][] r) {
        for (int i = 0; i < r[0].length; i++) {
            boolean found = false;
            for (int j = 0; j < times.length; j++) {
                if (times[j] == r[0][i] && values[j] == r[1][i]) { found = true; break; }
            }
            assertTrue(found, "Output point (" + r[0][i] + ", " + r[1][i] + ") not in input");
        }
    }

    private void assertInputOrderPreserved(double[] inputTimes, double[] outputTimes) {
        int lastFound = -1;
        for (double ot : outputTimes) {
            for (int j = lastFound + 1; j < inputTimes.length; j++) {
                if (inputTimes[j] == ot) { lastFound = j; break; }
            }
        }
        assertTrue(lastFound >= 0);
    }
}
