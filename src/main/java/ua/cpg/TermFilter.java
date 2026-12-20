package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class TermFilter {
    private static final TermFilter EMPTY = new TermFilter(List.of(), "");
    private final List<TermFilter.Term> terms;
    private final String source;

    private TermFilter(List<TermFilter.Term> terms, String source) {
        this.terms = terms;
        this.source = source;
    }

    public String source() {
        return this.source;
    }

    public static TermFilter parse(String raw) {
        if (raw != null && !raw.isBlank()) {
            List<TermFilter.Term> parsed = new ArrayList<>();

            for (String piece : raw.split(",")) {
                String text = piece.strip();
                if (!text.isEmpty()) {
                    boolean negated = text.startsWith("-") || text.startsWith("!");
                    if (negated) {
                        text = text.substring(1).strip();
                    }

                    boolean exact = text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"");
                    if (exact) {
                        text = text.substring(1, text.length() - 1).strip();
                    }

                    if (!text.isEmpty()) {
                        parsed.add(new TermFilter.Term(text.toLowerCase(Locale.ROOT), negated, exact));
                    }
                }
            }

            return parsed.isEmpty() ? EMPTY : new TermFilter(parsed, raw.strip());
        } else {
            return EMPTY;
        }
    }

    public boolean isEmpty() {
        return this.terms.isEmpty();
    }

    public boolean matches(List<String> candidates) {
        if (this.terms.isEmpty()) {
            return true;
        }

        boolean hasPositive = false;
        boolean satisfied = false;

        for (TermFilter.Term term : this.terms) {
            boolean hit = false;

            for (String candidate : candidates) {
                if (candidate != null && term.hits(candidate.toLowerCase(Locale.ROOT))) {
                    hit = true;
                    break;
                }
            }

            if (term.negated()) {
                if (hit) {
                    return false;
                }
            } else {
                hasPositive = true;
                satisfied |= hit;
            }
        }

        return !hasPositive || satisfied;
    }

    private record Term(String text, boolean negated, boolean exact) {
        boolean hits(String candidate) {
            return this.exact ? candidate.equals(this.text) : candidate.contains(this.text);
        }
    }
}
