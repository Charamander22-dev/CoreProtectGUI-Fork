package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Suggestions {
    private Suggestions() {
    }

    public static Suggestions.Token tokenAt(String text, int caret) {
        int position = Math.max(0, Math.min(caret, text.length()));
        int start = text.lastIndexOf(44, position - 1) + 1;
        int end = text.indexOf(44, position);
        if (end < 0) {
            end = text.length();
        }

        return new Suggestions.Token(start, end, text.substring(start, end));
    }

    public static List<String> matching(List<String> candidates, String typed, String whole, List<String> known) {
        String needle = typed == null ? "" : typed.strip().toLowerCase(Locale.ROOT);
        List<String> present = itemsOf(whole);
        List<String> found = new ArrayList<>();

        for (String candidate : candidates) {
            String lower = candidate.strip().toLowerCase(Locale.ROOT);
            if (lower.startsWith(needle) && (!present.contains(lower) || lower.equals(needle)) && (known == null || !containsIgnoringCase(known, lower))) {
                found.add(candidate);
            }
        }

        return found;
    }

    public static Suggestions.Result apply(String text, Suggestions.Token token, String choice) {
        String before = text.substring(0, token.start());
        String after = text.substring(token.end());
        String lead = token.start() > 0 && token.text().startsWith(" ") ? " " : "";
        String replaced = before + lead + choice;
        return new Suggestions.Result(replaced + after, replaced.length());
    }

    public static String valuePart(String token) {
        int equals = token.indexOf(61);
        return equals < 0 ? null : token.substring(equals + 1);
    }

    public static Suggestions.Result applyToValue(String text, Suggestions.Token token, String choice) {
        int equals = token.text().indexOf(61);
        if (equals < 0) {
            return apply(text, token, choice);
        }

        String keptStart = text.substring(0, token.start() + equals + 1);
        String after = text.substring(token.end());
        return new Suggestions.Result(keptStart + choice + after, keptStart.length() + choice.length());
    }

    private static List<String> itemsOf(String whole) {
        List<String> items = new ArrayList<>();
        if (whole == null) {
            return items;
        }

        for (String piece : whole.split(",")) {
            String value = piece.strip().toLowerCase(Locale.ROOT);
            if (!value.isEmpty()) {
                items.add(value);
            }
        }

        return items;
    }

    private static boolean containsIgnoringCase(List<String> values, String needle) {
        for (String value : values) {
            if (value.strip().toLowerCase(Locale.ROOT).equals(needle)) {
                return true;
            }
        }

        return false;
    }

    public record Result(String text, int caret) {
    }

    public record Token(int start, int end, String text) {
        public String trimmed() {
            return this.text.strip();
        }
    }
}
