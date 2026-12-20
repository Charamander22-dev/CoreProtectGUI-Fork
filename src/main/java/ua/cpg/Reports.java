package ua.cpg;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Reports {
    static final int TITLE_MAX = 256;
    static final int DESCRIPTION_MAX = 4096;
    static final int FIELD_NAME_MAX = 256;
    static final int FIELD_MAX = 1024;
    static final int FOOTER_MAX = 2048;
    static final int FIELDS_MAX = 25;
    static final int TOTAL_MAX = 5900;
    static final int MESSAGE_MAX = 300;
    private static final Pattern ABSOLUTE_PATH = Pattern.compile("(?:^|[\\s'\"(=:])(?:[A-Za-z]:[\\\\/]|[\\\\/]{2}|/[^\\s/]+/)");
    private static final int HASH_FRAMES = 5;
    private static final String OURS = "ua.cpg.";

    private Reports() {
    }

    static String sanitise(String text, int max, String home) {
        if (text == null) {
            return "";
        }

        String out = text;
        if (home != null && home.length() > 2) {
            for (String form : new String[]{home, home.replace('\\', '/'), home.replace('/', '\\')}) {
                out = Pattern.compile(Pattern.quote(form), 2).matcher(out).replaceAll(Matcher.quoteReplacement("~"));
            }
        }

        out = out.replace("@", "").replace("`", "\\`");
        out = out.replaceAll("[\\p{Cntrl}&&[^\n\t]]", "");
        return cut(out, max);
    }

    static String cut(String text, int max) {
        if (text.length() <= max) {
            return text;
        }

        String head = text.substring(0, Math.max(0, max - 1));
        if (head.endsWith("\\")) {
            head = head.substring(0, head.length() - 1);
        }

        return head + "…";
    }

    static String message(Throwable error, String playerName, String home) {
        String message = error.getMessage();
        if (message == null) {
            return "";
        }

        if (playerName != null && !playerName.isBlank() && message.toLowerCase(Locale.ROOT).contains(playerName.toLowerCase(Locale.ROOT))) {
            return "";
        }

        String out = sanitise(message, 300, home);
        return ABSOLUTE_PATH.matcher(out).find() ? "" : out;
    }

    static List<String> frames(Throwable error) {
        List<String> out = new ArrayList<>();
        boolean foreign = false;

        for (StackTraceElement frame : error.getStackTrace()) {
            boolean ours = frame.getClassName().startsWith("ua.cpg.");
            if (ours || !foreign) {
                out.add(describe(frame));
                foreign |= !ours;
            }
        }

        Set<Throwable> seen = new LinkedHashSet<>();

        for (Throwable cause = error.getCause(); cause != null && seen.add(cause); cause = cause.getCause()) {
            out.add("caused by " + cause.getClass().getName());
        }

        return out;
    }

    private static String describe(StackTraceElement frame) {
        return frame.getClassName()
            + "."
            + frame.getMethodName()
            + "("
            + (frame.getFileName() == null ? "?" : frame.getFileName())
            + ":"
            + frame.getLineNumber()
            + ")";
    }

    static String hash(Throwable error) {
        StringBuilder key = new StringBuilder(error.getClass().getName());
        int taken = 0;

        for (StackTraceElement frame : error.getStackTrace()) {
            if (frame.getClassName().startsWith("ua.cpg.") && taken++ < 5) {
                key.append('|').append(frame.getClassName()).append('.').append(frame.getMethodName()).append(':').append(frame.getLineNumber());
            }
        }

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(key.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(key.toString().hashCode());
        }
    }

    static JsonObject discord(Reports.Report report, String footer, String home) {
        String title = sanitise(report.title(), 256, home);
        String foot = sanitise(footer, 2048, home);
        List<Reports.Field> fields = new ArrayList<>();

        for (Reports.Field field : report.fields()) {
            if (fields.size() == 25) {
                break;
            }

            String value = sanitise(field.value(), 1024, home);
            fields.add(new Reports.Field(sanitise(field.name(), 256, home), value.isBlank() ? "-" : value));
        }

        int used = title.length() + foot.length();

        for (Reports.Field field : fields) {
            used += field.name().length() + field.value().length();
        }

        while (used > 5900 && !fields.isEmpty()) {
            Reports.Field last = fields.removeLast();
            used -= last.name().length() + last.value().length();
        }

        String description = sanitise(report.description(), Math.max(0, Math.min(4096, 5900 - used)), home);
        JsonObject embed = new JsonObject();
        embed.addProperty("title", title);
        if (!description.isEmpty()) {
            embed.addProperty("description", description);
        }

        JsonArray array = new JsonArray();

        for (Reports.Field field : fields) {
            JsonObject f = new JsonObject();
            f.addProperty("name", field.name());
            f.addProperty("value", field.value());
            f.addProperty("inline", field.value().length() <= 40);
            array.add(f);
        }

        embed.add("fields", array);
        JsonObject footObject = new JsonObject();
        footObject.addProperty("text", foot);
        embed.add("footer", footObject);
        JsonObject payload = new JsonObject();
        JsonArray embeds = new JsonArray();
        embeds.add(embed);
        payload.add("embeds", embeds);
        JsonObject mentions = new JsonObject();
        mentions.add("parse", new JsonArray());
        payload.add("allowed_mentions", mentions);
        return payload;
    }

    static int textLength(JsonObject payload) {
        JsonObject embed = payload.getAsJsonArray("embeds").get(0).getAsJsonObject();
        int total = embed.get("title").getAsString().length() + embed.getAsJsonObject("footer").get("text").getAsString().length();
        if (embed.has("description")) {
            total += embed.get("description").getAsString().length();
        }

        for (JsonElement field : embed.getAsJsonArray("fields")) {
            total += field.getAsJsonObject().get("name").getAsString().length() + field.getAsJsonObject().get("value").getAsString().length();
        }

        return total;
    }

    static String plain(Reports.Report report, String footer, String home) {
        StringBuilder out = new StringBuilder(sanitise(report.title(), 256, home));
        String description = sanitise(report.description(), 4096, home);
        if (!description.isEmpty()) {
            out.append("\n\n").append(description);
        }

        for (Reports.Field field : report.fields()) {
            out.append("\n\n").append(field.name()).append(":\n").append(sanitise(field.value(), 1024, home));
        }

        return out.append("\n\n").append(footer).toString();
    }

    static Set<String> blocklist(String text) {
        Set<String> ids = new LinkedHashSet<>();

        for (String line : text.split("\\R")) {
            int hash = line.indexOf(35);
            String id = (hash >= 0 ? line.substring(0, hash) : line).trim().toLowerCase(Locale.ROOT);
            if (!id.isEmpty()) {
                ids.add(id);
            }
        }

        return ids;
    }

    record Field(String name, String value) {
    }

    record Report(String title, String description, List<Reports.Field> fields) {
    }
}
