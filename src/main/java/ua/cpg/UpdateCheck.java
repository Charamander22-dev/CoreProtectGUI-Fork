package ua.cpg;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class UpdateCheck {
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    static final String PAGE = "https://www.curseforge.com/projects/1638702";
    private static final String VERSION_FILE = "https://gist.githubusercontent.com/Sbirioni/30b7e5800ef3523770d6a68bac425f66/raw/coreprotectgui-version.json";
    private static boolean started;
    private static volatile String foundVersion;
    private static volatile String foundPage;
    private static boolean toastShown;

    private UpdateCheck() {
    }

    static void tick(Screen screen, boolean inWorld) {
        boolean title = screen instanceof TitleScreen;
        if (title || inWorld) {
            maybeStart();
        }

        String version = foundVersion;
        if (version != null) {
            if (title && !toastShown) {
                toastShown = true;
                Mc.toast(Component.translatable("cpg.update.toast.title", version), Component.translatable("cpg.update.toast.body"), 10000L);
            }

            if (inWorld) {
                announce(version, foundPage);
            }
        }
    }

    static void maybeStart() {
        if (!started && Config.get().checkUpdates) {
            started = true;
            String running = Telemetry.modVersion();
            Telemetry.POOL
                .execute(
                    () -> {
                        try {
                            HttpRequest request = HttpRequest.newBuilder(
                                    URI.create("https://gist.githubusercontent.com/Sbirioni/30b7e5800ef3523770d6a68bac425f66/raw/coreprotectgui-version.json")
                                )
                                .timeout(Duration.ofSeconds(8L))
                                .header("User-Agent", "CoreProtectGUI/" + running + " (update check)")
                                .GET()
                                .build();
                            HttpResponse<String> response = Telemetry.Http.CLIENT.send(request, BodyHandlers.ofString());
                            if (response.statusCode() != 200) {
                                return;
                            }

                            JsonElement file = JsonParser.parseString(response.body());
                            String newest = newest(asList(file), running);
                            if (newest != null) {
                                String page = pageOf(file);
                                foundPage = page;
                                foundVersion = newest;
                            }
                        } catch (Exception e) {
                            LOGGER.debug("[CPG] Update check failed", e);
                        }
                    }
                );
        }
    }

    static JsonElement asList(JsonElement file) {
        JsonArray list = new JsonArray();
        if (file.isJsonObject() && file.getAsJsonObject().has("version")) {
            String version = file.getAsJsonObject().get("version").getAsString();
            JsonObject entry = new JsonObject();
            entry.addProperty("version_number", version);
            entry.addProperty("version_type", preRelease(version) ? "beta" : "release");
            list.add(entry);
        }

        return list;
    }

    static String pageOf(JsonElement file) {
        if (file.isJsonObject() && file.getAsJsonObject().has("url")) {
            String url = file.getAsJsonObject().get("url").getAsString().strip();
            if (url.startsWith("https://") && url.length() < 200 && url.chars().noneMatch(Character::isWhitespace)) {
                return url;
            }
        }

        return "https://www.curseforge.com/projects/1638702";
    }

    private static void announce(String version, String page) {
        Config config = Config.get();
        if (!version.equals(config.lastNotifiedVersion) && Minecraft.getInstance().gui != null) {
            config.lastNotifiedVersion = version;
            config.save();
            Component link = Component.literal(page).withStyle(style -> style.withClickEvent(new OpenUrl(URI.create(page))).withUnderlined(true));
            Mc.chat().addClientSystemMessage(Component.literal("§7[CoreProtect] §f").append(Component.translatable("cpg.update.available", version, link)));
        }
    }

    static String newest(JsonElement answer, String running) {
        if (!answer.isJsonArray()) {
            return null;
        }

        boolean runningPre = preRelease(running);
        String best = null;

        for (JsonElement element : (JsonArray)answer) {
            if (element.isJsonObject() && element.getAsJsonObject().has("version_number")) {
                JsonObject object = element.getAsJsonObject();
                String number = object.get("version_number").getAsString();
                String type = object.has("version_type") ? object.get("version_type").getAsString() : "release";
                if ((runningPre || type.equals("release") && !preRelease(number))
                    && compare(number, running) > 0
                    && (best == null || compare(number, best) > 0)) {
                    best = number;
                }
            }
        }

        return best;
    }

    static boolean preRelease(String version) {
        return core(version).contains("-");
    }

    private static String core(String version) {
        int plus = version.indexOf(43);
        return (plus >= 0 ? version.substring(0, plus) : version).trim();
    }

    static int compare(String a, String b) {
        String[] aSplit = core(a).split("-", 2);
        String[] bSplit = core(b).split("-", 2);
        int byNumber = compareParts(aSplit[0], bSplit[0]);
        if (byNumber != 0) {
            return byNumber;
        } else {
            return aSplit.length != 1 && bSplit.length != 1 ? compareParts(aSplit[1], bSplit[1]) : Integer.compare(bSplit.length, aSplit.length);
        }
    }

    private static int compareParts(String a, String b) {
        String[] as = a.split("\\.");
        String[] bs = b.split("\\.");

        for (int i = 0; i < Math.max(as.length, bs.length); i++) {
            String x = i < as.length ? as[i] : "0";
            String y = i < bs.length ? bs[i] : "0";
            boolean xNum = x.matches("\\d{1,9}");
            boolean yNum = y.matches("\\d{1,9}");
            int c = xNum && yNum ? Integer.compare(Integer.parseInt(x), Integer.parseInt(y)) : (xNum ? -1 : (yNum ? 1 : x.compareTo(y)));
            if (c != 0) {
                return c;
            }
        }

        return 0;
    }
}
