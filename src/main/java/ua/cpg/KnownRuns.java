package ua.cpg;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class KnownRuns {
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final int MAX_RUNS = 64;
    static final int MAX_STORED_ROWS = 20000;
    private static final LinkedHashMap<String, KnownRuns.Run> RUNS = new LinkedHashMap<String, KnownRuns.Run>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Entry<String, KnownRuns.Run> eldest) {
            return this.size() > 64;
        }
    };
    private static final Pattern AROUND_PLAYER = Pattern.compile("(^|\\s)(r|radius):\\d|^(co|core|coreprotect) near\\b");
    private static final Pattern MOVING = Pattern.compile("\\|asked (.*\\s)?(t|time):");
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "cpg-runs-save");
        thread.setDaemon(true);
        return thread;
    });
    private static final AtomicReference<Runnable> PENDING = new AtomicReference<>();
    private static String loadedFor;

    private KnownRuns() {
    }

    static String key(Lookup lookup, String server, String standing) {
        if (lookup == null) {
            return null;
        }

        String asked = lookup.asked();
        String question;
        if (asked != null && !asked.isBlank()) {
            String command = asked.strip().replaceFirst("^/+", "").replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
            question = "asked " + command + (AROUND_PLAYER.matcher(command).find() ? " @" + standing : "");
        } else {
            CoProtParser.Header header = lookup.header();
            if (header == null || !header.located()) {
                return null;
            }

            question = "block " + header.type() + "@" + header.x() + "," + header.y() + "," + header.z();
        }

        return server + "|" + question;
    }

    static void remember(String key, PageSet pages, int total) {
        if (key != null && pages != null && fromFirstPage(pages)) {
            KnownRuns.Run held = RUNS.get(key);
            if (held == null || held.pages() == pages || held.pages().rows().size() <= pages.rows().size()) {
                RUNS.put(key, new KnownRuns.Run(pages, total));
            }
        }
    }

    static KnownRuns.Fill fill(String key, PageSet pages, int number, int lastPage, List<Row> page) {
        KnownRuns.Run run = key == null ? null : RUNS.get(key);
        if (run != null && run.pages() != pages && !page.isEmpty()) {
            List<Row> known = run.pages().rows();
            int start = find(known, page);
            if (start < 0) {
                return null;
            }

            int last = start + page.size() - 1;
            int whole = Math.min((known.size() - 1 - last) / page.size(), lastPage - number - 1);
            if (whole <= 0) {
                return null;
            }

            List<Row> rest = known.subList(last + 1, last + 1 + whole * page.size());
            boolean holdsDeeper = pages.loadedPages().stream().anyMatch(heldx -> heldx > number);
            Set<String> held = new HashSet<>();
            if (holdsDeeper) {
                for (Row row : pages.rows()) {
                    if (row.identity() != null) {
                        held.add(row.identity());
                    }
                }
            }

            List<Row> added = new ArrayList<>();

            for (Row row : rest) {
                if (!holdsDeeper || row.identity() == null || !held.contains(row.identity())) {
                    added.add(row);
                }
            }

            pages.addKnown(added, number + 1, whole);
            return new KnownRuns.Fill(added, whole);
        } else {
            return null;
        }
    }

    static KnownRuns.Fill fresh(String key, PageSet pages, List<Row> first, int total) {
        KnownRuns.Run run = key == null ? null : RUNS.get(key);
        if (run != null && run.pages() != pages && !first.isEmpty() && total > 1) {
            List<Row> known = run.pages().rows();
            int size = first.size();
            boolean moving = MOVING.matcher(key).find();

            for (int added = 0; added < size; added++) {
                if (startsWith(known, first.subList(added, size))) {
                    List<Row> rest = known.subList(size - added, known.size());
                    int count;
                    if (added == 0 && !moving && total == run.total()) {
                        count = run.pages().pageCount() - 1;
                    } else {
                        count = Math.min(rest.size() / size, total - 1 - (moving ? 1 : 0));
                        rest = rest.subList(0, Math.max(0, count) * size);
                    }

                    if (count <= 0) {
                        return null;
                    }

                    List<Row> taken = new ArrayList<>(rest);
                    pages.addKnown(taken, 2, count);
                    return new KnownRuns.Fill(taken, count);
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private static boolean startsWith(List<Row> run, List<Row> rows) {
        return rows.size() <= run.size() && find(run.subList(0, rows.size()), rows) == 0;
    }

    private static int find(List<Row> run, List<Row> page) {
        label27:
        for (int start = 0; start + page.size() <= run.size(); start++) {
            for (int i = 0; i < page.size(); i++) {
                String id = page.get(i).identity();
                if (id == null || !id.equals(run.get(start + i).identity())) {
                    continue label27;
                }
            }

            return start;
        }

        return -1;
    }

    private static boolean fromFirstPage(PageSet pages) {
        Set<Integer> loaded = pages.loadedPages();
        if (loaded.size() < 2) {
            return false;
        }

        for (int page = 1; page <= loaded.size(); page++) {
            if (!loaded.contains(page)) {
                return false;
            }
        }

        return true;
    }

    static void clear() {
        RUNS.clear();
        loadedFor = null;
    }

    private static Path file(String scope) {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("coreprotectgui-data").resolve("runs-" + scope + ".json");
    }

    private static DynamicOps<JsonElement> ops() {
        Minecraft minecraft = Minecraft.getInstance();
        return (DynamicOps<JsonElement>)(minecraft.level != null
            ? minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE)
            : JsonOps.INSTANCE);
    }

    static void load() {
        if (Config.get().keepHistory) {
            String scope = ServerScope.key();
            if (!scope.equals(loadedFor)) {
                loadedFor = scope;
                awaitWrites();
                read(file(scope), ops(), CoreProtectGui.currentServer()).forEach(RUNS::putIfAbsent);
            }
        }
    }

    static void save() {
        if (Config.get().keepHistory && loadedFor != null && loadedFor.equals(ServerScope.key())) {
            Path path = file(loadedFor);
            List<KnownRuns.Saved> snapshot = snapshot(CoreProtectGui.currentServer() + "|");
            DynamicOps<JsonElement> ops = ops();
            if (PENDING.getAndSet(() -> write(path, snapshot, ops)) == null) {
                WRITER.submit(() -> {
                    Runnable job = PENDING.getAndSet(null);
                    if (job != null) {
                        job.run();
                    }
                });
            }
        }
    }

    static void saveBeforeExit() {
        awaitWrites();
    }

    private static void awaitWrites() {
        try {
            WRITER.submit(() -> {}).get();
        } catch (Exception e) {
            LOGGER.warn("[CPG] Gave up waiting for the page cache writer", e);
        }
    }

    private static List<KnownRuns.Saved> snapshot(String prefix) {
        List<KnownRuns.Saved> newestFirst = new ArrayList<>();
        int rows = 0;

        for (Entry<String, KnownRuns.Run> entry : RUNS.reversed().entrySet()) {
            PageSet pages = entry.getValue().pages();
            if (entry.getKey().startsWith(prefix) && storable(pages.rows())) {
                rows += pages.rows().size();
                if (rows > 20000) {
                    break;
                }

                newestFirst.add(new KnownRuns.Saved(entry.getKey(), entry.getValue().total(), pages.pageCount(), new ArrayList<>(pages.rows())));
            }
        }

        return newestFirst.reversed();
    }

    private static boolean storable(List<Row> rows) {
        for (Row row : rows) {
            if (row.line() == null || row.identity() == null) {
                return false;
            }
        }

        return true;
    }

    private static void write(Path path, List<KnownRuns.Saved> runs, DynamicOps<JsonElement> ops) {
        try {
            HistoryStore.writeAtomically(path, encode(runs, ops));
        } catch (Exception e) {
            LOGGER.warn("[CPG] Could not save the page cache", e);
        }
    }

    static String encode(List<KnownRuns.Saved> runs, DynamicOps<JsonElement> ops) {
        JsonArray all = new JsonArray();

        for (KnownRuns.Saved run : runs) {
            JsonArray rows = new JsonArray();

            for (Row row : run.rows()) {
                JsonObject stored = new JsonObject();
                stored.add("c", component(row.line(), ops));
                if (row.locationLine() != null) {
                    stored.add("l", component(row.locationLine(), ops));
                }

                stored.addProperty("a", row.ageInstant());
                rows.add(stored);
            }

            JsonObject stored = new JsonObject();
            stored.addProperty("key", run.key());
            stored.addProperty("total", run.total());
            stored.addProperty("pages", run.pages());
            stored.add("rows", rows);
            all.add(stored);
        }

        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("runs", all);
        return root.toString();
    }

    private static JsonElement component(Component line, DynamicOps<JsonElement> ops) {
        return (JsonElement)ComponentSerialization.CODEC.encodeStart(ops, line).getOrThrow();
    }

    static Map<String, KnownRuns.Run> read(Path path, DynamicOps<JsonElement> ops, String server) {
        if (!Files.exists(path)) {
            return Map.of();
        }

        try {
            return decode(Files.readString(path, StandardCharsets.UTF_8), ops, server);
        } catch (Exception e) {
            LOGGER.warn("[CPG] Ignored the unreadable page cache {}", path, e);
            return Map.of();
        }
    }

    static Map<String, KnownRuns.Run> decode(String text, DynamicOps<JsonElement> ops, String server) {
        Map<String, KnownRuns.Run> runs = new LinkedHashMap<>();

        for (JsonElement element : JsonParser.parseString(text).getAsJsonObject().getAsJsonArray("runs")) {
            JsonObject stored = element.getAsJsonObject();
            List<Row> rows = new ArrayList<>();

            for (JsonElement line : stored.getAsJsonArray("rows")) {
                Row row = row(line.getAsJsonObject(), ops);
                if (row == null) {
                    break;
                }

                rows.add(row);
            }

            int count = stored.get("pages").getAsInt();
            if (rows.size() == stored.getAsJsonArray("rows").size() && count >= 2) {
                PageSet pages = new PageSet(null, server, System.currentTimeMillis());
                pages.addKnown(rows, 1, count);
                runs.put(stored.get("key").getAsString(), new KnownRuns.Run(pages, stored.get("total").getAsInt()));
            }
        }

        return runs;
    }

    private static Row row(JsonObject stored, DynamicOps<JsonElement> ops) {
        try {
            Component line = (Component)ComponentSerialization.CODEC.parse(ops, stored.get("c")).getOrThrow();
            Component location = stored.has("l") ? (Component)ComponentSerialization.CODEC.parse(ops, stored.get("l")).getOrThrow() : null;
            Row row = CoreProtectGui.reparse(line, location, stored.get("a").getAsLong());
            return row != null && row.identity() != null ? row : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    record Fill(List<Row> rows, int pages) {
    }

    record Run(PageSet pages, int total) {
    }

    record Saved(String key, int total, int pages, List<Row> rows) {
    }
}
