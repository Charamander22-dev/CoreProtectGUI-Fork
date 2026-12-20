package ua.cpg;

import java.util.Locale;

final class ServerScope {
    private ServerScope() {
    }

    static String key() {
        String ip = CoreProtectGui.currentServer();
        String name = ip == null ? "singleplayer" : ip;
        return name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_");
    }
}
