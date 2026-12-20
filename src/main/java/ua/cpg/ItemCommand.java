package ua.cpg;

import com.mojang.serialization.DataResult;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;

public final class ItemCommand {
    private static final List<String> SACRIFICE_ORDER = List.of(
        "minecraft:attribute_modifiers",
        "minecraft:enchantment_glint_override",
        "minecraft:custom_model_data",
        "minecraft:rarity",
        "minecraft:lore",
        "minecraft:custom_name",
        "minecraft:damage"
    );
    private static final Set<String> KEEP_LONGEST = Set.of("minecraft:enchantments", "minecraft:stored_enchantments");

    private ItemCommand() {
    }

    private static int maxLength() {
        return AdminCommand.maxLength();
    }

    public static ItemCommand.Result give(String target, ItemStack stack, int count, boolean fromServer) {
        if (stack.isEmpty()) {
            return null;
        }

        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) {
            return null;
        }

        String prefix = "give " + target + " " + id;
        String suffix = " " + count;
        Map<String, String> parts = componentParts(stack, fromServer);
        if (parts.isEmpty()) {
            return new ItemCommand.Result(prefix + suffix, ItemCommand.Fidelity.PLAIN);
        }

        for (boolean dropped = false; !parts.isEmpty(); dropped = true) {
            String command = prefix + render(parts) + suffix;
            if (command.length() <= maxLength()) {
                return new ItemCommand.Result(command, dropped ? ItemCommand.Fidelity.TRUNCATED : ItemCommand.Fidelity.FULL);
            }

            String victim = victim(parts);
            if (victim == null || parts.remove(victim) == null) {
                break;
            }
        }

        return new ItemCommand.Result(prefix + suffix, ItemCommand.Fidelity.TRUNCATED);
    }

    static String victim(Map<String, String> parts) {
        for (String candidate : SACRIFICE_ORDER) {
            if (parts.containsKey(candidate)) {
                return candidate;
            }
        }

        String longest = null;

        for (Entry<String, String> part : parts.entrySet()) {
            boolean protectedKey = KEEP_LONGEST.contains(part.getKey());
            boolean longestProtected = longest != null && KEEP_LONGEST.contains(longest);
            if (longest == null
                || longestProtected && !protectedKey
                || longestProtected == protectedKey && part.getValue().length() > parts.get(longest).length()) {
                longest = part.getKey();
            }
        }

        return longest;
    }

    private static String render(Map<String, String> parts) {
        return "[" + String.join(",", parts.values()) + "]";
    }

    private static Map<String, String> componentParts(ItemStack stack, boolean fromServer) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return new LinkedHashMap<>();
        }

        DataComponentPatch patch = stack.getComponentsPatch();
        if (!fromServer) {
            patch = patch.forget(type -> type == DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        }

        Map<String, String> parts = new LinkedHashMap<>();
        if (patch.isEmpty()) {
            return parts;
        }

        RegistryOps<Tag> ops = RegistryOps.create(NbtOps.INSTANCE, minecraft.level.registryAccess());
        DataResult<Tag> encoded = DataComponentPatch.CODEC.encodeStart(ops, patch);
        Tag tag = (Tag)encoded.result().orElse(null);
        if (tag instanceof CompoundTag compound) {
            for (Entry<String, Tag> component : compound.entrySet()) {
                String key = component.getKey();
                parts.put(key, key.startsWith("!") ? key : key + "=" + component.getValue());
            }

            return parts;
        } else {
            return parts;
        }
    }

    public enum Fidelity {
        PLAIN,
        FULL,
        TRUNCATED;
    }

    public record Result(String command, ItemCommand.Fidelity fidelity) {
    }
}
