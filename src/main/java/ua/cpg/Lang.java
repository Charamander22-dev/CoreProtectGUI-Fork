package ua.cpg;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

public final class Lang {
    public static final String SHORT = ".short";
    public static final List<String> LOCALES = List.of(
        "en_us", "uk_ua", "de_de", "es_es", "fr_fr", "pl_pl", "tr_tr", "vi_vn", "ja_jp", "ko_kr", "zh_cn", "zh_tw"
    );
    private static final Map<String, Map<String, String>> FILES = new ConcurrentHashMap<>();

    private Lang() {
    }

    public static Component tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    public static String str(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    public static String shortStr(String key, Object... args) {
        String shortKey = key + ".short";
        return Language.getInstance().has(shortKey) ? str(shortKey, args) : null;
    }

    public static List<String> everyLanguage(String key) {
        List<String> out = new ArrayList<>(LOCALES.size());

        for (String locale : LOCALES) {
            String value = file(locale).get(key);
            if (value != null) {
                out.add(value);
            }
        }

        return out;
    }

    static Map<String, String> file(String locale) {
        return FILES.computeIfAbsent(locale, Lang::load);
    }

    private static Map<String, String> load(String locale) {
        String path = "/assets/coreprotectgui/lang/" + locale + ".json";

        try (InputStream in = Lang.class.getResourceAsStream(path)) {
            if (in == null) {
                return Map.of();
            }

            InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8);
            Map<String, String> map = new HashMap<>();
            JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(ex -> map.put((String)ex.getKey(), ((JsonElement)ex.getValue()).getAsString()));
            return map;
        } catch (IOException | RuntimeException e) {
            return Map.of();
        }
    }

    public static String plural(String baseKey, long amount) {
        Minecraft mc = Minecraft.getInstance();
        String language = mc != null && mc.options != null ? mc.options.languageCode : "";
        return str(baseKey + pluralSuffix(amount, language), amount);
    }

    static String pluralSuffix(long amount, String language) {
        long mod10 = amount % 10L;
        long mod100 = amount % 100L;
        boolean east = language.isEmpty() || language.startsWith("uk");
        if (east ? mod10 != 1L || mod100 == 11L : amount != 1L) {
            return mod10 < 2L || mod10 > 4L || mod100 >= 12L && mod100 <= 14L ? ".many" : ".few";
        } else {
            return ".one";
        }
    }
}
