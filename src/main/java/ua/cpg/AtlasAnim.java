package ua.cpg;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.client.gui.screens.Screen;

final class AtlasAnim {
    private static final Map<Object, Long> OPENED = new WeakHashMap<>();
    private static final Map<Object, Boolean> BOOKS = new WeakHashMap<>();
    static final long OPEN_HOLD = 180L;
    static final long OPEN_SWING = 620L;
    static final long WRITE_MILLIS = 420L;
    static final long SETTLE_MILLIS = 260L;
    static final float SETTLE_PER_PIXEL = 1.4F;
    static final long CONTROLS_AT = 260L;
    private static final Map<Object, Integer> SEEDS = new WeakHashMap<>();
    private static final Random RANDOM = new Random();
    private static final long REVEAL_STALE_MILLIS = 250L;
    static Object revealWindow;
    static int revealY = Integer.MAX_VALUE;
    static long revealAt;

    private AtlasAnim() {
    }

    static float scale() {
        return switch (Math.max(0, Math.min(2, Config.get().atlasAnimSpeed))) {
            case 0 -> 2.4F;
            case 1 -> 1.6F;
            default -> 1.0F;
        };
    }

    static long scaled(long millis) {
        return Math.round((float)millis * scale());
    }

    static long elapsed(Object window) {
        long now = System.currentTimeMillis();
        Long opened = OPENED.get(window);
        if (opened == null) {
            OPENED.put(window, now);
            return 0L;
        } else {
            return now - opened;
        }
    }

    static int seed(Object window) {
        return window == null ? 0 : SEEDS.computeIfAbsent(window, key -> RANDOM.nextInt(1048576));
    }

    static boolean ready(int x, int y) {
        if (!on()) {
            return true;
        } else {
            Screen window = Mc.screen();
            if (window == null) {
                return true;
            } else if (BOOKS.containsKey(window) && swing(window) < 1.0F) {
                return false;
            } else {
                return settle(x, y) < 1.0F ? false : window != revealWindow || y < revealY || System.currentTimeMillis() - revealAt > 250L;
            }
        }
    }

    static void book(Object window) {
        BOOKS.put(window, Boolean.TRUE);
    }

    static long landedAt(Object window) {
        return BOOKS.containsKey(window) && Config.get().atlasAnimBook ? scaled(800L) : 0L;
    }

    static boolean on() {
        return Anim.enabled() && Theme.now().textured();
    }

    static boolean turnsPages() {
        return on() && Config.get().atlasAnimPageTurn;
    }

    static boolean writesRows() {
        return on() && Config.get().atlasAnimRows;
    }

    static float progress(Object window, long delay, long duration) {
        return eased(window, delay, duration, Config.get().atlasAnimInk);
    }

    private static float eased(Object window, long delay, long duration, boolean wanted) {
        if (!on()) {
            return 1.0F;
        }

        if (!wanted) {
            return open(window);
        }

        float t = linear(window, delay, duration);
        return t >= 1.0F ? 1.0F : Anim.easeOutCubic(t);
    }

    static float steady(Object window, long delay, long duration) {
        return steady(window, delay, duration, Config.get().atlasAnimInk);
    }

    static float steady(Object window, long delay, long duration, boolean wanted) {
        if (!on()) {
            return 1.0F;
        } else {
            return !wanted ? open(window) : linear(window, delay, duration);
        }
    }

    private static float open(Object window) {
        return elapsed(window) >= landedAt(window) ? 1.0F : 0.0F;
    }

    private static float linear(Object window, long delay, long duration) {
        float t = (float)(elapsed(window) - landedAt(window) - scaled(delay)) / (float)Math.max(1L, scaled(duration));
        return t <= 0.0F ? 0.0F : Math.min(1.0F, t);
    }

    static float swing(Object window) {
        if (on() && Config.get().atlasAnimBook) {
            float t = (float)(elapsed(window) - scaled(180L)) / (float)scaled(620L);
            if (t <= 0.0F) {
                return 0.0F;
            } else {
                return t >= 1.0F ? 1.0F : t * t * (3.0F - 2.0F * t);
            }
        } else {
            return 1.0F;
        }
    }

    static float settle(int x, int y) {
        if (!on()) {
            return 1.0F;
        }

        Screen window = Mc.screen();
        if (window == null) {
            return 1.0F;
        }

        long delay = 260L + Math.round(y * 1.4F + x * 0.15F);
        return eased(window, delay, 260L, Config.get().atlasAnimControls);
    }
}
