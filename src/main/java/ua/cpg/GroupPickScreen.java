package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class GroupPickScreen extends SavedListScreen<BlockGroups.Group> {
    private static final int ROW_HEIGHT = 22;
    private static final int MAX_WIDTH = 360;
    private static final int ICON = 16;
    private static final int SAVE_WIDTH = 130;
    private final List<String> selected;
    private final Supplier<List<String>> conflicting;
    private final Runnable onChange;

    public GroupPickScreen(Screen parent, List<String> selected, Supplier<List<String>> conflicting, Runnable onChange) {
        super(parent, "cpg.commands.groups.title", "cpg.commands.groups.summary", 360, 22, "cpg.commands.groups");
        this.selected = selected;
        this.conflicting = conflicting;
        this.onChange = onChange;
    }

    @Override
    protected List<SavedListScreen.Entry<BlockGroups.Group>> entries() {
        List<SavedListScreen.Entry<BlockGroups.Group>> built = new ArrayList<>();
        List<BlockGroups.Group> ready = BlockGroups.builtIn();
        if (!ready.isEmpty()) {
            built.add(SavedListScreen.Entry.header(Lang.str("cpg.commands.groups.builtin")));
            ready.forEach(group -> built.add(SavedListScreen.Entry.of(group)));
        }

        built.add(SavedListScreen.Entry.header(Lang.str("cpg.commands.groups.mine")));
        List<BlockGroups.Group> mine = BlockGroups.saved();
        if (mine.isEmpty()) {
            built.add(SavedListScreen.Entry.none());
        } else {
            mine.forEach(group -> built.add(SavedListScreen.Entry.of(group)));
        }

        return built;
    }

    protected String nameOf(BlockGroups.Group group) {
        return group.name();
    }

    protected boolean saved(BlockGroups.Group group) {
        return group.saved();
    }

    protected void pick(BlockGroups.Group group) {
        List<String> blocked = this.conflicting.get();
        int added = 0;

        for (String id : group.ids()) {
            if (!BlockGroups.contains(this.selected, id) && !BlockGroups.contains(blocked, id)) {
                this.selected.add(id);
                added++;
            }
        }

        if (added > 0) {
            this.onChange.run();
        }

        CoreProtectGui.notice(Lang.str("cpg.commands.groups.added", String.valueOf(added), group.name()));
        Mc.setScreen(this.parent);
    }

    protected void delete(BlockGroups.Group group) {
        BlockGroups.delete(group.name());
    }

    @Override
    protected boolean canSave() {
        return !this.selected.isEmpty();
    }

    @Override
    protected Component saveLabel() {
        return Lang.tr("cpg.commands.groups.save", String.valueOf(this.selected.size()));
    }

    @Override
    protected Component saveHint() {
        return Lang.tr("cpg.commands.groups.save.hint");
    }

    @Override
    protected int saveButtonWidth() {
        return 130;
    }

    @Override
    protected void save(String name) {
        BlockGroups.save(name, List.copyOf(this.selected));
    }

    private static boolean fits(BlockGroups.Group group) {
        return BlockGroups.fitsACommand(group.ids());
    }

    private static String countOf(BlockGroups.Group group) {
        String size = String.valueOf(group.ids().size());
        return fits(group) ? Lang.str("cpg.commands.groups.count", size) : Lang.str("cpg.commands.groups.toolong", size);
    }

    private static int endInset(BlockGroups.Group group) {
        return group.saved() ? 0 : 4;
    }

    private TextFit.Line count(BlockGroups.Group group, int width) {
        float scale = Theme.now().minorScale();
        int room = width - 16 - 8 - endInset(group);
        return TextFit.line(countOf(group), (int)(room / scale), this.font::width);
    }

    private int nameRoom(BlockGroups.Group group, int width) {
        float scale = Theme.now().minorScale();
        int countWidth = Draw.scaledWidth(this.font, this.count(group, width).text(), scale);
        return Math.max(0, width - 16 - 8 - 4 - countWidth - 6);
    }

    protected void paintItem(GuiGraphicsExtractor graphics, BlockGroups.Group group, int x, int y, int width, int height) {
        Theme t = Theme.now();
        ItemStack stack = Names.stack(group.ids().isEmpty() ? "stone" : group.ids().get(0));
        if (!stack.isEmpty()) {
            graphics.item(stack, x + 3, y + (height - 16) / 2);
        }

        String name = TextFit.line(group.name(), this.nameRoom(group, width), this.font::width).text();
        graphics.text(this.font, name, x + 16 + 8, y + (height - 9) / 2, t.text, t.shadow());
        float scale = t.minorScale();
        String count = this.count(group, width).text();
        int countRight = x + width - endInset(group);
        Draw.scaledText(
            graphics,
            this.font,
            count,
            countRight - Draw.scaledWidth(this.font, count, scale),
            y + (height - Draw.scaledHeight(this.font, scale)) / 2.0F,
            fits(group) ? t.muted : t.removed,
            scale
        );
    }

    protected Component narrationOf(BlockGroups.Group group) {
        return Component.literal(group.name() + ", " + countOf(group));
    }

    protected Component tooltipOf(BlockGroups.Group group, int width) {
        Component hint = fits(group)
            ? Lang.tr("cpg.commands.groups.add.hint")
            : Lang.tr("cpg.commands.groups.toolong.hint", String.valueOf(AdminCommand.maxLength()), String.valueOf(BlockGroups.cost(group.ids())));
        boolean countCut = this.count(group, width).cut();
        if (this.font.width(group.name()) <= this.nameRoom(group, width) && !countCut) {
            return hint;
        }

        String full = countCut ? group.name() + "\n" + countOf(group) : group.name();
        return Component.literal(full).append("\n").append(hint);
    }
}
