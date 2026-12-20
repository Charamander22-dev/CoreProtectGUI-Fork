package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class Lookup {
    private final CoProtParser.Header header;
    private final List<Row> rows = new ArrayList<>();
    private final List<Lookup.RawLine> rawLines = new ArrayList<>();
    private final Map<Integer, String> pageCommands = new LinkedHashMap<>();
    private boolean hasLocations;
    private int newRows = -1;
    private int currentPage = 1;
    private int totalPages = 1;
    private String asked;

    public Lookup(CoProtParser.Header header) {
        this.header = header;
    }

    public void add(Row row) {
        this.rows.add(row);
    }

    public List<Row> rows() {
        return this.rows;
    }

    public boolean attachLocation(CoProtParser.Location location, String teleportCommand) {
        if (!this.rows.isEmpty() && !this.rows.getLast().hasLocation()) {
            this.rows.getLast().attachLocation(location);
            if (teleportCommand != null) {
                this.rows.getLast().attachTeleport(teleportCommand);
            }

            this.hasLocations = true;
            return true;
        } else {
            return false;
        }
    }

    public String asked() {
        return this.asked;
    }

    void setAsked(String command) {
        this.asked = command;
    }

    public void setNewRows(int count) {
        this.newRows = count;
    }

    public int newRows() {
        return this.newRows;
    }

    public boolean hasLocations() {
        return this.hasLocations;
    }

    public void addRaw(String text, boolean parsed) {
        this.rawLines.add(new Lookup.RawLine(text, parsed));
    }

    public List<Lookup.RawLine> rawLines() {
        return this.rawLines;
    }

    public CoProtParser.Header header() {
        return this.header;
    }

    public void setPage(int current, int total) {
        this.currentPage = current;
        this.totalPages = total;
    }

    public int currentPage() {
        return this.currentPage;
    }

    public int totalPages() {
        return this.totalPages;
    }

    public Map<Integer, String> pageCommands() {
        return this.pageCommands;
    }

    public String commandForPage(int page) {
        if (page >= 1 && page <= this.totalPages) {
            String exact = this.pageCommands.get(page);
            if (exact != null) {
                return exact;
            }

            for (Entry<Integer, String> known : this.pageCommands.entrySet()) {
                String derived = swapPageNumber(known.getValue(), known.getKey(), page);
                if (derived != null) {
                    return derived;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private static String swapPageNumber(String command, int from, int to) {
        String token = String.valueOf(from);
        int index = command.lastIndexOf(token);
        if (index < 0) {
            return null;
        }

        int end = index + token.length();
        boolean boundedLeft = index == 0 || !Character.isDigit(command.charAt(index - 1));
        boolean boundedRight = end >= command.length() || !Character.isDigit(command.charAt(end));
        return boundedLeft && boundedRight ? command.substring(0, index) + to + command.substring(end) : null;
    }

    public boolean canNavigate() {
        return this.totalPages > 1 && !this.pageCommands.isEmpty();
    }

    public String title() {
        return this.header == null ? "CoreProtect" : Names.lookupType(this.header.type());
    }

    public String coordinates() {
        return this.header != null && this.header.located() ? this.header.x() + ", " + this.header.y() + ", " + this.header.z() : "";
    }

    public boolean looksUnreadable() {
        if (!this.rows.isEmpty()) {
            return false;
        }

        int content = 0;

        for (Lookup.RawLine line : this.rawLines) {
            if (!CoProtParser.isFooter(line.text()) && CoProtParser.parseHeader(line.text()) == null && CoProtParser.parsePage(line.text()) == null) {
                content++;
            }
        }

        return content > 0;
    }

    public boolean isEmpty() {
        return this.rows.isEmpty();
    }

    public record RawLine(String text, boolean parsed) {
    }
}
