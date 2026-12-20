package ua.cpg;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ActionColours {
    public static final List<String> KNOWN = List.of(
        "placed",
        "broke",
        "added",
        "removed",
        "dropped",
        "picked up",
        "deposited",
        "withdrew",
        "clicked",
        "used",
        "opened",
        "killed",
        "spawned",
        "sheared",
        "leashed",
        "unleashed",
        "threw",
        "shot",
        "logged in",
        "logged out",
        "filled",
        "emptied"
    );
    public static final Map<String, String> DEFAULTS = Collections.unmodifiableMap(new LinkedHashMap<String, String>() {
        {
            this.put("placed", "#63B8E8");
            this.put("broke", "#E8A33D");
            this.put("added", "#74D680");
            this.put("removed", "#E08585");
            this.put("dropped", "#E8C15C");
            this.put("picked up", "#9BD6A0");
            this.put("deposited", "#5FBF8A");
            this.put("withdrew", "#D97A7A");
            this.put("clicked", "#B49BE0");
            this.put("used", "#9AA7B8");
            this.put("opened", "#8FB8E8");
            this.put("killed", "#E05C5C");
            this.put("spawned", "#C98FE0");
            this.put("sheared", "#E0C08F");
            this.put("leashed", "#8FE0C0");
            this.put("unleashed", "#8FC0E0");
            this.put("threw", "#D6C05C");
            this.put("shot", "#D68F5C");
            this.put("logged in", "#7FD6C4");
            this.put("logged out", "#7F93D6");
            this.put("filled", "#6FC7D6");
            this.put("emptied", "#D6976F");
        }
    });
    private static final int FALLBACK_ADDED = -9120128;
    private static final int FALLBACK_REMOVED = -2062971;
    public static final List<Integer> PRESETS = List.of(
        14703708, 15237965, 15253852, 13162076, 7657088, 6274954, 7325654, 6535400, 8360918, 11836384, 14061526, 14712744, 16777215, 12568529, 9081760, 3817544
    );

    private ActionColours() {
    }

    public static int defaultOf(String action) {
        Integer parsed = parse(DEFAULTS.get(action));
        return parsed == null ? -9120128 : 0xFF000000 | parsed;
    }

    public static int of(String action, boolean added) {
        String hex = Config.get().actionColours.get(action == null ? "" : action.toLowerCase(Locale.ROOT));
        Integer parsed = parse(hex);
        if (parsed != null) {
            return 0xFF000000 | parsed;
        } else {
            return added ? -9120128 : -2062971;
        }
    }

    public static int of(LogEntry entry) {
        return of(entry.verb(), entry.added());
    }

    public static Integer parse(String hex) {
        if (hex == null) {
            return null;
        }

        String text = hex.strip();
        if (text.startsWith("#")) {
            text = text.substring(1);
        }

        if (text.length() != 6) {
            return null;
        }

        try {
            return Integer.parseInt(text, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int hsvToRgb(float h, float s, float v) {
        int sector = (int)Math.floor(h * 6.0F) % 6;
        float f = h * 6.0F - (float)Math.floor(h * 6.0F);
        float p = v * (1.0F - s);
        float q = v * (1.0F - f * s);
        float t = v * (1.0F - (1.0F - f) * s);
        float r;
        float g;
        float b;
        switch (sector) {
            case 0:
                r = v;
                g = t;
                b = p;
                break;
            case 1:
                r = q;
                g = v;
                b = p;
                break;
            case 2:
                r = p;
                g = v;
                b = t;
                break;
            case 3:
                r = p;
                g = q;
                b = v;
                break;
            case 4:
                r = t;
                g = p;
                b = v;
                break;
            default:
                r = v;
                g = p;
                b = q;
        }

        return Math.round(r * 255.0F) << 16 | Math.round(g * 255.0F) << 8 | Math.round(b * 255.0F);
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", rgb & 16777215);
    }

    public static void set(String action, int rgb) {
        Config.get().actionColours.put(action, toHex(rgb));
        Config.get().save();
    }

    public static void restoreDefault(String action) {
        String hex = DEFAULTS.get(action);
        if (hex != null) {
            Config.get().actionColours.put(action, hex);
            Config.get().save();
        }
    }

    public static void restoreAllDefaults() {
        Config.get().actionColours = new LinkedHashMap<>(DEFAULTS);
        Config.get().save();
    }

    public static List<String> configured() {
        List<String> all = new ArrayList<>(KNOWN);

        for (String key : Config.get().actionColours.keySet()) {
            if (!all.contains(key)) {
                all.add(key);
            }
        }

        return all;
    }
}
