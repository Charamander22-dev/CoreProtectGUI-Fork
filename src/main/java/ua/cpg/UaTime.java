package ua.cpg;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class UaTime {
    private static final Map<String, UaTime.Unit> WORDS = new LinkedHashMap<>();
    private static final Pattern TOKEN = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*([a-zа-яіїєґ]+)");
    private static final Pattern COMPACT = Pattern.compile("(\\d+(?:\\.\\d+)?[wdhms])+(?:-(\\d+(?:\\.\\d+)?[wdhms])+)?");

    private UaTime() {
    }

    private static void put(UaTime.Unit unit, String... words) {
        for (String word : words) {
            WORDS.put(word, unit);
        }
    }

    public static long toSeconds(String text) {
        if (text != null && !text.isBlank()) {
            String lower = text.toLowerCase(Locale.ROOT).strip();
            long total = 0L;
            boolean matchedAny = false;
            Matcher matcher = TOKEN.matcher(lower);

            while (matcher.find()) {
                UaTime.Unit unit = WORDS.get(matcher.group(2));
                if (unit != null) {
                    double amount = Double.parseDouble(matcher.group(1).replace(',', '.'));
                    total += Math.round(amount * unit.seconds);
                    matchedAny = true;
                }
            }

            if (matchedAny) {
                return total;
            }

            UaTime.Unit bare = WORDS.get(lower);
            return bare == null ? -1L : bare.seconds;
        } else {
            return -1L;
        }
    }

    public static boolean isValidDuration(String text) {
        return toSeconds(text) > 0L;
    }

    public static String fromSeconds(long totalSeconds) {
        if (totalSeconds <= 0L) {
            return "";
        }

        StringBuilder result = new StringBuilder();
        long remaining = totalSeconds;

        for (UaTime.Unit unit : new UaTime.Unit[]{UaTime.Unit.WEEK, UaTime.Unit.DAY, UaTime.Unit.HOUR, UaTime.Unit.MINUTE, UaTime.Unit.SECOND}) {
            long count = remaining / unit.seconds;
            if (count > 0L) {
                result.append(count).append(unit.suffix);
                remaining -= count * unit.seconds;
            }
        }

        return result.toString();
    }

    public static String forCommand(String text) {
        if (text != null && !COMPACT.matcher(text.strip()).matches()) {
            int dash = text.indexOf(45);
            if (dash <= 0) {
                long seconds = toSeconds(text);
                return seconds > 0L ? fromSeconds(seconds) : text;
            } else {
                long from = toSeconds(text.substring(0, dash));
                long to = toSeconds(text.substring(dash + 1));
                return from > 0L && to > 0L ? fromSeconds(from) + "-" + fromSeconds(to) : text;
            }
        } else {
            return text;
        }
    }

    public static long step(String currentText, UaTime.Unit unit, boolean up) {
        long current = Math.max(0L, toSeconds(currentText));
        long delta = up ? unit.seconds : -unit.seconds;
        return Math.max(0L, current + delta);
    }

    static {
        put(UaTime.Unit.SECOND, "s", "sec", "секунда", "секунди", "секунду", "секунд", "сек", "с");
        put(UaTime.Unit.MINUTE, "m", "min", "хвилина", "хвилини", "хвилину", "хвилин", "хв");
        put(UaTime.Unit.HOUR, "h", "hr", "година", "години", "годину", "годин", "год");
        put(UaTime.Unit.DAY, "d", "день", "дні", "днів", "доба", "доби", "діб");
        put(UaTime.Unit.WEEK, "w", "wk", "тиждень", "тижні", "тижнів");
        put(UaTime.Unit.MONTH, "mo", "місяць", "місяці", "місяців", "міс");
        put(UaTime.Unit.YEAR, "y", "yr", "рік", "роки", "років");
    }

    public enum Unit {
        SECOND("s", 1L),
        MINUTE("m", 60L),
        HOUR("h", 3600L),
        DAY("d", 86400L),
        WEEK("w", 604800L),
        MONTH("mo", 2592000L),
        YEAR("y", 31536000L);

        final String suffix;
        final long seconds;

        Unit(String suffix, long seconds) {
            this.suffix = suffix;
            this.seconds = seconds;
        }
    }
}
