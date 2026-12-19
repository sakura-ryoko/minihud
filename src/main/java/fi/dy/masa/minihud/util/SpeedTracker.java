package fi.dy.masa.minihud.util;

import java.lang.ref.WeakReference;
import java.util.Objects;
import javax.annotation.Nullable;

/**
 * Rolling client-tick speed tracker using "mean-of-instant" averaging:
 * - Scalar speed: mean of per-tick 3D magnitudes (path length / N)
 * - Horizontal speed: mean of per-tick XZ magnitudes (XZ path length / N)
 * - Vertical & per-axis speeds: mean of signed per-tick deltas (net displacement / N)
 */
public final class SpeedTracker
{
    public static final int MIN_WINDOW = 2;
    public static final int MAX_WINDOW = 100;
    public static final double DISCONTINUITY_SQ = 100.0 * 100.0;

    private final double[] dxRing = new double[MAX_WINDOW];
    private final double[] dyRing = new double[MAX_WINDOW];
    private final double[] dzRing = new double[MAX_WINDOW];

    private int head;
    private int count;

    private boolean hasLast;
    private double lastX;
    private double lastY;
    private double lastZ;
    private WeakReference<Object> lastEntityRef;
    private Object lastDimensionKey;

    // Cached snapshot for the last requested window size (invalidated on sample or clear)
    private boolean cacheValid;
    private int cachedWindow;
    private double cachedSpeedBpt;
    private double cachedHorizontalBpt;
    private double cachedDxBpt;
    private double cachedDyBpt;
    private double cachedDzBpt;

    public void clear()
    {
        this.head = 0;
        this.count = 0;
        this.hasLast = false;
        this.lastX = 0.0;
        this.lastY = 0.0;
        this.lastZ = 0.0;
        this.lastEntityRef = null;
        this.lastDimensionKey = null;
        this.invalidateCache();
    }

    public void sample(Object entityToken, @Nullable Object dimensionKey, double x, double y, double z)
    {
        boolean contextChanged = !this.hasLast
                || this.lastEntityRef == null
                || this.lastEntityRef.get() != entityToken
                || !Objects.equals(dimensionKey, this.lastDimensionKey);

        if (!contextChanged)
        {
            double stepDx = x - this.lastX;
            double stepDy = y - this.lastY;
            double stepDz = z - this.lastZ;

            if (stepDx * stepDx + stepDy * stepDy + stepDz * stepDz > DISCONTINUITY_SQ)
            {
                contextChanged = true;
            }
        }

        if (contextChanged)
        {
            this.head = 0;
            this.count = 0;
            this.hasLast = true;
            this.lastX = x;
            this.lastY = y;
            this.lastZ = z;
            this.lastEntityRef = new WeakReference<>(entityToken);
            this.lastDimensionKey = dimensionKey;
            this.invalidateCache();
            return;
        }

        this.dxRing[this.head] = x - this.lastX;
        this.dyRing[this.head] = y - this.lastY;
        this.dzRing[this.head] = z - this.lastZ;
        this.head = (this.head + 1) % MAX_WINDOW;

        if (this.count < MAX_WINDOW)
        {
            this.count++;
        }

        this.lastX = x;
        this.lastY = y;
        this.lastZ = z;
        this.invalidateCache();
    }

    public int getSampledDeltaCount()
    {
        return this.count;
    }

    public double getAverageSpeedBpt(int windowTicks)
    {
        this.ensureComputed(windowTicks);
        return this.cachedSpeedBpt;
    }

    public double getAverageHorizontalSpeedBpt(int windowTicks)
    {
        this.ensureComputed(windowTicks);
        return this.cachedHorizontalBpt;
    }

    public double getAverageDeltaX(int windowTicks)
    {
        this.ensureComputed(windowTicks);
        return this.cachedDxBpt;
    }

    public double getAverageDeltaY(int windowTicks)
    {
        this.ensureComputed(windowTicks);
        return this.cachedDyBpt;
    }

    public double getAverageDeltaZ(int windowTicks)
    {
        this.ensureComputed(windowTicks);
        return this.cachedDzBpt;
    }

    public static int clampWindow(int windowTicks)
    {
        if (windowTicks < MIN_WINDOW)
        {
            return MIN_WINDOW;
        }
        if (windowTicks > MAX_WINDOW)
        {
            return MAX_WINDOW;
        }
        return windowTicks;
    }

    private void invalidateCache()
    {
        this.cacheValid = false;
    }

    private void ensureComputed(int windowTicks)
    {
        int clamped = clampWindow(windowTicks);

        if (this.cacheValid && this.cachedWindow == clamped)
        {
            return;
        }

        this.cachedWindow = clamped;
        this.cacheValid = true;

        int n = Math.min(clamped, this.count);

        if (n <= 0)
        {
            this.cachedSpeedBpt = 0.0;
            this.cachedHorizontalBpt = 0.0;
            this.cachedDxBpt = 0.0;
            this.cachedDyBpt = 0.0;
            this.cachedDzBpt = 0.0;
            return;
        }

        double sumSpeed = 0.0;
        double sumHoriz = 0.0;
        double sumDx = 0.0;
        double sumDy = 0.0;
        double sumDz = 0.0;

        for (int i = 0; i < n; i++)
        {
            int idx = (this.head - 1 - i + MAX_WINDOW) % MAX_WINDOW;
            double dx = this.dxRing[idx];
            double dy = this.dyRing[idx];
            double dz = this.dzRing[idx];

            sumSpeed += Math.sqrt(dx * dx + dy * dy + dz * dz);
            sumHoriz += Math.sqrt(dx * dx + dz * dz);
            sumDx += dx;
            sumDy += dy;
            sumDz += dz;
        }

        this.cachedSpeedBpt = sumSpeed / n;
        this.cachedHorizontalBpt = sumHoriz / n;
        this.cachedDxBpt = sumDx / n;
        this.cachedDyBpt = sumDy / n;
        this.cachedDzBpt = sumDz / n;
    }
}
