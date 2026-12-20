package ua.cpg;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class Exporter {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private static final String NOTE_HEADING = "Note";

    private Exporter() {
    }

    public static String render(Exporter.Payload payload) {
        return switch (payload.format()) {
            case TXT -> txt(payload);
            case CSV -> csv(payload);
            case JSON -> json(payload);
            case MARKDOWN -> markdown(payload);
            case HTML -> html(payload);
        };
    }

    private static String txt(Exporter.Payload payload) {
        StringBuilder out = new StringBuilder();
        textHeader(out, payload);
        if (payload.mode() == ViewMode.RAW) {
            for (Lookup.RawLine line : payload.lookup().rawLines()) {
                out.append(line.text());
                if (!line.parsed()) {
                    out.append(Lang.str("cpg.raw.unparsed"));
                }

                out.append('\n');
            }

            return out.toString();
        } else if (!payload.mode().isSummary()) {
            out.append(
                String.format(
                    "%-22s %-17s %-11s %-30s %7s%n",
                    Lang.str("cpg.column.time"),
                    Lang.str("cpg.column.actor"),
                    "",
                    Lang.str("cpg.column.item"),
                    Lang.str("cpg.column.count")
                )
            );
            out.append("-".repeat(92)).append('\n');

            for (Row row : payload.rows()) {
                LogEntry entry = row.entry();
                out.append(
                    String.format(
                        "%-22s %-17s %-11s %-30s %7s",
                        clip(when(row), 22),
                        clip(entry.cleanActor(), 17),
                        clip(Names.verb(entry.verb()), 11),
                        clip(what(row), 30),
                        amount(entry)
                    )
                );
                String note = noteText(payload.noteOf(row));
                if (!note.isEmpty()) {
                    out.append("  ").append(note.replace('\n', ' '));
                }

                out.append(System.lineSeparator());
            }

            return out.toString();
        } else {
            out.append(
                String.format(
                    "%-24s %8s %10s %10s %10s%n",
                    payload.mode().groupBy().columnLabel(),
                    Lang.str("cpg.column.actions"),
                    Lang.str("cpg.column.added"),
                    Lang.str("cpg.column.removed"),
                    Lang.str("cpg.column.net")
                )
            );
            out.append("-".repeat(66)).append('\n');

            for (Summary.Group group : payload.groups()) {
                out.append(
                    String.format(
                        "%-24s %8d %10d %10d %+10d%n", clip(group.label().getString(), 24), group.actions(), group.added(), group.removed(), group.net()
                    )
                );
            }

            return out.toString();
        }
    }

    private static void textHeader(StringBuilder out, Exporter.Payload payload) {
        Lookup lookup = payload.lookup();
        out.append(Lang.str("cpg.export.title", lookup.title())).append('\n');
        if (!lookup.coordinates().isEmpty()) {
            out.append(Lang.str("cpg.export.coords", lookup.coordinates())).append('\n');
        }

        if (lookup.totalPages() > 1) {
            out.append(Lang.str("cpg.export.pages", payload.pageRange(), lookup.totalPages())).append('\n');
        }

        int shown = shownCount(payload);
        out.append(payload.filtered() ? Lang.str("cpg.export.rows_filtered", shown, payload.totalLoaded()) : Lang.str("cpg.export.rows", shown)).append('\n');
        out.append(Lang.str("cpg.export.generated", LocalDateTime.now().format(STAMP))).append("\n\n");
    }

    private static String csv(Exporter.Payload payload) {
        StringBuilder out = new StringBuilder();
        if (payload.mode() == ViewMode.RAW) {
            out.append("line;parsed\n");

            for (Lookup.RawLine line : payload.lookup().rawLines()) {
                out.append(quote(line.text())).append(';').append(line.parsed()).append('\n');
            }

            return out.toString();
        } else if (!payload.mode().isSummary()) {
            boolean notes = payload.notes() != null;
            out.append("time;player;action;item;item_id;count;direction").append(notes ? ";mark;note\n" : "\n");

            for (Row row : payload.rows()) {
                LogEntry entry = row.entry();
                RowNotes.Note note = payload.noteOf(row);
                out.append(quote(when(row)))
                    .append(';')
                    .append(quote(entry.cleanActor()))
                    .append(';')
                    .append(quote(Names.verb(entry.verb())))
                    .append(';')
                    .append(quote(what(row)))
                    .append(';')
                    .append(quote(entry.rawId() == null ? "" : entry.rawId()))
                    .append(';')
                    .append(entry.count() * entry.grouped())
                    .append(';')
                    .append(entry.added() ? "added" : "removed");
                if (notes) {
                    out.append(';').append(markName(note)).append(';').append(quote(note == null ? "" : note.text()));
                }

                out.append('\n');
            }

            return out.toString();
        } else {
            out.append("group;actions;added;removed;net\n");

            for (Summary.Group group : payload.groups()) {
                out.append(quote(group.label().getString()))
                    .append(';')
                    .append(group.actions())
                    .append(';')
                    .append(group.added())
                    .append(';')
                    .append(group.removed())
                    .append(';')
                    .append(group.net())
                    .append('\n');
            }

            return out.toString();
        }
    }

    private static String quote(String value) {
        String text = value == null ? "" : value.replace("\n", " ");
        if (!text.isEmpty() && "=+-@\t\r".indexOf(text.charAt(0)) >= 0) {
            text = "'" + text;
        }

        return !text.contains("\"") && !text.contains(";") && !text.contains(",") ? text : "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static String json(Exporter.Payload payload) {
        Lookup lookup = payload.lookup();
        JsonObject root = new JsonObject();
        root.addProperty("type", lookup.title());
        root.addProperty("coordinates", lookup.coordinates());
        root.addProperty("pages", payload.pageRange());
        root.addProperty("totalPages", lookup.totalPages());
        root.addProperty("filtered", payload.filtered());
        root.addProperty("command", payload.command());
        root.addProperty("filters", payload.filterSummary());
        root.addProperty("loadedRows", payload.totalLoaded());
        root.addProperty("generated", LocalDateTime.now().format(STAMP));
        root.addProperty("view", payload.mode().name().toLowerCase(Locale.ROOT));
        JsonArray array = new JsonArray();
        if (payload.mode() == ViewMode.RAW) {
            for (Lookup.RawLine line : lookup.rawLines()) {
                JsonObject object = new JsonObject();
                object.addProperty("text", line.text());
                object.addProperty("parsed", line.parsed());
                array.add(object);
            }
        } else if (payload.mode().isSummary()) {
            for (Summary.Group group : payload.groups()) {
                JsonObject object = new JsonObject();
                object.addProperty("group", group.label().getString());
                object.addProperty("key", group.key());
                object.addProperty("actions", group.actions());
                object.addProperty("added", group.added());
                object.addProperty("removed", group.removed());
                object.addProperty("net", group.net());
                array.add(object);
            }
        } else {
            for (Row row : payload.rows()) {
                LogEntry entry = row.entry();
                JsonObject object = new JsonObject();
                object.addProperty("time", row.hasExactTime() ? row.exactTimeLocal() : null);
                object.addProperty("relative", row.timeAgo());
                object.addProperty("secondsAgo", row.secondsAgo());
                object.addProperty("player", entry.cleanActor());
                object.addProperty("container", entry.isContainer());
                object.addProperty("action", entry.verb());
                object.addProperty("added", entry.added());
                object.addProperty("count", entry.count() * entry.grouped());
                object.addProperty("itemId", entry.rawId());
                object.addProperty("itemName", entry.isSign() ? null : what(row));
                object.addProperty("sign", entry.signText());
                if (row.hasLocation()) {
                    JsonObject at = new JsonObject();
                    at.addProperty("x", row.location().x());
                    at.addProperty("y", row.location().y());
                    at.addProperty("z", row.location().z());
                    at.addProperty("world", row.location().world());
                    object.add("location", at);
                }

                RowNotes.Note note = payload.noteOf(row);
                if (note != null) {
                    object.addProperty("mark", note.mark() == null ? null : markName(note));
                    object.addProperty("note", note.text());
                }

                if (!row.extraLines().isEmpty()) {
                    JsonArray extras = new JsonArray();
                    row.extraLines().forEach(extras::add);
                    object.add("details", extras);
                }

                array.add(object);
            }
        }

        root.add("entries", array);
        return GSON.toJson(root);
    }

    private static String markdown(Exporter.Payload payload) {
        Lookup lookup = payload.lookup();
        StringBuilder out = new StringBuilder();
        out.append("# ").append(Lang.str("cpg.export.title", lookup.title())).append("\n\n");
        if (!lookup.coordinates().isEmpty()) {
            out.append("**").append(Lang.str("cpg.export.coords", lookup.coordinates())).append("**  \n");
        }

        out.append(Lang.str("cpg.export.generated", LocalDateTime.now().format(STAMP))).append("\n\n");
        if (payload.mode() == ViewMode.RAW) {
            out.append("```\n");

            for (Lookup.RawLine line : lookup.rawLines()) {
                out.append(line.text());
                if (!line.parsed()) {
                    out.append(Lang.str("cpg.raw.unparsed"));
                }

                out.append('\n');
            }

            out.append("```\n");
            return out.toString();
        } else if (!payload.mode().isSummary()) {
            out.append("| ")
                .append(Lang.str("cpg.column.time"))
                .append(" | ")
                .append(Lang.str("cpg.column.actor"))
                .append(" | ")
                .append(Lang.str("cpg.column.item"))
                .append(" | ")
                .append(Lang.str("cpg.column.count"))
                .append(payload.notes() != null ? " | Note |\n" : " |\n");
            out.append(payload.notes() != null ? "| --- | --- | --- | ---: | --- |\n" : "| --- | --- | --- | ---: |\n");

            for (Row row : payload.rows()) {
                out.append("| ")
                    .append(escapeMd(when(row)))
                    .append(" | ")
                    .append(escapeMd(row.entry().cleanActor()))
                    .append(" | ")
                    .append(escapeMd(what(row)))
                    .append(" | ")
                    .append(amount(row.entry()));
                if (payload.notes() != null) {
                    out.append(" | ").append(escapeMd(noteText(payload.noteOf(row))));
                }

                out.append(" |\n");
            }

            return out.toString();
        } else {
            out.append("| ")
                .append(payload.mode().groupBy().columnLabel())
                .append(" | ")
                .append(Lang.str("cpg.column.actions"))
                .append(" | ")
                .append(Lang.str("cpg.column.added"))
                .append(" | ")
                .append(Lang.str("cpg.column.removed"))
                .append(" | ")
                .append(Lang.str("cpg.column.net"))
                .append(" |\n");
            out.append("| --- | ---: | ---: | ---: | ---: |\n");

            for (Summary.Group group : payload.groups()) {
                out.append("| ")
                    .append(escapeMd(group.label().getString()))
                    .append(" | ")
                    .append(group.actions())
                    .append(" | ")
                    .append(group.added())
                    .append(" | ")
                    .append(group.removed())
                    .append(" | ")
                    .append(group.net())
                    .append(" |\n");
            }

            return out.toString();
        }
    }

    private static String escapeMd(String value) {
        return value == null ? "" : value.replace("|", "\\|").replace("\n", " ");
    }

    private static String html(Exporter.Payload payload) {
        Lookup lookup = payload.lookup();
        StringBuilder body = new StringBuilder();
        if (payload.mode() == ViewMode.RAW) {
            body.append("<pre>");

            for (Lookup.RawLine line : lookup.rawLines()) {
                body.append(escapeHtml(line.text()));
                if (!line.parsed()) {
                    body.append("<span class=\"bad\">").append(escapeHtml(Lang.str("cpg.raw.unparsed"))).append("</span>");
                }

                body.append('\n');
            }

            body.append("</pre>");
        } else if (payload.mode().isSummary()) {
            body.append("<table><thead><tr><th>")
                .append(escapeHtml(payload.mode().groupBy().columnLabel()))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.actions")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.added")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.removed")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.net")))
                .append("</th></tr></thead><tbody>");

            for (Summary.Group group : payload.groups()) {
                body.append("<tr><td>")
                    .append(escapeHtml(group.label().getString()))
                    .append("</td><td class=\"n\">")
                    .append(group.actions())
                    .append("</td><td class=\"n add\">")
                    .append(group.added())
                    .append("</td><td class=\"n rem\">")
                    .append(group.removed())
                    .append("</td><td class=\"n\">")
                    .append(group.net())
                    .append("</td></tr>");
            }

            body.append("</tbody></table>");
        } else {
            body.append("<table><thead><tr><th>")
                .append(escapeHtml(Lang.str("cpg.column.time")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.actor")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.item")))
                .append("</th><th>")
                .append(escapeHtml(Lang.str("cpg.column.count")))
                .append(payload.notes() != null ? "</th><th>Note" : "")
                .append("</th></tr></thead><tbody>");

            for (Row row : payload.rows()) {
                LogEntry entry = row.entry();
                body.append("<tr><td>")
                    .append(escapeHtml(when(row)))
                    .append("</td><td>")
                    .append(escapeHtml(entry.cleanActor()))
                    .append("</td><td>")
                    .append(escapeHtml(what(row)))
                    .append("</td><td class=\"n ")
                    .append(entry.added() ? "add" : "rem")
                    .append("\">")
                    .append(escapeHtml(amount(entry)));
                if (payload.notes() != null) {
                    body.append("</td><td>").append(escapeHtml(noteText(payload.noteOf(row))));
                }

                body.append("</td></tr>");
            }

            body.append("</tbody></table>");
        }

        return "<!doctype html>\n<html lang=\"uk\"><head><meta charset=\"utf-8\">\n<title>%s</title>\n<style>\nbody{font:14px/1.5 system-ui,sans-serif;background:#16181d;color:#e8e8e8;margin:2rem}\nh1{font-size:1.2rem;margin:0 0 .2rem}\n.meta{color:#9a9a9a;margin-bottom:1.2rem}\ntable{border-collapse:collapse;width:100%%}\nth,td{padding:.35rem .6rem;border-bottom:1px solid #2c2f36;text-align:left}\nth{color:#9a9a9a;font-weight:600}\ntr:hover td{background:#1f232b}\n.n{text-align:right;font-variant-numeric:tabular-nums}\n.add{color:#74d680}.rem{color:#e08585}.bad{color:#e08585}\npre{white-space:pre-wrap;background:#1f232b;padding:1rem;border-radius:6px}\n</style></head><body>\n<h1>%s</h1>\n<div class=\"meta\">%s</div>\n%s\n</body></html>\n"
            .formatted(escapeHtml(lookup.title()), escapeHtml(Lang.str("cpg.export.title", lookup.title())), escapeHtml(metaLine(payload)), body);
    }

    private static String metaLine(Exporter.Payload payload) {
        StringBuilder meta = new StringBuilder();
        if (!payload.lookup().coordinates().isEmpty()) {
            meta.append(Lang.str("cpg.export.coords", payload.lookup().coordinates())).append("  ·  ");
        }

        if (payload.lookup().totalPages() > 1) {
            meta.append(Lang.str("cpg.export.pages", payload.pageRange(), payload.lookup().totalPages())).append("  ·  ");
        }

        int shown = shownCount(payload);
        meta.append(payload.filtered() ? Lang.str("cpg.export.rows_filtered", shown, payload.totalLoaded()) : Lang.str("cpg.export.rows", shown));
        if (!payload.command().isEmpty()) {
            meta.append("  ·  ").append(Lang.str("cpg.export.command", payload.command()));
        }

        if (!payload.filterSummary().isEmpty()) {
            meta.append("  ·  ").append(Lang.str("cpg.export.filters", payload.filterSummary()));
        }

        meta.append("  ·  ").append(Lang.str("cpg.export.generated", LocalDateTime.now().format(STAMP)));
        return meta.toString();
    }

    private static String escapeHtml(String value) {
        return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static int shownCount(Exporter.Payload payload) {
        if (payload.mode() == ViewMode.RAW) {
            return payload.lookup().rawLines().size();
        } else {
            return payload.mode().isSummary() ? payload.groups().size() : payload.rows().size();
        }
    }

    private static String when(Row row) {
        return row.hasExactTime() ? row.exactTimeLocal() : row.timeAgo();
    }

    private static String what(Row row) {
        return row.entry().isSign() ? row.entry().signText() : row.displayName().getString();
    }

    private static String markName(RowNotes.Note note) {
        return note != null && note.mark() != null ? note.mark().name().toLowerCase(Locale.ROOT) : "";
    }

    private static String noteText(RowNotes.Note note) {
        if (note == null) {
            return "";
        }

        String mark = markName(note);
        String text = note.text() == null ? "" : note.text();
        return mark.isEmpty() ? text : (text.isEmpty() ? "[" + mark + "]" : "[" + mark + "] " + text);
    }

    private static String amount(LogEntry entry) {
        return entry.isSign() ? "" : (entry.added() ? "+" : "-") + entry.count() * entry.grouped();
    }

    private static String clip(String text, int width) {
        if (text == null) {
            return "";
        }

        String single = text.replace('\n', ' ').strip();
        return single.length() <= width ? single : single.substring(0, width - 1) + "…";
    }

    public static Path save(String text, ExportFormat format, File gameDirectory) throws IOException {
        Path directory = gameDirectory.toPath().resolve("coreprotectgui-exports");
        Files.createDirectories(directory);
        Path file = directory.resolve("cpg-" + LocalDateTime.now().format(FILE_STAMP) + "." + format.extension());
        Files.writeString(file, text, StandardCharsets.UTF_8);
        return file;
    }

    public record Payload(
        ExportFormat format,
        ViewMode mode,
        Lookup lookup,
        List<Row> rows,
        List<Summary.Group> groups,
        String pageRange,
        int totalLoaded,
        boolean filtered,
        String command,
        String filterSummary,
        RowNotes notes
    ) {
        public Payload {
            command = command == null ? "" : command;
            filterSummary = filterSummary == null ? "" : filterSummary;
        }

        public Payload(
            ExportFormat format,
            ViewMode mode,
            Lookup lookup,
            List<Row> rows,
            List<Summary.Group> groups,
            String pageRange,
            int totalLoaded,
            boolean filtered,
            String command,
            String filterSummary
        ) {
            this(format, mode, lookup, rows, groups, pageRange, totalLoaded, filtered, command, filterSummary, null);
        }

        RowNotes.Note noteOf(Row row) {
            return this.notes == null ? null : this.notes.get(row, this.lookup.header());
        }
    }
}
