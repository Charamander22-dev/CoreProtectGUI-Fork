package ua.cpg;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SkinCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = (new TypeToken<LinkedHashMap<String, SkinCache.Entry>>() {}).getType();
    private static final int MAX_ENTRIES = 500;
    private static final Map<String, SkinCache.Entry> ENTRIES = new ConcurrentHashMap<>();
    private static boolean loaded;
    private static boolean dirty;

    private SkinCache() {
    }

    private static Path file() {
        return Platform.configDir().resolve("cpg-skins.json");
    }

    private static synchronized void ensureLoaded() {
        if (!loaded) {
            loaded = true;
            Path path = file();
            if (Files.exists(path)) {
                try {
                    Map<String, SkinCache.Entry> stored = (Map<String, SkinCache.Entry>)GSON.fromJson(Files.readString(path, StandardCharsets.UTF_8), TYPE);
                    if (stored != null) {
                        ENTRIES.putAll(stored);
                    }
                } catch (Exception e) {
                    LOGGER.warn("[CPG] Could not read the skin cache", e);
                    Telemetry.error(e, "SkinCache.read");
                }
            }
        }
    }

    public static void remember(GameProfile profile) {
        if (profile != null && profile.name() != null) {
            ensureLoaded();
            PropertyMap properties = profile.properties();
            if (properties != null) {
                for (Property property : properties.get("textures")) {
                    if (property.value() != null && !property.value().isBlank()) {
                        String key = profile.name().toLowerCase(Locale.ROOT);
                        SkinCache.Entry existing = ENTRIES.get(key);
                        if (existing != null && property.value().equals(existing.textures)) {
                            existing.seen = System.currentTimeMillis();
                            existing.server = ServerScope.key();
                            return;
                        }

                        SkinCache.Entry entry = new SkinCache.Entry();
                        entry.name = profile.name();
                        entry.uuid = profile.id() == null ? null : profile.id().toString();
                        entry.textures = property.value();
                        entry.signature = property.signature();
                        entry.server = ServerScope.key();
                        entry.seen = System.currentTimeMillis();
                        ENTRIES.put(key, entry);
                        dirty = true;
                        return;
                    }
                }
            }
        }
    }

    public static GameProfile profileFor(String nick) {
        ensureLoaded();
        SkinCache.Entry entry = ENTRIES.get(nick.toLowerCase(Locale.ROOT));
        if (entry != null && entry.textures != null) {
            UUID uuid;
            try {
                uuid = entry.uuid == null ? offlineUuid(entry.name) : UUID.fromString(entry.uuid);
            } catch (IllegalArgumentException e) {
                uuid = offlineUuid(entry.name);
            }

            PropertyMap properties = new PropertyMap(
                ImmutableMultimap.of(
                    "textures", entry.signature == null ? new Property("textures", entry.textures) : new Property("textures", entry.textures, entry.signature)
                )
            );
            return new GameProfile(uuid, entry.name, properties);
        } else {
            return null;
        }
    }

    static UUID offlineUuid(String nick) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + nick).getBytes(StandardCharsets.UTF_8));
    }

    public static synchronized void saveIfDirty() {
        if (dirty) {
            dirty = false;

            try {
                trim();
                Path path = file();
                Files.createDirectories(path.getParent());
                Files.writeString(path, GSON.toJson(new LinkedHashMap<>(ENTRIES)), StandardCharsets.UTF_8);
            } catch (Exception e) {
                LOGGER.warn("[CPG] Could not save the skin cache", e);
                Telemetry.error(e, "SkinCache.save");
            }
        }
    }

    private static void trim() {
        if (ENTRIES.size() > 500) {
            ENTRIES.entrySet()
                .stream()
                .sorted((a, b) -> Long.compare(a.getValue().seen, b.getValue().seen))
                .limit(ENTRIES.size() - 500)
                .map(Map.Entry::getKey)
                .toList()
                .forEach(ENTRIES::remove);
        }
    }

    public static int size() {
        ensureLoaded();
        return ENTRIES.size();
    }

    public static List<String> knownNicks() {
        ensureLoaded();
        String here = ServerScope.key();
        return ENTRIES.values()
            .stream()
            .filter(entry -> here.equals(entry.server))
            .sorted((a, b) -> Long.compare(b.seen, a.seen))
            .map(entry -> entry.name)
            .filter(name -> name != null && !name.isBlank())
            .toList();
    }

    private static final class Entry {
        String name;
        String uuid;
        String textures;
        String signature;
        long seen;
        String server;
    }
}
