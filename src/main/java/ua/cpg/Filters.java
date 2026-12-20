package ua.cpg;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

public final class Filters {
    private TermFilter actor = TermFilter.parse("");
    private TermFilter item = TermFilter.parse("");
    private String action;
    private String world;
    private Filters.Comparison comparison = Filters.Comparison.AT_LEAST;
    private Integer count;
    private LocalDateTime from;
    private LocalDateTime to;
    private RowNotes.Mark mark;
    private Function<Row, RowNotes.Note> notes = row -> null;
    private Filters.SortKey sortKey = Filters.SortKey.TIME;
    private boolean descending;

    public void setActor(String value) {
        this.actor = TermFilter.parse(value);
    }

    public void setItem(String value) {
        this.item = TermFilter.parse(value);
    }

    public void setCountText(String value) {
        if (value != null && !value.isBlank()) {
            try {
                this.count = Integer.valueOf(value.strip());
            } catch (NumberFormatException e) {
                this.count = null;
            }
        } else {
            this.count = null;
        }
    }

    public void setFrom(String value) {
        this.from = TimeBound.parse(value);
    }

    public void setTo(String value) {
        this.to = TimeBound.parse(value);
    }

    public String action() {
        return this.action;
    }

    public void setWorld(String world) {
        this.world = world;
    }

    public String world() {
        return this.world;
    }

    public void setMark(RowNotes.Mark mark, Function<Row, RowNotes.Note> notes) {
        this.mark = mark;
        this.notes = notes == null ? row -> null : notes;
    }

    public RowNotes.Mark mark() {
        return this.mark;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public Filters.Comparison comparison() {
        return this.comparison;
    }

    public void cycleComparison() {
        this.comparison = this.comparison.next();
    }

    public Filters.SortKey sortKey() {
        return this.sortKey;
    }

    public boolean descending() {
        return this.descending;
    }

    public void toggleSort(Filters.SortKey key) {
        if (this.sortKey == key) {
            this.descending = !this.descending;
        } else {
            this.sortKey = key;
            this.descending = false;
        }
    }

    public void reset() {
        this.actor = TermFilter.parse("");
        this.item = TermFilter.parse("");
        this.action = null;
        this.world = null;
        this.count = null;
        this.from = null;
        this.to = null;
        this.comparison = Filters.Comparison.AT_LEAST;
        this.mark = null;
    }

    public String describe() {
        List<String> parts = new ArrayList<>();
        if (!this.actor.isEmpty()) {
            parts.add("player=" + this.actor.source());
        }

        if (!this.item.isEmpty()) {
            parts.add("item=" + this.item.source());
        }

        if (this.action != null) {
            parts.add("action=" + this.action);
        }

        if (this.world != null) {
            parts.add("world=" + this.world);
        }

        if (this.count != null) {
            parts.add("count" + this.comparison.symbol() + this.count);
        }

        if (this.from != null) {
            parts.add("from=" + this.from);
        }

        if (this.to != null) {
            parts.add("to=" + this.to);
        }

        if (this.mark != null) {
            parts.add("mark=" + this.mark.name().toLowerCase(Locale.ROOT));
        }

        return String.join("; ", parts);
    }

    public boolean isActive() {
        return !this.actor.isEmpty()
            || !this.item.isEmpty()
            || this.action != null
            || this.world != null
            || this.count != null
            || this.from != null
            || this.to != null
            || this.mark != null;
    }

    private boolean matches(Row row) {
        LogEntry entry = row.entry();
        if (!this.actor.matches(List.of(entry.cleanActor(), entry.actor()))) {
            return false;
        }

        if (this.action != null && !this.action.equals(entry.verb())) {
            return false;
        }

        if (this.world == null || row.hasLocation() && this.world.equals(row.location().world())) {
            if (this.count != null && !this.comparison.test(entry.count(), this.count)) {
                return false;
            }

            if (this.mark != null) {
                RowNotes.Note note = this.notes.apply(row);
                if (note == null || note.mark() != this.mark) {
                    return false;
                }
            }

            if (this.from != null || this.to != null) {
                LocalDateTime at = row.timestamp();
                if (this.from != null && at.isBefore(this.from)) {
                    return false;
                }

                if (this.to != null && at.isAfter(this.to)) {
                    return false;
                }
            }

            if (!this.item.isEmpty()) {
                List<String> candidates = new ArrayList<>(3);
                candidates.add(entry.rawId());
                candidates.add(entry.signText());
                if (entry.rawId() != null) {
                    candidates.add(row.searchName());
                }

                if (!this.item.matches(candidates)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    public List<Row> apply(List<Row> rows) {
        List<Row> result = new ArrayList<>();

        for (Row row : rows) {
            if (this.matches(row)) {
                result.add(row);
            }
        }
        Comparator<Row> comparator = switch (this.sortKey) {
            case TIME -> Comparator.comparingLong(Row::secondsAgo);
            case ACTOR -> Comparator.comparing(rowx -> rowx.entry().cleanActor(), String.CASE_INSENSITIVE_ORDER);
            case ITEM -> Comparator.comparing(Row::searchName);
            case COUNT -> Comparator.comparingInt(rowx -> rowx.entry().count());
        };
        result.sort(this.descending ? comparator.reversed() : comparator);
        return result;
    }

    public static List<String> worldsIn(List<Row> rows) {
        Set<String> worlds = new LinkedHashSet<>();

        for (Row row : rows) {
            if (row.hasLocation() && !row.location().world().isBlank()) {
                worlds.add(row.location().world());
            }
        }

        return new ArrayList<>(worlds);
    }

    public static List<String> actionsIn(List<Row> rows) {
        Set<String> verbs = new LinkedHashSet<>();

        for (Row row : rows) {
            verbs.add(row.entry().verb());
        }

        return new ArrayList<>(verbs);
    }

    public enum Comparison {
        AT_LEAST("≥"),
        EQUALS("="),
        AT_MOST("≤");

        private final String symbol;

        Comparison(String symbol) {
            this.symbol = symbol;
        }

        public String symbol() {
            return this.symbol;
        }

        public Filters.Comparison next() {
            return values()[(this.ordinal() + 1) % values().length];
        }

        public boolean test(int value, int bound) {
            return switch (this) {
                case AT_LEAST -> value >= bound;
                case EQUALS -> value == bound;
                case AT_MOST -> value <= bound;
            };
        }
    }

    public enum SortKey {
        TIME("time"),
        ACTOR("actor"),
        ITEM("item"),
        COUNT("count");

        private final String key;

        SortKey(String key) {
            this.key = key;
        }

        public String label() {
            return Lang.str("cpg.column." + this.key);
        }
    }
}
