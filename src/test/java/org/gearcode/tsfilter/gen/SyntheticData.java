package org.gearcode.tsfilter.gen;

import java.util.Random;

public final class SyntheticData {

    public final double[] times;
    public final double[] values;

    public SyntheticData(double[] times, double[] values) {
        this.times = times;
        this.values = values;
    }

    public static SyntheticData sine(int n, double frequency, long seed) {
        Random rng = new Random(seed);
        double[] t = new double[n];
        double[] v = new double[n];
        for (int i = 0; i < n; i++) {
            t[i] = (double) i / n;
            v[i] = Math.sin(2 * Math.PI * frequency * t[i]) + rng.nextGaussian() * 0.05;
        }
        return new SyntheticData(t, v);
    }

    public static SyntheticData randomWalk(int n, long seed) {
        Random rng = new Random(seed);
        double[] t = new double[n];
        double[] v = new double[n];
        v[0] = 0;
        t[0] = 0;
        for (int i = 1; i < n; i++) {
            t[i] = (double) i / n;
            v[i] = v[i - 1] + rng.nextGaussian() * 0.1;
        }
        return new SyntheticData(t, v);
    }

    public static SyntheticData stepWithNoise(int n, int steps, long seed) {
        Random rng = new Random(seed);
        double[] t = new double[n];
        double[] v = new double[n];
        int segmentLen = n / steps;
        double level = 0;
        for (int i = 0; i < n; i++) {
            if (i > 0 && i % segmentLen == 0) {
                level += rng.nextGaussian() * 5;
            }
            t[i] = (double) i / n;
            v[i] = level + rng.nextGaussian() * 0.3;
        }
        return new SyntheticData(t, v);
    }

    public static SyntheticData sparseWithGaps(int n, double gapFraction, long seed) {
        Random rng = new Random(seed);
        int total = (int) (n / (1.0 - gapFraction));
        double[] tmpT = new double[total];
        double[] tmpV = new double[total];
        int count = 0;
        double cursor = 0;
        for (int i = 0; i < total && count < n; i++) {
            cursor += 1.0 + rng.nextDouble() * 10;
            if (rng.nextDouble() < gapFraction) continue;
            tmpT[count] = cursor;
            tmpV[count] = Math.sin(cursor * 0.01) + rng.nextGaussian() * 0.5;
            count++;
        }
        double[] t = new double[count];
        double[] v = new double[count];
        System.arraycopy(tmpT, 0, t, 0, count);
        System.arraycopy(tmpV, 0, v, 0, count);
        return new SyntheticData(t, v);
    }

    public static SyntheticData uniform(int n, long seed) {
        Random rng = new Random(seed);
        double[] t = new double[n];
        double[] v = new double[n];
        for (int i = 0; i < n; i++) {
            t[i] = (double) i / n;
            v[i] = rng.nextDouble() * 100;
        }
        return new SyntheticData(t, v);
    }
}
