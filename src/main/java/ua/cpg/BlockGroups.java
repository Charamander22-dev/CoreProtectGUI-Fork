package ua.cpg;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class BlockGroups {
    private static final List<BlockGroups.Built> CATALOGUE = List.of(
        new BlockGroups.Built(
            "ores",
            List.of(BlockTags.IRON_ORES, BlockTags.GOLD_ORES, BlockTags.COPPER_ORES),
            List.of(ItemTags.COAL_ORES, ItemTags.DIAMOND_ORES, ItemTags.EMERALD_ORES, ItemTags.LAPIS_ORES, ItemTags.REDSTONE_ORES),
            List.of("ancient_debris", "nether_quartz_ore"),
            null
        ),
        new BlockGroups.Built("wood", List.of(BlockTags.LOGS, BlockTags.PLANKS), List.of(), null),
        new BlockGroups.Built(
            "containers",
            List.of(BlockTags.SHULKER_BOXES, BlockTags.COPPER_CHESTS),
            List.of(
                "chest",
                "trapped_chest",
                "ender_chest",
                "barrel",
                "hopper",
                "dispenser",
                "dropper",
                "furnace",
                "blast_furnace",
                "smoker",
                "brewing_stand",
                "chiseled_bookshelf",
                "decorated_pot",
                "crafter",
                "lectern",
                "campfire",
                "soul_campfire"
            ),
            null
        ),
        new BlockGroups.Built("doors", List.of(BlockTags.DOORS, BlockTags.TRAPDOORS, BlockTags.FENCE_GATES), List.of(), null),
        new BlockGroups.Built(
            "redstone",
            List.of(BlockTags.BUTTONS, BlockTags.PRESSURE_PLATES, BlockTags.RAILS),
            List.of(
                "redstone_wire",
                "redstone_block",
                "redstone_torch",
                "redstone_lamp",
                "repeater",
                "comparator",
                "observer",
                "piston",
                "sticky_piston",
                "lever",
                "tripwire_hook",
                "tripwire",
                "target",
                "daylight_detector",
                "note_block",
                "dispenser",
                "dropper",
                "hopper"
            ),
            null
        ),
        new BlockGroups.Built(
            "valuables",
            List.of(),
            List.of(
                "diamond",
                "diamond_block",
                "emerald",
                "emerald_block",
                "netherite_ingot",
                "netherite_block",
                "ancient_debris",
                "gold_block",
                "iron_block",
                "nether_star",
                "beacon",
                "elytra",
                "totem_of_undying",
                "enchanted_golden_apple",
                "dragon_egg",
                "heart_of_the_sea"
            ),
            null
        ),
        new BlockGroups.Built(
            "furnishings",
            List.of(BlockTags.BEDS, BlockTags.ALL_SIGNS, BlockTags.BANNERS),
            List.of("item_frame", "glow_item_frame", "flower_pot", "armor_stand"),
            null
        ),
        new BlockGroups.Built("spawn_eggs", List.of(), List.of(), "_spawn_egg")
    );
    private static final int ROOM_FOR_THE_REST = 32;

    private BlockGroups() {
    }

    public static List<BlockGroups.Group> builtIn() {
        Set<String> known = new HashSet<>(Names.knownTargetIds());
        List<BlockGroups.Group> found = new ArrayList<>();

        for (BlockGroups.Built built : CATALOGUE) {
            List<String> ids = resolve(built, known);
            if (!ids.isEmpty()) {
                found.add(new BlockGroups.Group(Lang.str("cpg.commands.group." + built.key()), ids, false));
            }
        }

        return found;
    }

    public static Set<String> oreIds() {
        Set<String> known = new HashSet<>(Names.knownTargetIds());

        for (BlockGroups.Built built : CATALOGUE) {
            if (built.key().equals("ores")) {
                return Set.copyOf(resolve(built, known));
            }
        }

        return Set.of();
    }

    private static List<String> resolve(BlockGroups.Built built, Set<String> known) {
        Set<String> ids = new LinkedHashSet<>();

        for (TagKey<Block> tag : built.tags()) {
            for (Holder<Block> holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                holder.unwrapKey().ifPresent(key -> ids.add(key.identifier().getPath()));
            }
        }

        for (TagKey<Item> tag : built.itemTags()) {
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(tag)) {
                holder.unwrapKey().ifPresent(key -> ids.add(key.identifier().getPath()));
            }
        }

        for (String extra : built.extras()) {
            if (known.contains(extra)) {
                ids.add(extra);
            }
        }

        if (built.suffix() != null) {
            for (String id : known) {
                if (id.endsWith(built.suffix())) {
                    ids.add(id);
                }
            }
        }

        List<String> out = new ArrayList<>(ids);
        out.sort(String::compareTo);
        return List.copyOf(out);
    }

    public static List<BlockGroups.Group> saved() {
        List<BlockGroups.Group> out = new ArrayList<>();
        Config.get().blockGroups.forEach((name, ids) -> out.add(new BlockGroups.Group(name, List.copyOf((Collection<? extends String>)ids), true)));
        return out;
    }

    public static void save(String name, List<String> ids) {
        String trimmed = name.strip();
        if (!trimmed.isEmpty() && !ids.isEmpty()) {
            Config.get().blockGroups.put(trimmed, List.copyOf(ids));
            Config.get().save();
        }
    }

    public static void delete(String name) {
        if (Config.get().blockGroups.remove(name) != null) {
            Config.get().save();
        }
    }

    public static int cost(List<String> ids) {
        if (ids.isEmpty()) {
            return 0;
        }

        int total = ids.size() - 1;

        for (String id : ids) {
            total += id.length();
        }

        return total;
    }

    public static boolean fitsACommand(List<String> ids) {
        return cost(ids) <= AdminCommand.maxLength() - 32;
    }

    static boolean contains(List<String> ids, String id) {
        for (String existing : ids) {
            if (existing.equalsIgnoreCase(id)) {
                return true;
            }
        }

        return false;
    }

    private record Built(String key, List<TagKey<Block>> tags, List<TagKey<Item>> itemTags, List<String> extras, String suffix) {
        Built(String key, List<TagKey<Block>> tags, List<String> extras, String suffix) {
            this(key, tags, List.of(), extras, suffix);
        }
    }

    public record Group(String name, List<String> ids, boolean saved) {
    }
}
