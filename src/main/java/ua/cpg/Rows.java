package ua.cpg;

import java.util.ArrayList;
import java.util.List;

public final class Rows {
    private Rows() {
    }

    public static String identity(Row row) {
        LogEntry entry = row.entry();
        return row.exactTime() + "|" + entry.cleanActor() + "|" + entry.verb() + "|" + entry.count() + "|" + entry.rawId();
    }

    public static List<Row> fromStored(List<StoredEntry> stored) {
        List<Row> rows = new ArrayList<>(stored.size());

        for (StoredEntry entry : stored) {
            LogEntry log = new LogEntry(0.0, 's', entry.added(), entry.actor(), entry.verb(), entry.count(), entry.itemId(), null, Math.max(1, entry.grouped()));
            Row row = new Row(log, null, entry.at());
            row.restoreAgeInstant(entry.ageInstant());
            row.attachLocation(new CoProtParser.Location(entry.x(), entry.y(), entry.z(), entry.world(), ""));
            rows.add(row);
        }

        return rows;
    }
}
