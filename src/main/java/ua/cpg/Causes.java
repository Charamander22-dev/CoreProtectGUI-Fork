package ua.cpg;

import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Causes {
    public static final List<String> ALL = List.of(
        "#creeper",
        "#tnt",
        "#primedtnt",
        "#explosion",
        "#end_crystal",
        "#ghast",
        "#enderdragon",
        "#wither",
        "#wither_effect",
        "#respawn_anchor",
        "#bed",
        "#fire",
        "#lightning",
        "#windcharge",
        "#breezewindcharge",
        "#hopper",
        "#dispenser",
        "#dropper",
        "#piston",
        "#physics",
        "#gravity",
        "#obstruction",
        "#portal",
        "#command",
        "#magic",
        "#water",
        "#lava",
        "#flow",
        "#tree",
        "#mushroom",
        "#vine",
        "#bamboo",
        "#chorus",
        "#decay",
        "#bonemeal",
        "#amethyst",
        "#sculk_catalyst",
        "#enderman",
        "#zombie",
        "#silverfish",
        "#ravager",
        "#snowman",
        "#fox",
        "#turtle",
        "#entity",
        "#unknown"
    );
    private static final Map<String, String> ICONS = Map.ofEntries(
        Map.entry("#explosion", "tnt"),
        Map.entry("#primedtnt", "tnt"),
        Map.entry("#enderdragon", "dragon_egg"),
        Map.entry("#wither", "nether_star"),
        Map.entry("#wither_effect", "nether_star"),
        Map.entry("#bed", "red_bed"),
        Map.entry("#lightning", "lightning_rod"),
        Map.entry("#windcharge", "wind_charge"),
        Map.entry("#breezewindcharge", "wind_charge"),
        Map.entry("#gravity", "sand"),
        Map.entry("#physics", "torch"),
        Map.entry("#obstruction", "barrier"),
        Map.entry("#portal", "obsidian"),
        Map.entry("#command", "command_block"),
        Map.entry("#magic", "potion"),
        Map.entry("#flow", "water_bucket"),
        Map.entry("#tree", "oak_sapling"),
        Map.entry("#mushroom", "red_mushroom"),
        Map.entry("#chorus", "chorus_flower"),
        Map.entry("#decay", "oak_leaves"),
        Map.entry("#bonemeal", "bone_meal"),
        Map.entry("#amethyst", "amethyst_shard"),
        Map.entry("#snowman", "carved_pumpkin"),
        Map.entry("#entity", "armor_stand"),
        Map.entry("#unknown", "structure_void")
    );

    private Causes() {
    }

    public static String bare(String cause) {
        return cause.startsWith("#") ? cause.substring(1) : cause;
    }

    public static String iconId(String cause) {
        String listed = ICONS.get(cause.toLowerCase(Locale.ROOT));
        return listed != null ? listed : bare(cause);
    }

    public static boolean isCause(String name) {
        return name != null && ALL.contains(name.toLowerCase(Locale.ROOT));
    }
}
