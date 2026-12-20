package ua.cpg;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TextFit {
    public static final String ELLIPSIS = "…";

    private TextFit() {
    }

    public static TextFit.Line line(String text, int maxWidth, TextFit.Measure measure) {
        if (text != null && !text.isEmpty()) {
            if (measure.width(text) <= maxWidth) {
                return new TextFit.Line(text, false);
            }

            int room = maxWidth - measure.width("…");
            if (room <= 0) {
                return new TextFit.Line(maxWidth >= measure.width("…") ? "…" : "", true);
            }

            List<Integer> stops = graphemeStops(text);
            int lo = 0;
            int hi = stops.size() - 1;

            while (lo < hi) {
                int mid = (lo + hi + 1) / 2;
                if (measure.width(text.substring(0, stops.get(mid))) <= room) {
                    lo = mid;
                } else {
                    hi = mid - 1;
                }
            }

            String head = text.substring(0, stops.get(lo)).stripTrailing();
            return new TextFit.Line(head + "…", true);
        } else {
            return new TextFit.Line("", false);
        }
    }

    public static TextFit.Line choose(String full, String shortForm, int maxWidth, TextFit.Measure measure) {
        if (measure.width(full) <= maxWidth) {
            return new TextFit.Line(full, false);
        } else if (shortForm != null && !shortForm.isEmpty() && !shortForm.equals(full)) {
            return measure.width(shortForm) <= maxWidth ? new TextFit.Line(shortForm, true) : new TextFit.Line(line(shortForm, maxWidth, measure).text(), true);
        } else {
            return line(full, maxWidth, measure);
        }
    }

    public static TextFit.Lines wrap(String text, int maxWidth, int maxLines, TextFit.Measure measure) {
        maxWidth = Math.max(0, maxWidth);
        List<String> lines = new ArrayList<>();
        if (text != null && !text.isEmpty() && maxLines > 0) {
            for (String paragraph : text.split("\n", -1)) {
                wrapParagraph(paragraph, maxWidth, measure, lines);
            }

            if (lines.size() <= maxLines) {
                return new TextFit.Lines(lines, false);
            }

            List<String> kept = new ArrayList<>(lines.subList(0, maxLines));
            String rest = String.join(" ", lines.subList(maxLines - 1, lines.size()));
            String last = line(rest, maxWidth, measure).text();
            if (!last.endsWith("…")) {
                String head = line(lines.get(maxLines - 1), maxWidth - measure.width("…"), measure).text();
                if (head.endsWith("…")) {
                    head = head.substring(0, head.length() - "…".length());
                }

                last = head.stripTrailing() + "…";
            }

            kept.set(maxLines - 1, last);
            return new TextFit.Lines(kept, true);
        } else {
            return new TextFit.Lines(lines, text != null && !text.isEmpty());
        }
    }

    private static void wrapParagraph(String paragraph, int maxWidth, TextFit.Measure measure, List<String> out) {
        if (paragraph.isEmpty()) {
            out.add("");
        } else {
            BreakIterator breaks = BreakIterator.getLineInstance(Locale.ROOT);
            breaks.setText(paragraph);
            StringBuilder current = new StringBuilder();
            int start = breaks.first();

            for (int end = breaks.next(); end != -1; end = breaks.next()) {
                String piece = paragraph.substring(start, end);
                String candidate = current + piece;
                if (measure.width(candidate.stripTrailing()) <= maxWidth) {
                    current.append(piece);
                } else {
                    if (!current.isEmpty()) {
                        out.add(current.toString().stripTrailing());
                        current.setLength(0);
                    }

                    String rest = piece;

                    while (measure.width(rest.stripTrailing()) > maxWidth) {
                        int cut = fitPrefix(rest, maxWidth, measure);
                        if (cut == 0) {
                            cut = graphemeStops(rest).get(1);
                        }

                        out.add(rest.substring(0, cut));
                        rest = rest.substring(cut);
                    }

                    current.append(rest);
                }

                start = end;
            }

            if (!current.isEmpty()) {
                out.add(current.toString().stripTrailing());
            }
        }
    }

    private static int fitPrefix(String text, int maxWidth, TextFit.Measure measure) {
        int best = 0;

        for (int stop : graphemeStops(text)) {
            if (measure.width(text.substring(0, stop)) > maxWidth) {
                break;
            }

            best = stop;
        }

        return best;
    }

    static List<Integer> graphemeStops(String text) {
        BreakIterator chars = BreakIterator.getCharacterInstance(Locale.ROOT);
        chars.setText(text);
        List<Integer> stops = new ArrayList<>();

        for (int i = chars.first(); i != -1; i = chars.next()) {
            if (i <= 0 || text.charAt(i - 1) != 167 || i >= text.length()) {
                stops.add(i);
            }
        }

        return stops;
    }

    public record Line(String text, boolean cut) {
    }

    public record Lines(List<String> lines, boolean cut) {
    }

    @FunctionalInterface
    public interface Measure {
        int width(String var1);
    }
}
