package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Templates {
    public static final List<String> COMMANDS = List.of("lookup", "rollback", "restore", "purge");
    private static final Map<String, List<Templates.Built>> CATALOGUE = Map.of(
        "lookup",
        List.of(
            new Templates.Built("recent_grief", new Templates.Saved("1h", "block", "20", List.of(), List.of(), List.of()), false),
            new Templates.Built("container_theft", new Templates.Saved("1d", "container", "30", List.of(), List.of(), List.of()), false),
            new Templates.Built("player_day", new Templates.Saved("1d", "", "", List.of(), List.of(), List.of()), true),
            new Templates.Built(
                "diamond_mining",
                new Templates.Saved("7d", "-block", "", List.of(), List.of("diamond_ore", "deepslate_diamond_ore", "ancient_debris"), List.of()),
                false
            ),
            new Templates.Built("fire_and_spills", new Templates.Saved("1d", "block", "30", List.of(), List.of("fire", "lava", "water"), List.of()), false),
            new Templates.Built("chat_and_commands", new Templates.Saved("6h", "chat", "", List.of(), List.of(), List.of()), true),
            new Templates.Built(
                "chest_global",
                new Templates.Saved("30d", "block", "#global", List.of(), List.of("chest", "trapped_chest", "barrel", "shulker_box", "ender_chest"), List.of()),
                false
            ),
            new Templates.Built("container_global_player", new Templates.Saved("30d", "container", "#global", List.of(), List.of(), List.of()), true)
        ),
        "rollback",
        List.of(
            new Templates.Built("undo_nearby", new Templates.Saved("1h", "block", "20", List.of(), List.of(), List.of()), false),
            new Templates.Built("undo_player", new Templates.Saved("1h", "", "", List.of(), List.of(), List.of()), true),
            new Templates.Built("undo_player_blocks", new Templates.Saved("2h", "block", "", List.of(), List.of(), List.of()), true),
            new Templates.Built("undo_spills", new Templates.Saved("1h", "block", "20", List.of(), List.of("fire", "lava", "water"), List.of()), false),
            new Templates.Built("undo_container_taking", new Templates.Saved("2h", "-container", "", List.of(), List.of(), List.of()), true)
        ),
        "restore",
        List.of(
            new Templates.Built("redo_nearby", new Templates.Saved("1h", "block", "20", List.of(), List.of(), List.of()), false),
            new Templates.Built("redo_player", new Templates.Saved("1h", "", "", List.of(), List.of(), List.of()), true),
            new Templates.Built("redo_here", new Templates.Saved("1h", "", "10", List.of(), List.of(), List.of()), false)
        ),
        "purge",
        List.of(
            new Templates.Built("purge_30d", Templates.Saved.purge("30d", "", false, List.of()), false),
            new Templates.Built("purge_90d", Templates.Saved.purge("90d", "", true, List.of()), false),
            new Templates.Built("purge_year", Templates.Saved.purge("365d", "", true, List.of()), false)
        )
    );
    private static final int HISTORY_LIMIT = 20;

    private Templates() {
    }

    private static List<Templates.Built> catalogueOf(String verb) {
        return CATALOGUE.getOrDefault(verb, List.of());
    }

    public static List<Templates.Template> builtIn(String verb) {
        List<Templates.Template> out = new ArrayList<>();

        for (Templates.Built built : catalogueOf(verb)) {
            out.add(new Templates.Template(Lang.str("cpg.commands.template." + built.key()), built.filters().copy(), false));
        }

        return out;
    }

    static List<Templates.Saved> builtInFilters(String verb) {
        List<Templates.Saved> out = new ArrayList<>();

        for (Templates.Built built : catalogueOf(verb)) {
            out.add(built.filters().copy());
        }

        return out;
    }

    static long builtInNeedingAPlayer(String verb) {
        return catalogueOf(verb).stream().filter(Templates.Built::needsPlayer).count();
    }

    private static Map<String, Templates.Saved> bucket(String verb) {
        return Config.get().templatesByCommand.computeIfAbsent(verb, key -> new LinkedHashMap<>());
    }

    public static List<Templates.Template> saved(String verb) {
        List<Templates.Template> out = new ArrayList<>();
        bucket(verb).forEach((name, filters) -> out.add(new Templates.Template(name, filters.sane().copy(), true)));
        return out;
    }

    public static void save(String verb, String name, Templates.Saved filters) {
        String trimmed = name.strip();
        if (!trimmed.isEmpty()) {
            bucket(verb).put(trimmed, filters.copy());
            Config.get().save();
        }
    }

    public static void delete(String verb, String name) {
        if (bucket(verb).remove(name) != null) {
            Config.get().save();
        }
    }

    private static List<Templates.Recent> historyBucket(String verb) {
        return Config.get().historyByCommand.computeIfAbsent(verb, key -> new ArrayList<>());
    }

    public static void remember(String verb, Templates.Saved filters) {
        List<Templates.Recent> history = historyBucket(verb);
        Templates.Recent entry = new Templates.Recent(filters);
        if (!history.isEmpty()) {
            Templates.Recent top = history.get(0).sane();
            if (preview(verb, top.filters).equals(preview(verb, filters))) {
                top.at = entry.at;
                Config.get().save();
                return;
            }
        }

        history.add(0, entry);

        while (history.size() > 20) {
            history.remove(history.size() - 1);
        }

        Config.get().save();
    }

    public static List<Templates.Recent> history(String verb) {
        List<Templates.Recent> out = new ArrayList<>();

        for (Templates.Recent entry : historyBucket(verb)) {
            out.add(entry.sane());
        }

        return out;
    }

    public static void clearHistory(String verb) {
        if (!historyBucket(verb).isEmpty()) {
            historyBucket(verb).clear();
            Config.get().save();
        }
    }

    public static Map<String, String> params(String verb, Templates.Saved filters) {
        Map<String, String> params = new LinkedHashMap<>();
        if ("purge".equals(verb)) {
            params.put("t", filters.time);
            params.put("r", filters.world.isEmpty() ? "" : "#" + filters.world);
            params.put("i", String.join(",", filters.include));
            return params;
        } else {
            params.put("u", String.join(",", filters.users));
            params.put("t", filters.time);
            params.put("r", filters.radius);
            params.put("a", filters.action);
            params.put("i", String.join(",", filters.include));
            params.put("e", String.join(",", filters.exclude));
            return params;
        }
    }

    public static String preview(String verb, Templates.Saved filters) {
        return AdminCommand.build(verb, params(verb, filters), hashtags(verb, filters)).command();
    }

    public static List<String> hashtags(String verb, Templates.Saved filters) {
        if ("purge".equals(verb)) {
            return filters.optimize ? List.of("optimize") : List.of();
        } else {
            return List.copyOf(filters.flags == null ? List.of() : filters.flags);
        }
    }

    private record Built(String key, Templates.Saved filters, boolean needsPlayer) {
    }

    public static final class Recent {
        public long at;
        public Templates.Saved filters = new Templates.Saved();

        public Recent() {
        }

        Recent(Templates.Saved filters) {
            this.filters = filters.copy();
            this.at = System.currentTimeMillis();
        }

        Templates.Recent sane() {
            this.filters = this.filters == null ? new Templates.Saved() : this.filters.sane();
            return this;
        }
    }

    public static final class Saved {
        public String time = "";
        public List<String> users = new ArrayList<>();
        public String action = "";
        public List<String> include = new ArrayList<>();
        public List<String> exclude = new ArrayList<>();
        public String radius = "";
        public List<String> flags = new ArrayList<>();
        public String world = "";
        public boolean optimize;

        public Saved() {
        }

        Saved(String time, String action, String radius, List<String> users, List<String> include, List<String> exclude) {
            this.time = time;
            this.action = action;
            this.radius = radius;
            this.users = new ArrayList<>(users);
            this.include = new ArrayList<>(include);
            this.exclude = new ArrayList<>(exclude);
        }

        static Templates.Saved purge(String time, String world, boolean optimize, List<String> include) {
            Templates.Saved saved = new Templates.Saved(time, "", "", List.of(), include, List.of());
            saved.world = world;
            saved.optimize = optimize;
            return saved;
        }

        public Templates.Saved copy() {
            Templates.Saved copy = new Templates.Saved(this.time, this.action, this.radius, this.users, this.include, this.exclude);
            copy.world = this.world;
            copy.optimize = this.optimize;
            copy.flags = new ArrayList<>(this.flags);
            return copy;
        }

        Templates.Saved sane() {
            this.time = this.time == null ? "" : this.time;
            this.action = this.action == null ? "" : this.action;
            this.radius = this.radius == null ? "" : this.radius;
            this.world = this.world == null ? "" : this.world;
            this.users = this.users == null ? new ArrayList<>() : this.users;
            this.include = this.include == null ? new ArrayList<>() : this.include;
            this.exclude = this.exclude == null ? new ArrayList<>() : this.exclude;
            this.flags = this.flags == null ? new ArrayList<>() : this.flags;
            return this;
        }
    }

    public record Template(String name, Templates.Saved filters, boolean saved) {
    }
}
