package ua.cpg;

public enum ViewMode {
    LIST("list", null),
    SUMMARY_PLAYER("by_player", Summary.GroupBy.PLAYER),
    SUMMARY_ITEM("by_item", Summary.GroupBy.ITEM),
    SUMMARY_ACTION("by_action", Summary.GroupBy.ACTION),
    RAW("raw", null);

    private final String key;
    private final Summary.GroupBy groupBy;

    ViewMode(String key, Summary.GroupBy groupBy) {
        this.key = key;
        this.groupBy = groupBy;
    }

    public String label() {
        return Lang.str("cpg.mode." + this.key);
    }

    public String key() {
        return this.key;
    }

    public boolean isSummary() {
        return this.groupBy != null;
    }

    public Summary.GroupBy groupBy() {
        return this.groupBy;
    }

    public ViewMode next() {
        return values()[(this.ordinal() + 1) % values().length];
    }
}
