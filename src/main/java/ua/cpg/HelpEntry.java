package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record HelpEntry(String subcommand, String placeholder, String description, String rawLine) {
    private static final Pattern LINE = Pattern.compile("^/co\\s+(\\S+)(?:\\s+(<[^>]+>))?\\s+-\\s+(.+)$");
    private static final Set<String> KNOWN_SCREENS = Set.of("lookup", "rollback", "restore", "purge");
    private static final Set<String> BARE_RUNNABLE = Set.of("reload", "status");
    private static final Set<String> DESCRIBED = Set.of("lookup", "rollback", "restore", "purge", "reload", "status", "help", "inspect");

    public boolean opensScreen() {
        return this.subcommand != null && KNOWN_SCREENS.contains(this.subcommand);
    }

    public boolean runsBare() {
        return this.subcommand != null && BARE_RUNNABLE.contains(this.subcommand);
    }

    public String describe() {
        return this.subcommand != null && DESCRIBED.contains(this.subcommand) ? Lang.str("cpg.commands." + this.subcommand + ".hint") : this.description();
    }

    public static List<HelpEntry> parse(List<String> lines) {
        List<HelpEntry> entries = new ArrayList<>();

        for (String raw : lines) {
            String line = raw.strip();
            if (!line.isEmpty() && CoProtParser.parseHeader(line) == null && !CoProtParser.isFooter(line)) {
                Matcher m = LINE.matcher(line);
                if (m.matches()) {
                    entries.add(new HelpEntry(m.group(1).toLowerCase(Locale.ROOT), m.group(2), m.group(3), raw));
                } else {
                    entries.add(new HelpEntry(null, null, line, raw));
                }
            }
        }

        return entries;
    }
}
