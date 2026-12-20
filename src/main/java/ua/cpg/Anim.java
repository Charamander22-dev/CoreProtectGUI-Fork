package ua.cpg;

import java.util.HashMap;
import java.util.Map;

public final class Anim {
    public static final long SCREEN_FADE_MILLIS = 180L;
    private static final double SCROLL_TIME_CONSTANT = 0.06;
    public static final double HOVER_TIME_CONSTANT = 0.045;

    private Anim() {
    }

    public static boolean enabled() {
        return Config.get().animations;
    }

    private static float clamp01(float t) {
        return Math.max(0.0F, Math.min(1.0F, t));
    }

    public static float easeOutCubic(float t) {
        float f = clamp01(t) - 1.0F;
        return f * f * f + 1.0F;
    }

    public static float easeInCubic(float t) {
        float c = clamp01(t);
        return c * c * c;
    }

    public static float easeInOutCubic(float t) {
        float c = clamp01(t);
        return c < 0.5F ? 4.0F * c * c * c : 1.0F - (float)Math.pow(-2.0F * c + 2.0F, 3.0) / 2.0F;
    }

    public static float fadeIn(long openedAtMillis, long durationMillis) {
        return !enabled() ? 1.0F : easeOutCubic((float)(System.currentTimeMillis() - openedAtMillis) / (float)durationMillis);
    }

    public static float progress(long startedAtMillis, long durationMillis) {
        return !enabled() ? 1.0F : clamp01((float)(System.currentTimeMillis() - startedAtMillis) / (float)durationMillis);
    }

    public static int fadeAlpha(int argb, float fraction) {
        int alpha = Math.round((argb >>> 24 & 0xFF) * clamp01(fraction));
        return alpha << 24 | argb & 16777215;
    }

    public static int mix(int a, int b, float t) {
        float f = clamp01(t);
        int out = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 0xFF;
            int to = b >>> shift & 0xFF;
            out |= Math.round(from + (to - from) * f) << shift;
        }

        return out;
    }

    public static float approach(float current, float target, long elapsedNanos, double timeConstantSeconds) {
        if (!enabled()) {
            return target;
        }

        if (elapsedNanos <= 0L) {
            return current;
        }

        double dt = elapsedNanos / 1.0E9;
        double factor = 1.0 - Math.exp(-dt / timeConstantSeconds);
        float next = (float)(current + (target - current) * factor);
        return Math.abs(target - next) < 0.001F ? target : next;
    }

    public static float approach(float current, float target, long elapsedNanos) {
        return approach(current, target, elapsedNanos, 0.06);
    }

    public static final class Tracker {
        private final Map<Object, Float> values = new HashMap<>();
        private long lastNanos = -1L;
        private long elapsedNanos;

        public void advance() {
            long now = System.nanoTime();
            this.elapsedNanos = this.lastNanos < 0L ? 0L : now - this.lastNanos;
            this.lastNanos = now;
        }

        public float of(Object key, boolean on) {
            return this.of(key, on ? 1.0F : 0.0F, 0.045);
        }

        public float of(Object key, boolean on, double timeConstantSeconds) {
            return this.of(key, on ? 1.0F : 0.0F, timeConstantSeconds);
        }

        public float of(Object key, float target) {
            return this.of(key, target, 0.045);
        }

        public float of(Object key, float target, double timeConstantSeconds) {
            float current = this.values.getOrDefault(key, target);
            float next = Anim.approach(current, target, this.elapsedNanos, timeConstantSeconds);
            this.values.put(key, next);
            return next;
        }

        public float peek(Object key, float fallback) {
            return this.values.getOrDefault(key, fallback);
        }

        public void set(Object key, float value) {
            this.values.put(key, value);
        }

        public void clear() {
            this.values.clear();
        }
    }
}
