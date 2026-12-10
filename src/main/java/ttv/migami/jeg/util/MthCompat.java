package ttv.migami.jeg.util;

/**
 * The {@code Mth.clamp} overloads that Minecraft 26.4 removed, with their exact 26.3 behavior.
 * Unlike {@link Math#clamp}, these never throw when {@code min > max}.
 */
public final class MthCompat {
    private MthCompat() {}

    public static int clamp(int value, int min, int max) {
        return Math.min(Math.max(value, min), max);
    }

    public static long clamp(long value, long min, long max) {
        return Math.min(Math.max(value, min), max);
    }

    public static float clamp(float value, float min, float max) {
        return value < min ? min : Math.min(value, max);
    }

    public static double clamp(double value, double min, double max) {
        return value < min ? min : Math.min(value, max);
    }
}
