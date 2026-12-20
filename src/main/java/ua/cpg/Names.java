package ua.cpg;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;

public final class Names {
    private static final Map<String, ItemStack> ICON_CACHE = new ConcurrentHashMap<>();
    private static List<String> knownTargetIds;
    private static final Map<String, String> STAND_INS = Map.ofEntries(
        Map.entry("fire", "flint_and_steel"),
        Map.entry("soul_fire", "soul_soil"),
        Map.entry("redstone_wire", "redstone"),
        Map.entry("tripwire", "string"),
        Map.entry("carrots", "carrot"),
        Map.entry("potatoes", "potato"),
        Map.entry("beetroots", "beetroot_seeds"),
        Map.entry("cocoa", "cocoa_beans"),
        Map.entry("sweet_berry_bush", "sweet_berries"),
        Map.entry("cave_vines", "glow_berries"),
        Map.entry("cave_vines_plant", "glow_berries"),
        Map.entry("tall_seagrass", "seagrass"),
        Map.entry("bamboo_sapling", "bamboo"),
        Map.entry("big_dripleaf_stem", "big_dripleaf"),
        Map.entry("nether_portal", "obsidian"),
        Map.entry("end_portal", "end_portal_frame"),
        Map.entry("pitcher_crop", "pitcher_pod"),
        Map.entry("frosted_ice", "ice")
    );
    private static final Map<String, String> ENTITY_STAND_INS = Map.ofEntries(
        Map.entry("fireball", "fire_charge"),
        Map.entry("small_fireball", "fire_charge"),
        Map.entry("dragon_fireball", "fire_charge"),
        Map.entry("experience_orb", "experience_bottle"),
        Map.entry("lightning_bolt", "lightning_rod"),
        Map.entry("area_effect_cloud", "lingering_potion"),
        Map.entry("eye_of_ender", "ender_eye"),
        Map.entry("leash_knot", "lead"),
        Map.entry("fishing_bobber", "fishing_rod"),
        Map.entry("shulker_bullet", "shulker_shell"),
        Map.entry("evoker_fangs", "totem_of_undying"),
        Map.entry("falling_block", "sand"),
        Map.entry("item", "chest")
    );

    private Names() {
    }

    public static Identifier id(String raw) {
        String s = raw.toLowerCase(Locale.ROOT).strip();

        while (s.endsWith(".")) {
            s = s.substring(0, s.length() - 1);
        }

        int sep = s.indexOf(58);
        String namespace = sep >= 0 ? s.substring(0, sep) : "minecraft";
        String path = sep >= 0 ? s.substring(sep + 1) : s;
        if (!namespace.isEmpty() && !path.isEmpty()) {
            try {
                return Identifier.fromNamespaceAndPath(namespace, path);
            } catch (RuntimeException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    private static <T> Optional<T> lookUp(Supplier<Optional<T>> query) {
        try {
            return query.get();
        } catch (Throwable e) {
            return Optional.empty();
        }
    }

    private static Optional<Item> item(Identifier id) {
        return id == null ? Optional.empty() : lookUp(() -> BuiltInRegistries.ITEM.getOptional(id).filter(i -> i != Items.AIR));
    }

    private static Optional<EntityType<?>> entity(Identifier id) {
        return id == null
            ? Optional.empty()
            : lookUp(() -> BuiltInRegistries.ENTITY_TYPE.getOptional(id).filter(type -> type != EntityTypes.PIG || "pig".equals(id.getPath())));
    }

    public static boolean isEntity(String raw) {
        return entity(id(raw)).isPresent();
    }

    public static List<String> onlinePlayerNames() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection == null) {
            return List.of();
        }

        List<String> names = new ArrayList<>();

        for (PlayerInfo info : connection.getListedOnlinePlayers()) {
            names.add(info.getProfile().name());
        }

        return names;
    }

    public static List<String> offlinePlayerCandidates() {
        Set<String> online = new HashSet<>();

        for (String name : onlinePlayerNames()) {
            online.add(name.toLowerCase(Locale.ROOT));
        }

        LinkedHashMap<String, String> merged = new LinkedHashMap<>();

        for (String name : SkinCache.knownNicks()) {
            String key = name.toLowerCase(Locale.ROOT);
            if (!online.contains(key)) {
                merged.putIfAbsent(key, name);
            }
        }

        for (String name : HistoryStore.knownActors()) {
            String key = name.toLowerCase(Locale.ROOT);
            if (!online.contains(key)) {
                merged.putIfAbsent(key, name);
            }
        }

        return List.copyOf(merged.values());
    }

    public static boolean isKnown(String raw) {
        Identifier id = id(raw);
        return id != null && (block(id).isPresent() || item(id).isPresent() || entity(id).isPresent());
    }

    public static List<String> knownTargetIds() {
        if (knownTargetIds == null) {
            knownTargetIds = lookUp(() -> {
                TreeSet<String> ids = new TreeSet<>();
                BuiltInRegistries.BLOCK.keySet().forEach(id -> ids.add(id.getPath()));
                BuiltInRegistries.ITEM.keySet().forEach(id -> ids.add(id.getPath()));
                BuiltInRegistries.ENTITY_TYPE.keySet().forEach(id -> ids.add(id.getPath()));
                ids.removeAll(Set.of("air", "cave_air", "void_air"));
                return Optional.of(List.copyOf(ids));
            }).orElse(List.of());
        }

        return knownTargetIds;
    }

    private static Optional<Block> block(Identifier id) {
        return id == null ? Optional.empty() : lookUp(() -> BuiltInRegistries.BLOCK.getOptional(id).filter(b -> b != Blocks.AIR));
    }

    public static ItemStack stack(String raw) {
        Identifier id = id(raw);
        Optional<Item> asItem = item(id);
        if (asItem.isPresent()) {
            return asItem.get().getDefaultInstance();
        }

        Optional<Block> asBlock = block(id);
        if (asBlock.isPresent()) {
            ItemStack stack = new ItemStack(asBlock.get());
            if (!stack.isEmpty()) {
                return stack;
            }

            ItemStack stood = standIn(asBlock.get(), id);
            if (!stood.isEmpty()) {
                return stood;
            }
        }

        if (id != null && entity(id).isPresent()) {
            for (String candidate : candidateEntityItemNames(id.getPath())) {
                Optional<Item> found = item(Identifier.fromNamespaceAndPath(id.getNamespace(), candidate));
                if (found.isPresent()) {
                    return found.get().getDefaultInstance();
                }
            }
        }

        return ItemStack.EMPTY;
    }

    private static ItemStack standIn(Block block, Identifier id) {
        try {
            FluidState fluid = block.defaultBlockState().getFluidState();
            if (!fluid.isEmpty()) {
                Item bucket = fluid.getType().getBucket();
                if (bucket != null && bucket != Items.AIR) {
                    return bucket.getDefaultInstance();
                }
            }
        } catch (RuntimeException var5) {
        }

        for (String candidate : candidateItemNames(id.getPath())) {
            Optional<Item> found = item(Identifier.fromNamespaceAndPath(id.getNamespace(), candidate));
            if (found.isPresent()) {
                return found.get().getDefaultInstance();
            }
        }

        return ItemStack.EMPTY;
    }

    static List<String> candidateItemNames(String path) {
        List<String> names = new ArrayList<>();
        names.add(path + "_bucket");
        String bare = path.replace("attached_", "").replace("_stem", "").replace("_crop", "").replace("_plant", "");
        names.add(path + "_seeds");
        if (!bare.equals(path)) {
            names.add(bare + "_seeds");
            names.add(bare);
        }

        String listed = STAND_INS.get(path);
        if (listed != null) {
            names.add(listed);
        }

        return names;
    }

    static List<String> candidateEntityItemNames(String path) {
        List<String> names = new ArrayList<>();
        names.add(path + "_spawn_egg");
        names.add(path);
        if (path.endsWith("_minecart")) {
            names.add("minecart");
        }

        String listed = ENTITY_STAND_INS.get(path);
        if (listed != null) {
            names.add(listed);
        }

        return names;
    }

    public static ItemStack containerIcon(String cleanActor) {
        return ICON_CACHE.computeIfAbsent(cleanActor.toLowerCase(Locale.ROOT), Names::stack);
    }

    public static Component display(String raw) {
        Identifier id = id(raw);
        Optional<Item> asItem = item(id);
        if (asItem.isPresent()) {
            return asItem.get().getDefaultInstance().getHoverName();
        }

        Optional<Block> asBlock = block(id);
        if (asBlock.isPresent()) {
            return asBlock.get().getName();
        }

        Optional<EntityType<?>> asEntity = entity(id);
        return asEntity.isPresent() ? asEntity.get().getDescription() : Component.literal(raw);
    }

    public static String verb(String raw) {
        return switch (raw) {
            case "added", "removed", "placed", "broke", "clicked", "used", "killed", "opened", "filled", "emptied", "sign", "dropped", "sheared", "leashed", "unleashed", "spawned", "threw", "shot", "deposited", "withdrew" -> Lang.str(
                "cpg.verb." + raw
            );
            case "picked up" -> Lang.str("cpg.verb.picked_up");
            case "logged in" -> Lang.str("cpg.verb.logged_in");
            case "logged out" -> Lang.str("cpg.verb.logged_out");
            case "logged in as" -> Lang.str("cpg.verb.logged_in_as");
            default -> raw;
        };
    }

    public static String lookupType(String raw) {
        return switch (raw) {
            case "CoreProtect" -> Lang.str("cpg.lookup.CoreProtect");
            case "Lookup Results" -> Lang.str("cpg.lookup.results");
            case "Container Transactions" -> Lang.str("cpg.lookup.container");
            case "Sign Messages" -> Lang.str("cpg.lookup.sign");
            case "Session Lookup" -> Lang.str("cpg.lookup.session");
            case "Chat Messages" -> Lang.str("cpg.lookup.chat");
            case "Command Lookup" -> Lang.str("cpg.lookup.command");
            default -> raw;
        };
    }

    public static String duration(long seconds) {
        if (seconds <= 0L) {
            return "";
        }

        long[] sizes = new long[]{604800L, 86400L, 3600L, 60L, 1L};
        String[] keys = new String[]{"week", "day", "hour", "minute", "second"};
        StringBuilder out = new StringBuilder();
        long remaining = seconds;
        int shown = 0;

        for (int i = 0; i < sizes.length && shown < 2; i++) {
            long count = remaining / sizes[i];
            if (count != 0L) {
                if (out.length() > 0) {
                    out.append(' ');
                }

                out.append(count).append(' ').append(Lang.str("cpg.commands.time.unit." + keys[i]));
                remaining -= count * sizes[i];
                shown++;
            }
        }

        return out.toString();
    }

    public static String timeAgo(long seconds) {
        if (seconds < 10L) {
            return Lang.str("cpg.time.now");
        } else if (seconds < 60L) {
            return Lang.plural("cpg.time.seconds", seconds);
        } else if (seconds < 3600L) {
            return Lang.plural("cpg.time.minutes", seconds / 60L);
        } else if (seconds < 86400L) {
            long hours = seconds / 3600L;
            long minutes = seconds % 3600L / 60L;
            return minutes == 0L ? Lang.plural("cpg.time.hours", hours) : Lang.str("cpg.time.hours_minutes", hours, minutes);
        } else {
            long days = seconds / 86400L;
            long hours = seconds % 86400L / 3600L;
            return hours == 0L ? Lang.plural("cpg.time.days", days) : Lang.str("cpg.time.days_hours", days, hours);
        }
    }

    public static String world(String raw) {
        if (raw != null && !raw.isBlank()) {
            String dimension = dimensionOf(raw);
            String var10000;
            if (dimension == null) {
                var10000 = raw;
            } else {
                switch (dimension) {
                    case "minecraft:overworld":
                        var10000 = Lang.str("cpg.world.overworld");
                        break;
                    case "minecraft:the_nether":
                        var10000 = Lang.str("cpg.world.nether");
                        break;
                    default:
                        var10000 = Lang.str("cpg.world.end");
                }
            }

            return var10000;
        } else {
            return "";
        }
    }

    static String dimensionOf(String raw) {
        if (raw == null) {
            return null;
        }

        String bare = raw.startsWith("minecraft:") ? raw.substring("minecraft:".length()) : raw;

        return switch (bare) {
            case "overworld", "world" -> "minecraft:overworld";
            case "the_nether", "world_nether" -> "minecraft:the_nether";
            case "the_end", "world_the_end" -> "minecraft:the_end";
            default -> null;
        };
    }

    static boolean elsewhere(String raw, String current) {
        String dimension = dimensionOf(raw);
        return dimension != null && !dimension.equals(current);
    }

    public static String status(String cleaned) {
        String body = CoProtParser.statusBody(cleaned);

        return switch (body) {
            case "Inspector now enabled." -> Lang.str("cpg.status.enabled");
            case "Inspector now disabled." -> Lang.str("cpg.status.disabled");
            case "No messages found at this location." -> Lang.str("cpg.status.nothing");
            case "You do not have permission to do that." -> Lang.str("cpg.status.no_permission");
            case "Lookup searching. Please wait..." -> Lang.str("cpg.status.searching");
            default -> body;
        };
    }
}
