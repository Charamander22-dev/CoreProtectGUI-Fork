package ua.cpg;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IconLibrary {
    private static final Logger LOGGER = LoggerFactory.getLogger("coreprotectgui");
    private static final String FOLDER_NAME = "coreprotectgui-icons";
    private static Map<String, String[]> loaded;
    private static List<String> names = List.of();

    private IconLibrary() {
    }

    public static Path folder() {
        try {
            return Platform.configDir().resolve("coreprotectgui-icons");
        } catch (Throwable e) {
            return null;
        }
    }

    public static List<String> names() {
        ensureScanned();
        return names;
    }

    public static String[] shape(String name) {
        if (name != null && !name.isBlank()) {
            ensureScanned();
            return loaded.get(name);
        } else {
            return null;
        }
    }

    public static void reload() {
        loaded = null;
        names = List.of();
    }

    private static void ensureScanned() {
        if (loaded == null) {
            loaded = new HashMap<>();
            List<String> found = new ArrayList<>();
            Path folder = folder();
            if (folder == null) {
                names = List.of();
            } else {
                try {
                    Files.createDirectories(folder);
                } catch (IOException e) {
                    LOGGER.warn("[CPG] Could not create the icon folder at {}", folder, e);
                    Telemetry.error(e, "IconLibrary.createFolder");
                    names = List.of();
                    return;
                }

                try (Stream<Path> files = Files.list(folder)) {
                    for (Path image : files.filter(x$0 -> Files.isRegularFile(x$0))
                        .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                        .sorted()
                        .toList()) {
                        String name = stripExtension(image.getFileName().toString());

                        try {
                            loaded.put(name, IconArt.load(image));
                            found.add(name);
                        } catch (IOException | RuntimeException e) {
                            LOGGER.warn("[CPG] Skipping icon {}: {}", image.getFileName(), e.getMessage());
                        }
                    }
                } catch (IOException e) {
                    LOGGER.warn("[CPG] Could not read the icon folder at {}", folder, e);
                    Telemetry.error(e, "IconLibrary.readFolder");
                }

                names = List.copyOf(found);
            }
        }
    }

    public static void openFolder() {
        Path folder = folder();
        if (folder != null) {
            try {
                boolean fresh = !Files.isDirectory(folder);
                Files.createDirectories(folder);
                if (fresh) {
                    writeReadme(folder);
                }

                Mc.openPath(folder);
            } catch (IOException e) {
                LOGGER.warn("[CPG] Could not open the icon folder at {}", folder, e);
                Telemetry.error(e, "IconLibrary.openFolder");
            }
        }
    }

    private static void writeReadme(Path folder) {
        Path readme = folder.resolve("README.txt");

        try {
            if (!Files.exists(readme)) {
                Files.writeString(
                    readme,
                    "CoreProtectGUI -- action icons\n\nPut PNG files here. Each one turns up in the colour screen, where it\ncan be given to any action.\n\nWhat happens to a picture:\n\n* It is reduced to 8x8. Drawing it at that size to begin with gives\n  the sharpest result; anything larger is averaged down.\n* It is drawn in the action's own colour, not its own, so only the\n  shape survives -- the colour is the one set beside it on that\n  screen.\n* If the image has transparency, the opaque parts are the shape.\n  If it has none, the dark parts are the shape and the light parts\n  are treated as background.\n\nThe file name is what the screen shows, so name them for what they\nare rather than icon1.png.\n"
                );
            }
        } catch (IOException e) {
            LOGGER.warn("[CPG] Could not write the icon folder note", e);
            Telemetry.error(e, "IconLibrary.writeNote");
        }
    }

    private static String stripExtension(String fileName) {
        int dot = fileName.lastIndexOf(46);
        return dot <= 0 ? fileName : fileName.substring(0, dot);
    }
}
