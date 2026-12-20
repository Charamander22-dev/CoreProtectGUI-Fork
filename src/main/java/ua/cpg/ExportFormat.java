package ua.cpg;

public enum ExportFormat {
    TXT("txt", "txt"),
    CSV("csv", "csv"),
    JSON("json", "json"),
    MARKDOWN("md", "md"),
    HTML("html", "html");

    private final String key;
    private final String extension;

    ExportFormat(String key, String extension) {
        this.key = key;
        this.extension = extension;
    }

    public String label() {
        return Lang.str("cpg.format." + this.key);
    }

    public String extension() {
        return this.extension;
    }

    public ExportFormat next() {
        return values()[(this.ordinal() + 1) % values().length];
    }

    public static ExportFormat byName(String name) {
        for (ExportFormat format : values()) {
            if (format.name().equalsIgnoreCase(name)) {
                return format;
            }
        }

        return TXT;
    }
}
