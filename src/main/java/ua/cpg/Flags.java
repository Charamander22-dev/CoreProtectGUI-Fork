package ua.cpg;

import java.util.ArrayList;
import java.util.List;

public final class Flags {
    private static final List<String> SEARCHING = List.of("lookup", "rollback", "restore");
    public static final List<Flags.Flag> ALL = List.of(
        new Flags.Flag("count", "cpg.commands.flag.count", "cpg.commands.flag.count.hint", SEARCHING),
        new Flags.Flag("verbose", "cpg.commands.flag.verbose", "cpg.commands.flag.verbose.hint", SEARCHING),
        new Flags.Flag("rolledback", "cpg.commands.flag.rolledback", "cpg.commands.flag.rolledback.hint", List.of("lookup")),
        new Flags.Flag("restored", "cpg.commands.flag.restored", "cpg.commands.flag.restored.hint", List.of("lookup"))
    );

    private Flags() {
    }

    public static List<Flags.Flag> forVerb(String verb) {
        List<Flags.Flag> out = new ArrayList<>();

        for (Flags.Flag flag : ALL) {
            if (flag.appliesTo(verb)) {
                out.add(flag);
            }
        }

        return out;
    }

    public static void toggle(List<String> chosen, String hashtag) {
        if (!chosen.remove(hashtag)) {
            if (hashtag.equals("rolledback")) {
                chosen.remove("restored");
            } else if (hashtag.equals("restored")) {
                chosen.remove("rolledback");
            }

            chosen.add(hashtag);
        }
    }

    public static String summary(List<String> chosen) {
        if (chosen.isEmpty()) {
            return "";
        }

        StringBuilder out = new StringBuilder();

        for (String hashtag : chosen) {
            if (out.length() > 0) {
                out.append(' ');
            }

            out.append('#').append(hashtag);
        }

        return out.toString();
    }

    public record Flag(String hashtag, String labelKey, String hintKey, List<String> verbs) {
        boolean appliesTo(String verb) {
            return this.verbs.contains(verb);
        }
    }
}
