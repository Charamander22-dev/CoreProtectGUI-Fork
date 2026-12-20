package ua.cpg;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class TimeBound {
    private static final Pattern RELATIVE = Pattern.compile("^(\\d+(?:[.,]\\d+)?)\\s*([smhdw])$", 2);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_TIME_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeBound() {
    }

    public static LocalDateTime parse(String raw) {
        if (raw != null && !raw.isBlank()) {
            String text = raw.strip();
            Matcher relative = RELATIVE.matcher(text);
            if (relative.matches()) {
                double amount = Double.parseDouble(relative.group(1).replace(',', '.'));

                long seconds = switch (relative.group(2).toLowerCase(Locale.ROOT)) {
                    case "s" -> (long)amount;
                    case "m" -> (long)(amount * 60.0);
                    case "h" -> (long)(amount * 3600.0);
                    case "d" -> (long)(amount * 86400.0);
                    case "w" -> (long)(amount * 604800.0);
                    default -> 0L;
                };
                return ZonedDateTime.now().minusSeconds(seconds).toLocalDateTime();
            } else {
                for (DateTimeFormatter formatter : new DateTimeFormatter[]{DATE_TIME_SECONDS, DATE_TIME}) {
                    try {
                        return LocalDateTime.parse(text, formatter);
                    } catch (RuntimeException var10) {
                    }
                }

                try {
                    return LocalDate.parse(text, DATE).atStartOfDay();
                } catch (RuntimeException ignored) {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static boolean isInvalid(String raw) {
        return raw != null && !raw.isBlank() && parse(raw) == null;
    }
}
