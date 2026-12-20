package ua.cpg;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.zone.ZoneRules;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class ServerOffset {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter ZONED_STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z", Locale.ENGLISH);

    private ServerOffset() {
    }

    public static int stampOffsetMinutes(String exactTime, int configuredMinutes) {
        return stampOffsetMinutes(exactTime, configuredMinutes, System.currentTimeMillis() / 1000L);
    }

    static int stampOffsetMinutes(String exactTime, int configuredMinutes, long nowEpochSeconds) {
        ZonedDateTime zoned = zoned(exactTime);
        if (zoned == null) {
            return configuredMinutes;
        }

        ZoneRules rules = zoned.getZone().getRules();
        int own = zoned.getOffset().getTotalSeconds() / 60;

        for (long half = 0L; half < 2L; half++) {
            Instant season = Instant.ofEpochSecond(nowEpochSeconds + half * 182L * 86400L);
            if (rules.getOffset(season).getTotalSeconds() / 60 == configuredMinutes) {
                return Math.abs(own - configuredMinutes) <= 60 ? own : configuredMinutes;
            }
        }

        return configuredMinutes;
    }

    private static ZonedDateTime zoned(String exactTime) {
        if (exactTime != null && exactTime.strip().length() > 19) {
            try {
                ZonedDateTime zoned = ZonedDateTime.parse(exactTime.strip(), ZONED_STAMP);
                return ZONED_STAMP.format(zoned).equals(exactTime.strip()) ? zoned : null;
            } catch (RuntimeException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    static int seasonShiftMinutes(Row row, int impliedMinutes, long nowEpochSeconds) {
        ZonedDateTime zoned = zoned(row.exactTime());
        long unitSeconds = (long)(row.entry().secondsAgo() / Math.max(1.0, row.entry().amount()));
        long tolerance = 15L + unitSeconds / 200L / 60L;
        if (zoned != null && Math.abs(zoned.getOffset().getTotalSeconds() / 60 - impliedMinutes) <= tolerance) {
            int now = zoned.getZone().getRules().getOffset(Instant.ofEpochSecond(nowEpochSeconds)).getTotalSeconds() / 60;
            int shift = now - zoned.getOffset().getTotalSeconds() / 60;
            return Math.abs(shift) <= 60 ? shift : 0;
        } else {
            return 0;
        }
    }

    public static Integer impliedMinutes(Row row) {
        return row.ageInstant() < 0L ? null : impliedAt(row, row.ageInstant());
    }

    static Integer impliedMinutes(Row row, long nowEpochSeconds) {
        return impliedAt(row, nowEpochSeconds - row.entry().secondsAgo());
    }

    private static Integer impliedAt(Row row, long trueInstant) {
        if (row.hasExactTime() && row.exactTime().length() >= 19 && row.entry().unit() != '?') {
            LocalDateTime serverClock;
            try {
                serverClock = LocalDateTime.parse(row.exactTime().substring(0, 19), STAMP);
            } catch (RuntimeException e) {
                return null;
            }

            long asIfUtc = serverClock.toEpochSecond(ZoneOffset.UTC);
            long offsetSeconds = asIfUtc - trueInstant;
            return Math.round((float)offsetSeconds / 60.0F);
        } else {
            return null;
        }
    }

    public static Integer detect(List<Row> rows) {
        return detect(rows, System.currentTimeMillis() / 1000L);
    }

    static Integer detect(List<Row> rows, long nowEpochSeconds) {
        List<Integer> implied = new ArrayList<>();

        for (Row row : rows) {
            Integer minutes = impliedMinutes(row, nowEpochSeconds);
            if (minutes != null) {
                implied.add(minutes + seasonShiftMinutes(row, minutes, nowEpochSeconds));
            }
        }

        if (implied.isEmpty()) {
            return null;
        }

        Collections.sort(implied);
        int median = implied.get(implied.size() / 2);
        return Math.round(median / 15.0F) * 15;
    }
}
