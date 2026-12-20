package ua.cpg;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class ClockTime {
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private ClockTime() {
    }

    public static LocalTime parseTime(String text) {
        if (text != null && !text.isBlank()) {
            String trimmed = text.strip();

            try {
                return LocalTime.parse(trimmed, HMS);
            } catch (DateTimeParseException var4) {
                try {
                    return LocalTime.parse(trimmed, HM);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static LocalDate parseDate(String text) {
        if (text != null && !text.isBlank()) {
            try {
                return LocalDate.parse(text.strip(), DMY);
            } catch (DateTimeParseException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    public static long secondsAgo(LocalDate date, LocalTime time, LocalDateTime now, ZoneId zone) {
        if (time == null && date == null) {
            return -1L;
        }

        LocalDateTime moment;
        if (date != null) {
            moment = date.atTime(time == null ? LocalTime.MIDNIGHT : time);
            if (moment.isAfter(now)) {
                return -1L;
            }
        } else {
            moment = now.toLocalDate().atTime(time);
            if (moment.isAfter(now)) {
                moment = moment.minusDays(1L);
            }
        }

        long seconds = Duration.between(moment.atZone(zone), now.atZone(zone)).getSeconds();
        return seconds < 0L ? -1L : seconds;
    }

    public static LocalDateTime startOf(long secondsAgo, LocalDateTime now, ZoneId zone) {
        return now.atZone(zone).minusSeconds(Math.max(0L, secondsAgo)).toLocalDateTime();
    }

    public static String describeStart(long secondsAgo, LocalDateTime now, ZoneId zone) {
        LocalDateTime start = startOf(secondsAgo, now, zone);
        String clock = start.toLocalTime().format(HMS);
        return start.toLocalDate().equals(now.toLocalDate()) ? clock : start.toLocalDate().format(DMY) + " " + clock;
    }
}
