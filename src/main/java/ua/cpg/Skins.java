package ua.cpg;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;

public final class Skins {
    private static final Map<String, Supplier<PlayerSkin>> CACHE = new ConcurrentHashMap<>();
    private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
    private static final Executor LOOKUP_POOL = Executors.newFixedThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "cpg-skin-lookup");
        thread.setDaemon(true);
        return thread;
    });
    private static final Pattern VALID_NICK = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private static final Map<String, Skins.Resolved> RECENT = new ConcurrentHashMap<>();
    private static final long RECENT_TTL_MILLIS = 2000L;

    private Skins() {
    }

    public static PlayerSkin skin(String nick) {
        String key = nick.toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Skins.Resolved recent = RECENT.get(key);
        if (recent != null && now - recent.at() < 2000L) {
            return recent.skin();
        }

        PlayerSkin skin = resolveNow(nick, key);
        RECENT.put(key, new Skins.Resolved(skin, now));
        return skin;
    }

    private static PlayerSkin resolveNow(String nick, String key) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null) {
            PlayerInfo info = connection.getPlayerInfoIgnoreCase(nick);
            if (info != null) {
                SkinCache.remember(info.getProfile());
                return info.getSkin();
            }
        }

        Supplier<PlayerSkin> cached = CACHE.get(key);
        if (cached != null) {
            return cached.get();
        }

        GameProfile remembered = SkinCache.profileFor(nick);
        if (remembered != null) {
            Supplier<PlayerSkin> lookup = minecraft.getSkinManager().createLookup(remembered, false);
            CACHE.put(key, lookup);
            return lookup.get();
        }

        if (!FAILED.contains(key) && PENDING.add(key)) {
            LOOKUP_POOL.execute(() -> resolve(nick, key));
        }

        return DefaultPlayerSkin.get(SkinCache.offlineUuid(nick));
    }

    private static void resolve(String nick, String key) {
        try {
            UUID uuid = fetchUuid(nick);
            if (uuid != null) {
                Minecraft minecraft = Minecraft.getInstance();
                minecraft.execute(() -> {
                    Supplier<PlayerSkin> lookup = minecraft.getSkinManager().createLookup(new GameProfile(uuid, nick), true);
                    CACHE.put(key, lookup);
                });
                return;
            }

            FAILED.add(key);
        } catch (Exception e) {
            FAILED.add(key);
            return;
        } finally {
            PENDING.remove(key);
        }
    }

    private static UUID fetchUuid(String nick) throws Exception {
        if (!VALID_NICK.matcher(nick).matches()) {
            return null;
        }

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create("https://api.mojang.com/users/profiles/minecraft/" + nick))
            .timeout(Duration.ofSeconds(8L))
            .GET()
            .build();
        HttpResponse<String> response = Skins.Http.CLIENT.send(request, BodyHandlers.ofString());
        if (response.statusCode() == 200 && !response.body().isBlank()) {
            JsonElement parsed = JsonParser.parseString(response.body());
            if (!parsed.isJsonObject()) {
                return null;
            }

            JsonObject object = parsed.getAsJsonObject();
            return !object.has("id") ? null : undashed(object.get("id").getAsString());
        } else {
            return null;
        }
    }

    private static UUID undashed(String id) {
        return id.length() != 32
            ? null
            : UUID.fromString(id.substring(0, 8) + "-" + id.substring(8, 12) + "-" + id.substring(12, 16) + "-" + id.substring(16, 20) + "-" + id.substring(20));
    }

    private static final class Http {
        static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
    }

    private record Resolved(PlayerSkin skin, long at) {
    }
}
