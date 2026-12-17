package me.micahcode.soloconfiglib.api.gui;

import me.micahcode.soloconfiglib.impl.LibSettings;

/**
 * Eases toward a target based on real time, not frames. Jumps straight there when reduced motion is
 * on.
 */
public final class Anim {
    private double value;
    private long lastNanos = System.nanoTime();

    public Anim(double start) {
        this.value = start;
    }

    /**
     * speed is roughly how often per second the remaining distance shrinks by 2/3 (10 lazy, 20
     * quick, 40 snappy).
     */
    public double approach(double target, double speed) {
        long now = System.nanoTime();
        double seconds = Math.min(0.1, (now - lastNanos) / 1e9);
        lastNanos = now;
        if (LibSettings.reducedMotion()) {
            value = target;
            return value;
        }
        value += (target - value) * (1 - Math.exp(-speed * seconds));
        if (Math.abs(target - value) < 0.002) value = target;
        return value;
    }

    public double value() {
        return value;
    }

    public void set(double value) {
        this.value = value;
        lastNanos = System.nanoTime();
    }
}
