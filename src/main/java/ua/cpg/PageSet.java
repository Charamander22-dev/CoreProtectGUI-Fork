package ua.cpg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public final class PageSet {
    private final String query;
    private final String server;
    private final long firstLoadedAt;
    private final List<Row> rows = new ArrayList<>();
    private final Set<Integer> loadedPages = new LinkedHashSet<>();
    private final Set<Integer> attemptedPages = new LinkedHashSet<>();
    private final Set<String> keys = new HashSet<>();
    private int mergeCursor;
    private int lastAddedPage = -1;

    public PageSet(String query, String server, long firstLoadedAt) {
        this.query = query;
        this.server = server;
        this.firstLoadedAt = firstLoadedAt;
    }

    public static String queryOf(String pageCommand, int page) {
        if (pageCommand != null && page >= 1) {
            String token = String.valueOf(page);
            int index = pageCommand.lastIndexOf(token);
            if (index < 0) {
                return null;
            }

            int end = index + token.length();
            boolean boundedLeft = index == 0 || !Character.isDigit(pageCommand.charAt(index - 1));
            boolean boundedRight = end >= pageCommand.length() || !Character.isDigit(pageCommand.charAt(end));
            return boundedLeft && boundedRight ? pageCommand.substring(0, index) + " " + pageCommand.substring(end) : null;
        } else {
            return null;
        }
    }

    static PageSet keptAfterFinish(PageSet kept, boolean takenByWindow) {
        return takenByWindow ? kept : null;
    }

    static PageSet resumable(PageSet kept, boolean keepInMemory, String currentServer) {
        return kept != null && keepInMemory && Objects.equals(kept.server, currentServer) ? kept : null;
    }

    public boolean matches(String otherQuery, String otherServer) {
        return this.query != null && this.query.equals(otherQuery) && Objects.equals(this.server, otherServer);
    }

    public boolean addPage(int page, List<Row> pageRows) {
        this.attemptedPages.add(page);
        if (!this.loadedPages.add(page)) {
            return false;
        }

        List<String> ids = new ArrayList<>(pageRows.size());
        boolean allHeld = !pageRows.isEmpty();

        for (Row row : pageRows) {
            String id = row.identity();
            ids.add(id);
            allHeld &= id != null && this.keys.contains(id);
        }

        int shifted = allHeld ? ids.size() : (this.lastAddedPage != page - 1 ? -1 : shiftedRows(this.tailIds(ids.size()), ids));

        for (int i = 0; i < pageRows.size(); i++) {
            String id = ids.get(i);
            boolean repeat = shifted >= 0 ? i < shifted : id != null && this.keys.contains(id);
            if (!repeat) {
                this.rows.add(pageRows.get(i));
            }
        }

        this.lastAddedPage = page;

        for (String id : ids) {
            if (id != null) {
                this.keys.add(id);
            }
        }

        return true;
    }

    private List<String> tailIds(int n) {
        List<String> tail = new ArrayList<>(n);

        for (int i = Math.max(0, this.rows.size() - n); i < this.rows.size(); i++) {
            tail.add(this.rows.get(i).identity());
        }

        return tail;
    }

    static int shiftedRows(List<String> before, List<String> page) {
        for (int k = Math.min(before.size(), page.size()); k > 0; k--) {
            int offset = before.size() - k;
            boolean match = true;
            boolean proven = false;

            for (int i = 0; i < k && match; i++) {
                String id = page.get(i);
                match = Objects.equals(id, before.get(offset + i));
                proven |= id != null;
            }

            if (match && proven) {
                return k;
            }
        }

        return 0;
    }

    public void beginRefresh() {
        this.mergeCursor = 0;
    }

    public void markRefreshable(int page) {
        this.attemptedPages.remove(page);
    }

    public int mergeNewer(List<Row> pageRows) {
        int added = 0;

        for (Row row : pageRows) {
            String id = row.identity();
            if (id == null || this.keys.add(id)) {
                this.rows.add(Math.min(this.mergeCursor, this.rows.size()), row);
                this.mergeCursor++;
                added++;
            }
        }

        return added;
    }

    void addKnown(List<Row> older, int first, int count) {
        for (Row row : older) {
            this.rows.add(row);
            if (row.identity() != null) {
                this.keys.add(row.identity());
            }
        }

        for (int page = first; page < first + count; this.lastAddedPage = page++) {
            this.loadedPages.add(page);
            this.attemptedPages.add(page);
        }
    }

    public void markAttempted(int page) {
        this.attemptedPages.add(page);
    }

    public void forgetUnansweredAttempts() {
        this.attemptedPages.retainAll(this.loadedPages);
    }

    public List<Row> rows() {
        return this.rows;
    }

    public Set<Integer> loadedPages() {
        return this.loadedPages;
    }

    public Set<Integer> attemptedPages() {
        return this.attemptedPages;
    }

    public int pageCount() {
        return this.loadedPages.size();
    }

    public long ageSeconds(long now) {
        return Math.max(0L, (now - this.firstLoadedAt) / 1000L);
    }
}
