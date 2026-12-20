package ua.cpg;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean isModLoaded(String modId) {
        return FabricLoader.getInstance().isModLoaded(modId);
    }

    public static String loader() {
        return "fabric";
    }

    public static String modVersion() {
        try (InputStream in = Platform.class.getResourceAsStream("/assets/coreprotectgui/version.txt")) {
            if (in == null) {
                return "?";
            }

            String version = new String(in.readAllBytes(), StandardCharsets.UTF_8).strip();
            return !version.isEmpty() && !version.startsWith("$") ? version : "?";
        } catch (IOException e) {
            return "?";
        }
    }
}
