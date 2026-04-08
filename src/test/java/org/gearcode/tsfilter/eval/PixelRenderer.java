package org.gearcode.tsfilter.eval;

public final class PixelRenderer {

    private PixelRenderer() {}

    public static boolean[] scatter(
            double[] times, double[] values, int count,
            int width, int height,
            double tMin, double tMax, double vMin, double vMax) {

        boolean[] buf = new boolean[width * height];
        double tRange = Math.max(tMax - tMin, 1e-15);
        double vRange = Math.max(vMax - vMin, 1e-15);

        for (int i = 0; i < count; i++) {
            int px = (int) Math.min(width - 1, (times[i] - tMin) / tRange * (width - 1));
            int py = (int) Math.min(height - 1, (values[i] - vMin) / vRange * (height - 1));
            for (int dy = 0; dy <= 1; dy++) {
                for (int dx = 0; dx <= 1; dx++) {
                    int x = Math.min(px + dx, width - 1);
                    int y = Math.min(py + dy, height - 1);
                    buf[y * width + x] = true;
                }
            }
        }
        return buf;
    }

    public static boolean[] line(
            double[] times, double[] values, int count,
            int width, int height,
            double tMin, double tMax, double vMin, double vMax) {

        boolean[] buf = new boolean[width * height];
        if (count == 0) return buf;

        double tRange = Math.max(tMax - tMin, 1e-15);
        double vRange = Math.max(vMax - vMin, 1e-15);

        int prevPx = toPixelX(times[0], tMin, tRange, width);
        int prevPy = toPixelY(values[0], vMin, vRange, height);
        buf[prevPy * width + prevPx] = true;

        for (int i = 1; i < count; i++) {
            int px = toPixelX(times[i], tMin, tRange, width);
            int py = toPixelY(values[i], vMin, vRange, height);
            drawLine(buf, width, height, prevPx, prevPy, px, py);
            prevPx = px;
            prevPy = py;
        }
        return buf;
    }

    private static int toPixelX(double t, double tMin, double tRange, int width) {
        return (int) Math.min(width - 1, (t - tMin) / tRange * (width - 1));
    }

    private static int toPixelY(double v, double vMin, double vRange, int height) {
        return (int) Math.min(height - 1, (v - vMin) / vRange * (height - 1));
    }

    private static void drawLine(boolean[] buf, int w, int h, int x0, int y0, int x1, int y1) {
        int dx = Math.abs(x1 - x0);
        int dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1;
        int sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            if (x0 >= 0 && x0 < w && y0 >= 0 && y0 < h) {
                buf[y0 * w + x0] = true;
            }
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }
}
