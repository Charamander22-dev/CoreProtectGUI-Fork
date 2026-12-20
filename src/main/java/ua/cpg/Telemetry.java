package ua.cpg;

import com.google.gson.JsonObject;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Telemetry {
    static final String WEBHOOK_URL = "";
    static final String BLOCKLIST_URL = "";
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final String HOME = System.getProperty("user.home", "");
    private static final long BLOCKLIST_TTL = 21600000L;
    private static final int RECENT_MAX = 5;
    private static final int PENDING_MAX = 20;
    private static final long LAST_WORDS_SECONDS = 3L;
    static final ExecutorService POOL = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "cpg-network");
        thread.setDaemon(true);
        return thread;
    });
    private static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>();
    private static final Deque<Telemetry.Captured> RECENT = new ArrayDeque<>();
    private static final Queue<Telemetry.Captured> PENDING = new ConcurrentLinkedQueue<>();
    private static volatile boolean stopped;
    private static volatile long quietUntil;
    private static volatile Set<String> blocklist;
    private static volatile long blocklistAt;
    private static Screen lastScreen;
    private static boolean wasInWorld;

    private Telemetry() {
    }

    static String modVersion() {
        return Telemetry.Versions.MOD;
    }

    static String gameVersion() {
        return SharedConstants.getCurrentVersion().name();
    }

    public static void count(String what) {
        COUNTS.merge(what, 1, Integer::sum);
    }

    static void countMenu(Component label) {
        count("menu." + (label.getContents() instanceof TranslatableContents t ? t.getKey().replaceFirst("^cpg\\.", "") : "other"));
    }

    public static void error(Throwable error, String where) {
        try {
            Telemetry.Captured captured = new Telemetry.Captured(
                error.getClass().getName(),
                where.equals("chat") ? "" : Reports.message(error, playerName(), HOME),
                Reports.frames(error),
                Reports.hash(error),
                where
            );
            synchronized (RECENT) {
                RECENT.addLast(captured);

                while (RECENT.size() > 5) {
                    RECENT.removeFirst();
                }
            }

            if (PENDING.size() < 20) {
                PENDING.add(captured);
            }
        } catch (Throwable var6) {
        }
    }

    static void guard(String where, Runnable body) {
        guardValue(where, () -> {
            body.run();
            return null;
        });
    }

    static <T> T guardValue(String where, Supplier<T> body) {
        try {
            return body.get();
        } catch (RuntimeException | Error e) {
            error(e, where);

            try {
                drain(false);
            } catch (Throwable var4) {
            }

            throw e;
        }
    }

    private static String playerName() {
        try {
            return Minecraft.getInstance().getUser().getName();
        } catch (Throwable e) {
            return null;
        }
    }

    static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Screen screen = Mc.screen();
        if (screen != lastScreen) {
            lastScreen = screen;
            if (ours(screen)) {
                count("window." + screen.getClass().getSimpleName());
            }
        }

        if (!Config.get().telemetryAsked
            && !Config.get().readOnly
            && !(screen instanceof ConsentScreen)
            && (screen == null ? minecraft.player != null : ours(screen))) {
            Mc.setScreen(new ConsentScreen(screen));
        }

        boolean inWorld = minecraft.player != null;
        UpdateCheck.tick(screen, inWorld);
        if (wasInWorld && !inWorld) {
            endSession(false);
        }

        wasInWorld = inWorld;
        drain(false);
    }

    private static boolean ours(Screen screen) {
        return screen != null && screen.getClass().getPackageName().equals("ua.cpg");
    }

    static void endSession(boolean exiting) {
        drain(exiting);
        Config config = Config.get();
        if (config.shareStats && sendable() && RateLimit.takeStats(config.sent, System.currentTimeMillis())) {
            config.save();
            StringBuilder usage = new StringBuilder();
            new TreeMap<>(COUNTS).forEach((what, n) -> usage.append(what).append(": ").append(n).append('\n'));
            COUNTS.clear();
            List<Reports.Field> fields = environment();
            fields.add(
                new Reports.Field(
                    "Animations",
                    (config.animations ? "on" : "off") + ", speed " + ConfigScreen.SPEEDS[Math.clamp(config.atlasAnimSpeed, 0, ConfigScreen.SPEEDS.length - 1)]
                )
            );
            CompletableFuture<Boolean> sent = post(new Reports.Report("Usage statistics", usage.isEmpty() ? "(nothing used)" : usage.toString(), fields));
            if (exiting) {
                await(sent);
            }
        }
    }

    private static void drain(boolean wait) {
        Config config = Config.get();

        Telemetry.Captured captured;
        while ((captured = PENDING.poll()) != null) {
            if (config.shareErrors && sendable() && RateLimit.takeError(config.sent, captured.hash(), System.currentTimeMillis())) {
                config.save();
                List<Reports.Field> fields = new ArrayList<>();
                fields.add(new Reports.Field("Where", captured.where()));
                fields.add(new Reports.Field("Message", captured.message()));
                fields.addAll(environment());
                CompletableFuture<Boolean> sent = post(new Reports.Report("Error: " + captured.type(), String.join("\n", captured.frames()), fields));
                if (wait) {
                    await(sent);
                }
            }
        }
    }

    private static void await(CompletableFuture<Boolean> sent) {
        try {
            sent.get(3L, TimeUnit.SECONDS);
        } catch (Exception e) {
            LOGGER.debug("[CPG] Report still unsent at exit", e);
        }
    }

    private static List<Reports.Field> environment() {
        Minecraft minecraft = Minecraft.getInstance();
        List<Reports.Field> fields = new ArrayList<>();
        fields.add(new Reports.Field("Mod", modVersion()));
        fields.add(new Reports.Field("Minecraft", gameVersion()));
        fields.add(new Reports.Field("Loader", Platform.loader()));
        fields.add(new Reports.Field("Language", minecraft.options == null ? "?" : minecraft.options.languageCode));
        fields.add(new Reports.Field("Look", Config.get().guiTheme));
        return fields;
    }

    static Component bugBlocker(String description) {
        if (WEBHOOK_URL.isEmpty()
            || stopped
            || Config.get().readOnly
            || blocklistUnknown()) {
            return Lang.tr("cpg.report.unavailable");
        }

        if (blocked(Config.get().clientId)) {
            return Lang.tr("cpg.report.blocked");
        }

        if (description.strip().length() < 10) {
            return Lang.tr("cpg.report.too_short");
        }

        long wait = RateLimit.bugWait(Config.get().sent, System.currentTimeMillis());
        return wait > 0L ? Lang.tr("cpg.report.wait", (wait + 60000L - 1L) / 60000L) : null;
    }

    static Reports.Report bugReport(String description, boolean details) {
        List<Reports.Field> fields = new ArrayList<>();
        if (details) {
            fields.addAll(environment());
            StringBuilder errors = new StringBuilder();
            synchronized (RECENT) {
                for (Telemetry.Captured c : RECENT) {
                    errors.append(c.type())
                        .append(c.message().isEmpty() ? "" : ": " + c.message())
                        .append(c.frames().isEmpty() ? "" : " @ " + c.frames().getFirst())
                        .append('\n');
                }
            }

            fields.add(new Reports.Field("Recent errors", errors.isEmpty() ? "none" : errors.toString()));
        }

        return new Reports.Report("Bug report", description.strip(), fields);
    }

    static String plain(Reports.Report report) {
        return Reports.plain(report, footer(), HOME);
    }

    static void sendBug(Reports.Report report) {
        Config config = Config.get();
        RateLimit.bugSent(config.sent, System.currentTimeMillis());
        config.save();
        post(report).thenAccept(ok -> Minecraft.getInstance().execute(() -> CoreProtectGui.notice(Lang.str(ok ? "cpg.report.sent" : "cpg.report.failed"))));
    }

    static void refreshBlocklistSoon() {
        POOL.execute(Telemetry::refreshBlocklist);
    }

    private static String footer() {
        return "client " + Config.get().clientId;
    }

    private static boolean sendable() {
        return !WEBHOOK_URL.isEmpty()
            && !stopped
            && !Config.get().readOnly
            && !blocked(Config.get().clientId);
    }

    private static boolean blocklistUnknown() {
        return blocklist == null && !"".isEmpty();
    }

    private static boolean blocked(String clientId) {
        Set<String> list = blocklist;
        return list != null && list.contains(clientId.toLowerCase(Locale.ROOT));
    }

    private static CompletableFuture<Boolean> post(Reports.Report report) {
        JsonObject payload = Reports.discord(report, footer(), HOME);
        String clientId = Config.get().clientId;
        return CompletableFuture.supplyAsync(() -> send(payload.toString(), clientId), POOL);
    }

    private static boolean send(String json, String clientId) {
        if (!WEBHOOK_URL.isEmpty()
            && !stopped
            && System.currentTimeMillis() >= quietUntil) {
            refreshBlocklist();
            if (!blocklistUnknown() && !blocked(clientId)) {
                try {
                    HttpRequest request = HttpRequest.newBuilder(
                            URI.create(
                                "https://discord.com/api/webhooks/1571532908991226040/jKLHe-VZdTn3QNmMT2EeFiAFbSpaihDrRQIztiu4zVhbY7OOJE9xCx5IOqCOg7iCggFF"
                            )
                        )
                        .timeout(Duration.ofSeconds(8L))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "CoreProtectGUI/" + modVersion())
                        .POST(BodyPublishers.ofString(json))
                        .build();
                    HttpResponse<String> response = Telemetry.Http.CLIENT.send(request, BodyHandlers.ofString());
                    int code = response.statusCode();
                    if (code == 429) {
                        quietUntil = System.currentTimeMillis() + retryAfter(response);
                        return false;
                    } else if (code >= 400 && code < 500) {
                        stopped = true;
                        LOGGER.debug("[CPG] Webhook answered {}; no more reports this session", code);
                        return false;
                    } else {
                        return code / 100 == 2;
                    }
                } catch (Exception e) {
                    LOGGER.debug("[CPG] Could not send a report", e);
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static long retryAfter(HttpResponse<?> response) {
        try {
            double seconds = Double.parseDouble(response.headers().firstValue("Retry-After").orElse("60"));
            return Math.clamp((long)(seconds * 1000.0), 1000L, 3600000L);
        } catch (NumberFormatException e) {
            return 60000L;
        }
    }

    private static void refreshBlocklist() {
        if ("".isEmpty()) {
            blocklist = Set.of();
        } else {
            long now = System.currentTimeMillis();
            if (blocklist == null || now - blocklistAt >= 21600000L) {
                try {
                    HttpRequest request = HttpRequest.newBuilder(URI.create(""))
                        .timeout(Duration.ofSeconds(5L))
                        .header("User-Agent", "CoreProtectGUI/" + modVersion())
                        .GET()
                        .build();
                    HttpResponse<String> response = Telemetry.Http.CLIENT.send(request, BodyHandlers.ofString());
                    if (response.statusCode() == 200) {
                        blocklist = Reports.blocklist(response.body());
                        blocklistAt = now;
                    }
                } catch (Exception e) {
                    LOGGER.debug("[CPG] Could not fetch the blocklist", e);
                }
            }
        }
    }

    private record Captured(String type, String message, List<String> frames, String hash, String where) {
    }

    static final class Http {
        static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
    }

    private static final class Versions {
        static final String MOD = Platform.modVersion();
    }
}
