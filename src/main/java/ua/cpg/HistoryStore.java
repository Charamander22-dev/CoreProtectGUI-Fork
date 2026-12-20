package ua.cpg;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class HistoryStore {
    private static final ExecutorService SAVE_POOL = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "cpg-history-save");
        thread.setDaemon(true);
        return thread;
    });
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = (new TypeToken<LinkedHashMap<String, List<StoredEntry>>>() {}).getType();
    private static History history;
    private static String loadedFor;
    private static boolean dirty;
    private static boolean readOnly;

    private HistoryStore() {
    }

    private static String serverKey() {
        return ServerScope.key();
    }

    private static Path file(String server) {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("coreprotectgui-data").resolve("history-" + server + ".json");
    }

    public static synchronized History get() {
        String server = serverKey();
        if (history != null && server.equals(loadedFor)) {
            return history;
        }

        queueSave(false);
        history = new History();
        loadedFor = server;
        readOnly = false;
        awaitWrites();

        try {
            Map<String, List<StoredEntry>> stored = read(file(server));
            if (stored != null) {
                history.load(stored);
            }
        } catch (IOException e) {
            readOnly = true;
        }

        return history;
    }

    static Map<String, List<StoredEntry>> read(Path path) throws IOException {
        return read(path, json -> (Map<String, List<StoredEntry>>)GSON.fromJson(json, TYPE));
    }

    static <T> T read(Path path, Function<String, T> parse) throws IOException {
        if (!Files.exists(path)) {
            return null;
        }

        try {
            return parse.apply(Files.readString(path, StandardCharsets.UTF_8));
        } catch (Exception e) {
            LOGGER.warn("[CPG] Could not read {}", path, e);
            Telemetry.error(e, "HistoryStore.read");
            if (keepAside(path)) {
                return null;
            } else {
                throw new IOException("Neither read nor kept aside: " + path, e);
            }
        }
    }

    static boolean keepAside(Path path) {
        Path backup = path.resolveSibling(path.getFileName() + ".unreadable-" + System.currentTimeMillis());

        try {
            Files.copy(path, backup);
            LOGGER.warn("[CPG] Kept the unreadable file at {}", backup);
            return true;
        } catch (Exception e) {
            LOGGER.warn("[CPG] Could not keep a copy of the unreadable file {}", path, e);
            Telemetry.error(e, "HistoryStore.keepAside");
            return false;
        }
    }

    static void writeAtomically(Path path, String text) throws IOException {
        Files.createDirectories(path.getParent());
        Path tmp = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);

        try {
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static void awaitWrites() {
        try {
            SAVE_POOL.submit(() -> {}).get();
        } catch (Exception e) {
            LOGGER.warn("[CPG] Gave up waiting for the history writer", e);
            Telemetry.error(e, "HistoryStore.drain");
        }
    }

    public static synchronized void forget() {
        queueSave(false);
        history = null;
        loadedFor = null;
    }

    public static synchronized void save() {
        queueSave(false);
    }

    public static synchronized void saveBeforeExit() {
        queueSave(true);
    }

    private static void queueSave(boolean blocking) {
        if (dirty && !readOnly && history != null && loadedFor != null) {
            dirty = false;
            history.prune(Config.get().historyMaxEntries);
            Map<String, List<StoredEntry>> snapshot = new LinkedHashMap<>();
            history.byBlock().forEach((block, rows) -> snapshot.put(block, new ArrayList<>((Collection<? extends StoredEntry>)rows)));
            Path path = file(loadedFor);
            Future<?> pending = SAVE_POOL.submit(() -> writeToDisk(path, snapshot));
            if (blocking) {
                try {
                    pending.get();
                } catch (Exception e) {
                    LOGGER.warn("[CPG] Could not wait for the lookup history save", e);
                    Telemetry.error(e, "HistoryStore.saveBeforeExit");
                }
            }
        }
    }

    private static void writeToDisk(Path path, Map<String, List<StoredEntry>> snapshot) {
        try {
            writeAtomically(path, GSON.toJson(snapshot));
        } catch (Exception e) {
            LOGGER.warn("[CPG] Could not save the lookup history", e);
            Telemetry.error(e, "HistoryStore.save");
        }
    }

    public static List<StoredEntry> toStored(Lookup lookup, List<Row> rows) {
        List<StoredEntry> result = new ArrayList<>();
        String world = worldName();

        for (Row row : rows) {
            if (row.hasExactTime()) {
                LogEntry entry = row.entry();
                String rowWorld = world;
                int x;
                int y;
                int z;
                if (row.hasLocation()) {
                    x = row.location().x();
                    y = row.location().y();
                    z = row.location().z();
                    if (!row.location().world().isEmpty()) {
                        rowWorld = row.location().world();
                    }
                } else {
                    if (lookup.header() == null || !lookup.header().located()) {
                        continue;
                    }

                    x = lookup.header().x();
                    y = lookup.header().y();
                    z = lookup.header().z();
                }

                result.add(
                    new StoredEntry(
                        row.exactTime(),
                        entry.cleanActor(),
                        entry.verb(),
                        entry.count(),
                        entry.rawId(),
                        entry.added(),
                        rowWorld,
                        x,
                        y,
                        z,
                        entry.grouped(),
                        Math.max(0L, row.ageInstant())
                    )
                );
            }
        }

        return result;
    }

    private static String worldName() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? "world" : minecraft.level.dimension().identifier().toString();
    }

    public static int remember(Lookup lookup) {
        if (!Config.get().keepHistory) {
            return -1;
        }

        List<StoredEntry> stored = toStored(lookup, lookup.rows());
        if (stored.isEmpty()) {
            return -1;
        }

        int added = get().merge(stored);
        if (added > 0 || history.upgraded() > 0) {
            dirty = true;
        }

        if (!Config.get().keepInMemory) {
            save();
            forget();
        }

        return added;
    }

    public static List<String> knownActors() {
        return get().knownActors();
    }

    public static List<StoredEntry> forLookup(Lookup lookup) {
        if (lookup.header() != null && lookup.header().located()) {
            CoProtParser.Header header = lookup.header();
            String key = worldName() + ":" + header.x() + ":" + header.y() + ":" + header.z();
            return get().nearBlock(key, header.x(), header.y(), header.z());
        } else {
            return List.of();
        }
    }
}
