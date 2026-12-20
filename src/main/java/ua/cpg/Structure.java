package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Structure {
    private static final int WHITE = 16777215;
    private static final String LEGACY_CODES = "0123456789abcdef";
    private static final int[] LEGACY_COLOURS = new int[]{
        0, 170, 43520, 43690, 11141120, 11141290, 16755200, 11184810, 5592405, 5592575, 5635925, 5636095, 16733525, 16733695, 16777045, 16777215
    };
    private static final Pattern SHAPE = Pattern.compile(
        "^.*?(?<time>\\d+(?:[.,]\\d+)?)\\s*(?<unit>(?:" + Vocabulary.timeUnitPattern() + ")(?![A-Za-z])|[^\\s+\\-]{0,8}).*?\\s(?<sign>[+-])\\s(?<body>.+)$"
    );
    private static final Pattern COUNT = Pattern.compile("(?<![A-Za-z0-9])x(\\d+)");
    private static final Pattern GROUPED = Pattern.compile("\\(x(\\d+)\\)\\s*$");
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_.:#]+");

    private Structure() {
    }

    public static void splitLegacy(List<Structure.Run> runs, String text, int inherited) {
        int colour = inherited;
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == 167 && i + 1 < text.length()) {
                char code = Character.toLowerCase(text.charAt(++i));
                int index = "0123456789abcdef".indexOf(code);
                if (index < 0) {
                    if (code == 'r') {
                        flush(runs, current, colour);
                        colour = inherited;
                    }
                } else {
                    flush(runs, current, colour);
                    colour = LEGACY_COLOURS[index];
                }
            } else {
                current.append(c);
            }
        }

        flush(runs, current, colour);
    }

    private static void flush(List<Structure.Run> runs, StringBuilder current, int colour) {
        if (current.length() > 0) {
            runs.add(new Structure.Run(current.toString(), colour));
            current.setLength(0);
        }
    }

    public static LogEntry read(List<Structure.Run> runs, Structure.Registry registry) {
        if (runs != null && !runs.isEmpty()) {
            StringBuilder whole = new StringBuilder();

            for (Structure.Run run : runs) {
                whole.append(run.text());
            }

            String line = whole.toString();
            Matcher shape = SHAPE.matcher(line);
            if (!shape.matches()) {
                return null;
            }

            List<String> accents = accents(runs);
            if (accents.size() < 2) {
                return null;
            }

            String first = accents.get(0);
            String second = accents.get(1);
            if (!ID.matcher(second).matches()) {
                return null;
            }

            String actor = first;
            String target = second;
            if (registry != null && registry.isKnown(first) && !registry.isKnown(second) && ID.matcher(first).matches()) {
                actor = second;
                target = first;
            }

            String body = shape.group("body");
            Matcher count = COUNT.matcher(body);
            boolean counted = count.find();
            Matcher grouped = GROUPED.matcher(body);
            int repeat = grouped.find() ? Integer.parseInt(grouped.group(1)) : 1;
            boolean added = "+".equals(shape.group("sign"));
            return new LogEntry(
                Double.parseDouble(shape.group("time").replace(',', '.')),
                Vocabulary.timeUnit(shape.group("unit")),
                added,
                actor,
                verb(added, tagColour(runs), counted, target, registry),
                counted ? Integer.parseInt(count.group(1)) : 1,
                target,
                null,
                repeat
            );
        } else {
            return null;
        }
    }

    private static List<String> accents(List<Structure.Run> runs) {
        int start = -1;

        for (int i = 0; i < runs.size(); i++) {
            String text = runs.get(i).text().strip();
            if (text.equals("+") || text.equals("-")) {
                start = i + 1;
                break;
            }
        }

        if (start < 0) {
            return List.of();
        }

        int accent = Integer.MIN_VALUE;
        List<String> found = new ArrayList<>();

        for (int i = start; i < runs.size(); i++) {
            Structure.Run run = runs.get(i);
            String text = run.text().strip();
            if (!text.isEmpty()) {
                if (accent == Integer.MIN_VALUE) {
                    accent = run.colour();
                }

                if (run.colour() == accent) {
                    found.add(text);
                }
            }
        }

        return found;
    }

    private static int tagColour(List<Structure.Run> runs) {
        for (Structure.Run run : runs) {
            String text = run.text().strip();
            if (text.equals("+") || text.equals("-")) {
                return run.colour();
            }
        }

        return -1;
    }

    private static String verb(boolean added, int tagColour, boolean counted, String target, Structure.Registry registry) {
        if (added) {
            return counted ? "added" : "placed";
        } else if (tagColour == 16777215) {
            return "clicked";
        } else if (counted) {
            return "removed";
        } else {
            return registry != null && registry.isEntity(target) ? "killed" : "broke";
        }
    }

    public interface Registry {
        boolean isEntity(String var1);

        boolean isKnown(String var1);
    }

    public record Run(String text, int colour) {
        public Run(String text) {
            this(text, -1);
        }
    }
}
