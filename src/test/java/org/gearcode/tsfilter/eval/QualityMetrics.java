package org.gearcode.tsfilter.eval;

public final class QualityMetrics {

    public final double coverage;
    public final double precision;
    public final double f1;
    public final double visual;

    private QualityMetrics(double coverage, double precision, double f1, double visual) {
        this.coverage = coverage;
        this.precision = precision;
        this.f1 = f1;
        this.visual = visual;
    }

    public static QualityMetrics compute(boolean[] reference, boolean[] candidate, int width, int height) {
        int refCount = 0;
        int candCount = 0;
        int strictHit = 0;
        int refCoveredStrict = 0;

        for (int i = 0; i < reference.length; i++) {
            if (reference[i]) refCount++;
            if (candidate[i]) candCount++;
            if (reference[i] && candidate[i]) {
                strictHit++;
                refCoveredStrict++;
            }
        }

        double coverage = refCount == 0 ? 1.0 : (double) refCoveredStrict / refCount;
        double precision = candCount == 0 ? 1.0 : (double) strictHit / candCount;
        double f1 = harmonicMean(coverage, precision);

        int refCoveredFuzzy = 0;
        int candMatchedFuzzy = 0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int idx = y * width + x;
                if (reference[idx] && hasNeighbor(candidate, width, height, x, y)) {
                    refCoveredFuzzy++;
                }
                if (candidate[idx] && hasNeighbor(reference, width, height, x, y)) {
                    candMatchedFuzzy++;
                }
            }
        }

        double vCoverage = refCount == 0 ? 1.0 : (double) refCoveredFuzzy / refCount;
        double vPrecision = candCount == 0 ? 1.0 : (double) candMatchedFuzzy / candCount;
        double visual = harmonicMean(vCoverage, vPrecision);

        return new QualityMetrics(coverage, precision, f1, visual);
    }

    private static boolean hasNeighbor(boolean[] buf, int w, int h, int cx, int cy) {
        for (int dy = -1; dy <= 1; dy++) {
            int y = cy + dy;
            if (y < 0 || y >= h) continue;
            for (int dx = -1; dx <= 1; dx++) {
                int x = cx + dx;
                if (x < 0 || x >= w) continue;
                if (buf[y * w + x]) return true;
            }
        }
        return false;
    }

    private static double harmonicMean(double a, double b) {
        if (a + b == 0) return 0;
        return 2.0 * a * b / (a + b);
    }

    @Override
    public String toString() {
        return String.format("Cover=%.1f%% Prec=%.1f%% F1=%.1f%% Visual=%.1f%%",
                coverage * 100, precision * 100, f1 * 100, visual * 100);
    }
}
