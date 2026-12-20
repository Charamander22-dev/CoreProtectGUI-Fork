package ua.cpg;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;

final class Recorder {
    private static final long START = System.currentTimeMillis();
    private static final BufferedWriter OUT = open(System.getProperty("cpg.record"));
    private static long tick;
    private static String screen = "?";
    private static String server = "?";
    private static final Map<String, String> SERVER_LABELS = new HashMap<>();

    private Recorder() {
    }

    private static BufferedWriter open(String file) {
        if (file != null && !file.isBlank()) {
            try {
                Path path = Path.of(file).toAbsolutePath();
                if (path.getParent() != null) {
                    Files.createDirectories(path.getParent());
                }

                return Files.newBufferedWriter(path, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException | RuntimeException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    static void tick() {
        if (OUT != null) {
            try {
                tick++;
                server();
                screen();
                if (tick % 20L == 0L) {
                    synchronized (Recorder.class) {
                        OUT.flush();
                    }
                }
            } catch (IOException | RuntimeException var3) {
            }
        }
    }

    private static void screen() {
        try {
            Object open = Mc.screen();
            String name = open == null ? null : open.getClass().getSimpleName();
            if (!Objects.equals(name, screen)) {
                screen = name;
                JsonObject event = event("screen");
                event.addProperty("name", name);
                write(event);
            }
        } catch (RuntimeException var3) {
        }
    }

    static void message(Component message, boolean overlay) {
        if (OUT != null) {
            server();
            screen();
            JsonObject event = event("msg");
            event.addProperty("overlay", overlay);

            try {
                Minecraft minecraft = Minecraft.getInstance();
                DynamicOps<JsonElement> ops = (DynamicOps<JsonElement>)(minecraft.level != null
                    ? minecraft.level.registryAccess().createSerializationContext(JsonOps.INSTANCE)
                    : JsonOps.INSTANCE);
                event.add("c", (JsonElement)ComponentSerialization.CODEC.encodeStart(ops, message).getOrThrow());
            } catch (RuntimeException e) {
                event.addProperty("err", String.valueOf(e));
            }

            event.addProperty("text", message.getString());
            write(event);
        }
    }

    static void expect(String command) {
        if (OUT != null) {
            screen();
            JsonObject event = event("expect");
            event.addProperty("cmd", command);
            write(event);
        }
    }

    static void help() {
        if (OUT != null) {
            screen();
            write(event("help"));
        }
    }

    static void sent(String command) {
        if (OUT != null) {
            JsonObject event = event("sent");
            event.addProperty("cmd", command);
            write(event);
        }
    }

    static void opened(String window, String detail) {
        if (OUT != null) {
            JsonObject event = event("opened");
            event.addProperty("window", window);
            event.addProperty("detail", detail);
            write(event);
        }
    }

    private static void server() {
        String now = CoreProtectGui.currentServer();
        if (!Objects.equals(now, server)) {
            server = now;
            JsonObject event = new JsonObject();
            event.addProperty("kind", "server");
            event.addProperty("id", now == null ? null : SERVER_LABELS.computeIfAbsent(now, ip -> "server-" + (SERVER_LABELS.size() + 1)));
            write(event);
        }
    }

    private static JsonObject event(String kind) {
        JsonObject event = new JsonObject();
        event.addProperty("t", tick);
        event.addProperty("ms", System.currentTimeMillis() - START);
        event.addProperty("kind", kind);
        return event;
    }

    private static synchronized void write(JsonObject event) {
        try {
            OUT.write(event.toString());
            OUT.newLine();
        } catch (IOException var2) {
        }
    }

    static {
        if (OUT != null) {
            Config config = Config.get();
            JsonObject settings = new JsonObject();
            settings.addProperty("autoOpen", config.autoOpen);
            settings.addProperty("suppressChat", config.suppressChat);
            settings.addProperty("translateStatusLines", config.translateStatusLines);
            settings.addProperty("keepInMemory", config.keepInMemory);
            settings.addProperty("keepHistory", config.keepHistory);
            settings.addProperty("requestGapTicks", config.requestGapTicks);
            settings.addProperty("stopAtKnownPages", config.stopAtKnownPages);
            settings.addProperty("autoLoadBlock", config.autoLoadBlock);
            settings.addProperty("autoLoadContainer", config.autoLoadContainer);
            settings.addProperty("autoLoadLookup", config.autoLoadLookup);
            settings.addProperty("autoLoadNear", config.autoLoadNear);
            settings.addProperty("autoLoadOther", config.autoLoadOther);
            settings.addProperty("headerKeyword", config.headerKeyword);
            JsonObject meta = new JsonObject();
            meta.addProperty("kind", "meta");
            meta.addProperty("loader", Platform.loader());
            meta.addProperty("mod", Platform.modVersion());
            meta.add("config", settings);
            write(meta);
        }
    }
}
