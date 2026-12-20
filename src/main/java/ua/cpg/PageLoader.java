package ua.cpg;

import java.util.List;

public final class PageLoader {
    public static final int MAX_BATCH_PAGES = 200;
    public static final long PAGE_TIMEOUT_MILLIS = 30000L;
    public static final long LATE_PAGE_MILLIS = 60000L;
    static final int BUSY_RETRY_TICKS = 40;
    static final int BUSY_RETRIES = 5;
    private final PageLoader.Host host;
    private int pendingPage = -1;
    private long pendingSince;
    private boolean pageTimedOut;
    private int latePage = -1;
    private long lateSince;
    private boolean lateWasBatch;
    private int busyRetries;
    private boolean batchActive;
    private int batchTarget = 1;
    private int batchStartPage = 1;
    private int batchBaseCount;
    private int batchDelay;
    private long batchStartedAt;
    private boolean refreshing;
    private int refreshPage;
    private int refreshedRows;

    public PageLoader(PageLoader.Host host) {
        this.host = host;
    }

    public boolean isBatchActive() {
        return this.batchActive;
    }

    public boolean isRefreshing() {
        return this.refreshing;
    }

    public boolean isIdle() {
        return !this.batchActive && !this.refreshing && this.pendingPage < 0;
    }

    public int pendingPage() {
        return this.pendingPage;
    }

    public long pendingSince() {
        return this.pendingSince;
    }

    public boolean timedOut() {
        return this.pageTimedOut;
    }

    public boolean awaitingLate() {
        return this.latePage > 0 && this.host.now() - this.lateSince < 60000L;
    }

    public long startedAt() {
        return this.batchStartedAt;
    }

    public int target() {
        return this.batchTarget;
    }

    public int added() {
        return this.host.pages().pageCount() - this.batchBaseCount;
    }

    public void pageArrivedAt() {
        this.pendingPage = -1;
        this.pageTimedOut = false;
    }

    public void startBatch(int requested) {
        Lookup lookup = this.host.lookup();
        if (lookup.canNavigate()) {
            Telemetry.count("pages.batch");
            if (this.host.pages().pageCount() <= 1) {
                this.batchStartPage = lookup.currentPage();
                this.host.restarting();
            }

            this.host.pages().forgetUnansweredAttempts();
            this.batchBaseCount = this.host.pages().pageCount();
            this.batchTarget = Math.max(1, Math.min(Math.min(requested, this.unloadedAhead()), 200));
            this.pageTimedOut = false;
            this.batchDelay = 1;
            this.batchStartedAt = this.host.now();
            this.batchActive = this.nextUnloadedPage() > 0;
            this.host.rowsChanged();
        }
    }

    public void startRefresh() {
        if (this.host.lookup().canNavigate() && !this.batchActive && !this.refreshing) {
            this.refreshing = true;
            this.refreshPage = 1;
            this.refreshedRows = 0;
            this.host.pages().beginRefresh();
            this.pageTimedOut = false;
            this.batchDelay = 1;
            this.batchStartedAt = this.host.now();
            this.host.statusChanged();
        }
    }

    public void tick() {
        if (this.refreshing) {
            this.refreshTick();
        } else if (this.batchActive && this.pendingPage <= 0) {
            int next = this.nextUnloadedPage();
            if (next < 0) {
                this.batchActive = false;
                this.host.statusChanged();
            } else if (--this.batchDelay <= 0) {
                this.requestPage(next);
            }
        }
    }

    private void refreshTick() {
        if (this.pendingPage <= 0) {
            if (this.refreshPage <= this.host.lookup().totalPages() && this.refreshPage <= 200) {
                if (--this.batchDelay <= 0) {
                    this.host.pages().markRefreshable(this.refreshPage);
                    this.requestPage(this.refreshPage);
                }
            } else {
                this.endRefresh();
            }
        }
    }

    private void endRefresh() {
        this.refreshing = false;
        this.host.notice(this.refreshedRows == 0 ? Lang.str("cpg.refresh.none") : Lang.str("cpg.refresh.added", this.refreshedRows));
        this.host.statusChanged();
        this.host.rowsChanged();
    }

    public void stop() {
        this.batchActive = false;
        this.refreshing = false;
        this.host.statusChanged();
    }

    public boolean onPageArrived(Lookup next) {
        boolean late = this.pendingPage < 0 && this.awaitingLate() && next.currentPage() == this.latePage;
        this.latePage = -1;
        if (late && this.lateWasBatch) {
            this.batchActive = true;
        }

        this.pendingPage = -1;
        this.pageTimedOut = false;
        this.busyRetries = 0;
        if (this.refreshing) {
            int added = this.host.pages().mergeNewer(next.rows());
            this.refreshedRows += added;
            this.host.merged(next.rows(), added);
            if (added == 0) {
                this.endRefresh();
                return true;
            } else {
                this.refreshPage++;
                this.batchDelay = this.host.requestGapTicks();
                this.host.rowsChanged();
                return true;
            }
        } else {
            if (!this.batchActive) {
                return false;
            }

            boolean fresh = this.host.pages().addPage(next.currentPage(), next.rows());
            if (fresh) {
                this.host.merged(next.rows(), next.rows().size());
            }

            this.batchDelay = this.host.requestGapTicks();
            return true;
        }
    }

    public void requestPage(int page) {
        String command = this.host.lookup().commandForPage(page);
        if (command != null && this.host.send(command)) {
            this.host.pages().markAttempted(page);
            this.pendingPage = page;
            this.pendingSince = this.host.now();
            this.pageTimedOut = false;
            this.host.statusChanged();
        } else {
            this.batchActive = false;
            this.refreshing = false;
            this.host.statusChanged();
        }
    }

    public void expirePending(long now) {
        if (this.pendingPage > 0 && now - this.pendingSince > 30000L) {
            this.latePage = this.pendingPage;
            this.lateSince = now;
            this.lateWasBatch = this.batchActive;
            this.pendingPage = -1;
            this.pageTimedOut = true;
            this.batchActive = false;
            this.refreshing = false;
            this.host.statusChanged();
        }
    }

    public boolean databaseBusy() {
        if (this.pendingPage >= 0 && (this.batchActive || this.refreshing)) {
            int page = this.pendingPage;
            this.pendingPage = -1;
            if (++this.busyRetries > 5) {
                this.busyRetries = 0;
                this.batchActive = false;
                this.refreshing = false;
                this.host.statusChanged();
                return true;
            }

            this.host.pages().attemptedPages().remove(page);
            if (this.refreshing) {
                this.refreshPage = page;
            }

            this.batchDelay = 40;
            this.host.statusChanged();
            return true;
        } else {
            return false;
        }
    }

    int nextUnloadedPage() {
        if (this.added() >= this.batchTarget) {
            return -1;
        }

        for (int page = this.batchStartPage; page <= this.host.lookup().totalPages(); page++) {
            if (!this.host.pages().loadedPages().contains(page) && !this.host.pages().attemptedPages().contains(page)) {
                return page;
            }
        }

        return -1;
    }

    int unloadedAhead() {
        int count = 0;

        for (int page = this.batchStartPage; page <= this.host.lookup().totalPages(); page++) {
            if (!this.host.pages().loadedPages().contains(page)) {
                count++;
            }
        }

        return count;
    }

    public interface Host {
        Lookup lookup();

        PageSet pages();

        boolean send(String var1);

        int requestGapTicks();

        void notice(String var1);

        void statusChanged();

        void rowsChanged();

        void restarting();

        void merged(List<Row> var1, int var2);

        default long now() {
            return System.currentTimeMillis();
        }
    }
}
