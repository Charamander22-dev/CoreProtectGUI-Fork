package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.world.item.ItemStack;

final class RowValues {
    private static final int SHOWN = 3;

    private RowValues() {
    }

    static SettingRow.Value people(List<String> names) {
        if (names.isEmpty()) {
            return SettingRow.Value.of(Lang.str("cpg.commands.value.anyone"));
        }

        List<SettingRow.IconDrawer> icons = new ArrayList<>();
        int shown = Math.min(3, names.size());

        for (int i = 0; i < shown; i++) {
            String name = names.get(i);
            icons.add((graphics, x, y, size) -> PlayerFaceExtractor.extractRenderState(graphics, Skins.skin(name), x, y, size));
        }

        return SettingRow.Value.of(icons, trailing(names, shown, names.get(0)));
    }

    static SettingRow.Value items(List<String> ids) {
        if (ids.isEmpty()) {
            return SettingRow.Value.of(Lang.str("cpg.commands.value.none"));
        }

        List<SettingRow.IconDrawer> icons = new ArrayList<>();
        int shown = Math.min(3, ids.size());

        for (int i = 0; i < shown; i++) {
            ItemStack stack = Names.stack(ids.get(i));
            if (!stack.isEmpty()) {
                icons.add((graphics, x, y, size) -> graphics.item(stack, x, y));
            }
        }

        return SettingRow.Value.of(icons, trailing(ids, shown, Names.display(ids.get(0)).getString()));
    }

    static SettingRow.Value action(String action) {
        if (action != null && !action.isEmpty()) {
            ActionStyles.Style style = ActionStyles.of(action);
            return style == null ? SettingRow.Value.of(action) : SettingRow.Value.of(List.of((graphics, x, y, size) -> {
                boolean classic = Icons.pack() == Theme.CLASSIC;
                int box = classic ? size : Icons.widthOf(style.icon());
                int tall = classic ? size : Icons.heightOf(style.icon());
                Icons.drawAction(graphics, style.verb(), style.icon(), x + (size - box) / 2, y + (size - tall) / 2, style.colour(), box);
            }), action);
        } else {
            return SettingRow.Value.of(Lang.str("cpg.commands.value.all_actions"));
        }
    }

    static SettingRow.Value time(String value) {
        long seconds = UaTime.toSeconds(value);
        return seconds > 0L ? SettingRow.Value.of(Names.duration(seconds)) : SettingRow.Value.required(Lang.str("cpg.commands.time.required"));
    }

    private static String trailing(List<String> all, int shown, String onlyName) {
        if (all.size() == 1) {
            return onlyName;
        } else {
            return all.size() > shown ? "+" + (all.size() - shown) : "";
        }
    }
}
