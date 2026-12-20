package ua.cpg;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public final class RowNotes {
    private final Map<String, RowNotes.Note> byKey = new LinkedHashMap<>();

    public static String key(Row row, CoProtParser.Header header) {
        if (!row.hasExactTime()) {
            return null;
        }

        LogEntry entry = row.entry();
        StringBuilder key = new StringBuilder(row.exactTime())
            .append('|')
            .append(entry.cleanActor())
            .append('|')
            .append(entry.verb())
            .append('|')
            .append(entry.count())
            .append('|')
            .append(entry.rawId());
        if (row.hasLocation()) {
            key.append('|').append(row.location().x()).append(':').append(row.location().y()).append(':').append(row.location().z());
        } else if (header != null && header.located()) {
            key.append('|').append(header.x()).append(':').append(header.y()).append(':').append(header.z());
        }

        return key.toString();
    }

    public RowNotes.Note get(Row row, CoProtParser.Header header) {
        String key = key(row, header);
        return key == null ? null : this.byKey.get(key);
    }

    public Function<Row, RowNotes.Note> view(CoProtParser.Header header) {
        return row -> this.get(row, header);
    }

    public boolean put(Row row, CoProtParser.Header header, RowNotes.Mark mark, String text) {
        String key = key(row, header);
        if (key == null) {
            return false;
        }

        RowNotes.Note note = new RowNotes.Note(mark, text != null && !text.isBlank() ? text.strip() : null);
        if (note.isEmpty()) {
            this.byKey.remove(key);
        } else {
            this.byKey.put(key, note);
        }

        return true;
    }

    public int size() {
        return this.byKey.size();
    }

    public Map<String, RowNotes.Note> snapshot() {
        return new LinkedHashMap<>(this.byKey);
    }

    public void load(Map<String, RowNotes.Note> stored) {
        this.byKey.clear();
        stored.forEach((key, note) -> {
            if (key != null && note != null && !note.isEmpty()) {
                this.byKey.put(key, note);
            }
        });
    }

    public enum Mark {
        CHECKED,
        GRIEF,
        CUSTOM;
    }

    public record Note(RowNotes.Mark mark, String text) {
        public boolean isEmpty() {
            return this.mark == null && (this.text == null || this.text.isBlank());
        }
    }
}
