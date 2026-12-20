package ua.cpg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments.Mutable;

public final class Enchantments {
    private static final Map<String, Integer> ROMAN = Map.ofEntries(
        Map.entry("i", 1),
        Map.entry("ii", 2),
        Map.entry("iii", 3),
        Map.entry("iv", 4),
        Map.entry("v", 5),
        Map.entry("vi", 6),
        Map.entry("vii", 7),
        Map.entry("viii", 8),
        Map.entry("ix", 9),
        Map.entry("x", 10)
    );
    private static final Map<String, String> ALIASES = Map.of("curse of vanishing", "vanishing_curse", "curse of binding", "binding_curse");
    private static Map<String, Holder<Enchantment>> index;
    private static int indexSize = -1;

    private Enchantments() {
    }

    private static Map<String, Holder<Enchantment>> index() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return Map.of();
        }

        Registry<Enchantment> registry;
        try {
            registry = minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        } catch (RuntimeException e) {
            return Map.of();
        }

        if (index != null && indexSize == registry.size()) {
            return index;
        }

        Map<String, Holder<Enchantment>> built = new HashMap<>();
        registry.listElements().forEach(holder -> {
            holder.unwrapKey().ifPresent(key -> built.put(key.identifier().getPath(), holder));
            built.put(normalise(Enchantment.getFullname(holder, 1).getString().replaceAll("\\s+[IVX]+$", "")), holder);
        });
        index = built;
        indexSize = registry.size();
        return built;
    }

    private static String normalise(String text) {
        return text.strip().toLowerCase(Locale.ROOT).replace(' ', '_');
    }

    private static Enchantments.Parsed parse(String line, Map<String, Holder<Enchantment>> index) {
        String text = line.strip();
        if (text.isEmpty()) {
            return null;
        }

        int level = 1;
        int lastSpace = text.lastIndexOf(32);
        if (lastSpace > 0) {
            Integer roman = ROMAN.get(text.substring(lastSpace + 1).toLowerCase(Locale.ROOT));
            if (roman != null) {
                level = roman;
                text = text.substring(0, lastSpace).strip();
            }
        }

        String alias = ALIASES.get(text.toLowerCase(Locale.ROOT));
        Holder<Enchantment> holder = index.get(alias != null ? alias : normalise(text));
        return holder == null ? null : new Enchantments.Parsed(holder, level);
    }

    public static ItemStack enrich(ItemStack base, List<String> lines, boolean storedOnBook) {
        if (!base.isEmpty() && !lines.isEmpty()) {
            ItemStack stack = base.copy();
            Map<String, Holder<Enchantment>> index = index();
            List<Component> leftovers = new ArrayList<>();
            boolean applied = false;

            for (String line : lines) {
                Enchantments.Parsed parsed = parse(line, index);
                if (parsed == null) {
                    leftovers.add(Component.literal(line));
                } else {
                    if (storedOnBook) {
                        stack.set(
                            DataComponents.STORED_ENCHANTMENTS,
                            withEntry(stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY), parsed.enchantment(), parsed.level())
                        );
                    } else {
                        stack.enchant(parsed.enchantment(), parsed.level());
                    }

                    applied = true;
                }
            }

            if (!leftovers.isEmpty()) {
                stack.set(DataComponents.LORE, new ItemLore(leftovers));
            }

            if (!applied) {
                stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
            }

            return stack;
        } else {
            return base;
        }
    }

    private static ItemEnchantments withEntry(ItemEnchantments current, Holder<Enchantment> enchantment, int level) {
        Mutable mutable = new Mutable(current);
        mutable.set(enchantment, level);
        return mutable.toImmutable();
    }

    private record Parsed(Holder<Enchantment> enchantment, int level) {
    }
}
