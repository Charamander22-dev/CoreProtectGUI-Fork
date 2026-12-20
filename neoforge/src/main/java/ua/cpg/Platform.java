package ua.cpg;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

public final class Platform {
    private Platform() {
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }

    public static String loader() {
        return "neoforge";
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
