package ua.cpg;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;

public final class Waypoints {
    static final List<Waypoints.Bridge> BRIDGES = List.of(
        new Waypoints.Bridge("ua.cpg.JourneyMapWaypoints", List.of("journeymap")),
        new Waypoints.Bridge("ua.cpg.XaeroWaypoints", List.of("xaerominimap", "xaerominimapfair")),
        new Waypoints.Bridge("ua.cpg.VoxelMapWaypoints", List.of("voxelmap")),
        new Waypoints.Bridge("ua.cpg.FTBChunksWaypoints", List.of("ftbchunks"))
    );
    private static final Map<Waypoints.Bridge, Method> resolved = new HashMap<>();

    private Waypoints() {
    }

    private static synchronized Method entry(Waypoints.Bridge bridge) {
        if (!resolved.containsKey(bridge)) {
            Method create;
            try {
                create = Class.forName(bridge.className(), false, Waypoints.class.getClassLoader()).getDeclaredMethod("create", Row.class);
                create.setAccessible(true);
            } catch (ReflectiveOperationException | LinkageError e) {
                create = null;
            }

            resolved.put(bridge, create);
        }

        return resolved.get(bridge);
    }

    static List<Waypoints.Bridge> present(Predicate<String> isModLoaded, Predicate<Waypoints.Bridge> compiledIn) {
        List<Waypoints.Bridge> out = new ArrayList<>();

        for (Waypoints.Bridge bridge : BRIDGES) {
            if (bridge.loaded(isModLoaded) && compiledIn.test(bridge)) {
                out.add(bridge);
            }
        }

        return out;
    }

    private static List<Waypoints.Bridge> present() {
        return present(Platform::isModLoaded, b -> entry(b) != null);
    }

    public static boolean available() {
        return !present().isEmpty();
    }

    public static boolean create(Row row) {
        Minecraft minecraft = Minecraft.getInstance();
        if (row.hasLocation() && minecraft.level != null) {
            String world = row.location().world();
            if (Names.elsewhere(world, minecraft.level.dimension().identifier().toString())) {
                CoreProtectGui.notice(Lang.str("cpg.waypoint.other_world", Names.world(world)));
                return false;
            }

            boolean made = false;

            for (Waypoints.Bridge bridge : present()) {
                try {
                    made |= Boolean.TRUE.equals(entry(bridge).invoke(null, row));
                } catch (Throwable e) {
                    Throwable cause = e instanceof InvocationTargetException wrapped && wrapped.getCause() != null ? wrapped.getCause() : e;
                    CoreProtectGui.notice(Lang.str("cpg.waypoint.failed", String.valueOf(cause.getMessage())));
                }
            }

            return made;
        } else {
            return false;
        }
    }

    static String name(Row row) {
        return row.entry().cleanActor() + " · " + Names.verb(row.entry().verb());
    }

    static String initials(String actor) {
        int i = 0;

        while (i < actor.length()) {
            int cp = actor.codePointAt(i);
            if (Character.isLetterOrDigit(cp)) {
                return new String(Character.toChars(cp)).toUpperCase(Locale.ROOT);
            }

            i += Character.charCount(cp);
        }

        return "?";
    }

    static int nearest(int rgb, int[] palette) {
        int best = 0;
        long bestDistance = Long.MAX_VALUE;

        for (int i = 0; i < palette.length; i++) {
            int dr = (rgb >> 16 & 0xFF) - (palette[i] >> 16 & 0xFF);
            int dg = (rgb >> 8 & 0xFF) - (palette[i] >> 8 & 0xFF);
            int db = (rgb & 0xFF) - (palette[i] & 0xFF);
            long distance = (long)dr * dr + (long)dg * dg + (long)db * db;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }

        return best;
    }

    record Bridge(String className, List<String> modIds) {
        boolean loaded(Predicate<String> isModLoaded) {
            return this.modIds.stream().anyMatch(isModLoaded);
        }
    }
}
