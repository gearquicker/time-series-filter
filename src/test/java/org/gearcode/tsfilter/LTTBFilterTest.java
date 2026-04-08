package org.gearcode.tsfilter;

import org.gearcode.tsfilter.gen.SyntheticData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class LTTBFilterTest {

    private static final int TARGET = 500;

    // --- Контракт выхода ---

    @Test
    void outputIsSubsetOfInput() {
        SyntheticData data = SyntheticData.sparseWithGaps(20_000, 0.3, 11L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertAllFromInput(data.times, data.values, r);
    }

    @Test
    void outputSizeMatchesTarget() {
        SyntheticData data = SyntheticData.sine(50_000, 3, 1L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertEquals(TARGET, r[0].length);
    }

    @Test
    void outputPreservesChronologicalOrder() {
        SyntheticData data = SyntheticData.sine(10_000, 5, 42L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertInputOrderPreserved(data.times, r[0]);
    }

    @Test
    void preservesFirstAndLast() {
        SyntheticData data = SyntheticData.randomWalk(10_000, 7L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertEquals(data.times[0], r[0][0]);
        assertEquals(data.values[0], r[1][0]);
        assertEquals(data.times[data.times.length - 1], r[0][r[0].length - 1]);
        assertEquals(data.values[data.values.length - 1], r[1][r[1].length - 1]);
    }

    // --- Граничные случаи ---

    @Test
    void emptyInput() {
        double[][] r = LTTBFilter.downsample(new double[0], new double[0], TARGET);
        assertEquals(0, r[0].length);
    }

    @Test
    void singlePoint() {
        double[][] r = LTTBFilter.downsample(new double[]{1.0}, new double[]{2.0}, TARGET);
        assertEquals(1, r[0].length);
        assertEquals(1.0, r[0][0]);
        assertEquals(2.0, r[1][0]);
    }

    @Test
    void inputSmallerThanTarget() {
        double[] t = {1, 2, 3}, v = {4, 5, 6};
        double[][] r = LTTBFilter.downsample(t, v, 100);
        assertEquals(3, r[0].length);
    }

    // --- Вырожденные данные ---

    @Test
    void constantValue() {
        double[] t = new double[1000], v = new double[1000];
        for (int i = 0; i < 1000; i++) { t[i] = i; v[i] = 42.0; }
        double[][] r = LTTBFilter.downsample(t, v, 100);
        assertEquals(100, r[0].length);
    }

    @Test
    void constantTime() {
        double[] t = new double[1000], v = new double[1000];
        for (int i = 0; i < 1000; i++) { t[i] = 0; v[i] = i; }
        double[][] r = LTTBFilter.downsample(t, v, 100);
        assertEquals(100, r[0].length);
    }

    @Test
    void twoUniqueValues() {
        double[] t = {0, 1, 2, 3}, v = {10, 20, 10, 20};
        double[][] r = LTTBFilter.downsample(t, v, 3);
        assertEquals(3, r[0].length);
    }

    // --- Детерминированность ---

    @Test
    void deterministicOutput() {
        SyntheticData data = SyntheticData.sine(10_000, 5, 42L);
        double[][] r1 = LTTBFilter.downsample(data.times, data.values, TARGET);
        double[][] r2 = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertArrayEquals(r1[0], r2[0]);
        assertArrayEquals(r1[1], r2[1]);
    }

    // --- Масштабирование ---

    @ParameterizedTest
    @ValueSource(ints = {1_000, 10_000, 100_000})
    void contractHoldsAtDifferentInputSizes(int n) {
        SyntheticData data = SyntheticData.randomWalk(n, 77L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, TARGET);
        assertEquals(Math.min(TARGET, n), r[0].length);
        assertAllFromInput(data.times, data.values, r);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 100, 1_000, 5_000})
    void contractHoldsAtDifferentTargets(int target) {
        SyntheticData data = SyntheticData.sine(50_000, 3, 1L);
        double[][] r = LTTBFilter.downsample(data.times, data.values, target);
        assertEquals(target, r[0].length);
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
