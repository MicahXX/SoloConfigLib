package me.micahcode.soloconfiglib.api.gui;

public final class Colors {
    private Colors() {
    }

    public static int fade(int color, double factor) {
        int alpha = (int) Math.round((color >>> 24) * Math.clamp(factor, 0, 1));
        return alpha << 24 | (color & 0xFFFFFF);
    }

    public static int mix(int a, int b, double t) {
        double f = Math.clamp(t, 0, 1);
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int ca = a >>> shift & 0xFF;
            int cb = b >>> shift & 0xFF;
            result |= (int) Math.round(ca + (cb - ca) * f) << shift;
        }
        return result;
    }

    public static int darken(int color, double amount) {
        return mix(color, color & 0xFF000000, amount);
    }

    public static int lighten(int color, double amount) {
        return mix(color, color | 0x00FFFFFF, amount);
    }

    public static double luminance(int rgb) {
        return 0.299 * (rgb >> 16 & 0xFF) + 0.587 * (rgb >> 8 & 0xFF) + 0.114 * (rgb & 0xFF);
    }

    public static int textOn(int rgb) {
        return luminance(rgb) > 150 ? 0xFF1A1A1A : 0xFFFFFFFF;
    }

    public static double easeOut(double t) {
        double x = Math.clamp(t, 0, 1);
        return 1 - Math.pow(1 - x, 3);
    }

    public static double easeInOut(double t) {
        double x = Math.clamp(t, 0, 1);
        return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
    }
}
