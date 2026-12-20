package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class BlockAddScreen extends DialogScreen {
    private static final int MAX_WIDTH = 380;
    private static final int CELL_SIZE = 24;
    private static final int SEARCH_HEIGHT = 18;
    private static final int COLUMN_STEP_WIDTH = 16;
    private static final int COLUMN_BADGE_WIDTH = 22;
    private static final int CONTROL_GAP = 2;
    private static final int CONTROL_WIDTH = 58;
    private static final int CLEAR_WIDTH = 76;
    private static final int CLEAR_HEIGHT = 14;
    private static final int HEADER_LINE = 18;
    private static final int HEADER_GAP = 6;
    private static final int SELECTED_MAX_ROWS = 3;
    private final List<String> selected;
    private final Supplier<List<String>> candidates;
    private final Supplier<List<String>> conflicting;
    private final Runnable onChange;
    private String query = "";
    private final Rebuild rebuild = new Rebuild();
    private ThemedEditBox searchBox;
    private CellGrid<String> grid;
    private CellGrid<String> chips;
    private List<String> shown = List.of();
    private boolean queryChanged;
    private int selectedScrollNext = -1;
    private boolean clearArmed;
    private boolean clearedThisClick;
    private int labelRoom;
    private int searchY;
    private int badgeX;

    public BlockAddScreen(
        Screen parent, List<String> selected, Supplier<List<String>> candidates, Supplier<List<String>> conflicting, String titleKey, Runnable onChange
    ) {
        super(parent, Lang.str(titleKey), Lang.str("cpg.commands.block.summary"), null, 380);
        this.selected = selected;
        this.candidates = candidates;
        this.conflicting = conflicting;
        this.onChange = onChange;
    }

    private static boolean keyboard() {
        return Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    private static int columns() {
        return Config.get().pickerColumns;
    }

    @Override
    protected int bodyHeight() {
        int selectedRows = Math.min(3, (this.selected.size() + columns() - 1) / columns());
        int gridRows = Math.max(1, (this.candidates.get().size() + columns() - 1) / columns());
        return 24 + selectedRows * 24 + (selectedRows > 0 ? 6 : 0) + 18 + 6 + gridRows * 24;
    }

    @Override
    protected void initBody() {
        int left = this.layout.left();
        int width = this.layout.contentWidth();
        int gridScroll = this.grid == null ? 0 : this.grid.scroll();
        int gridCursor = this.grid != null && !this.queryChanged ? this.grid.cursor() : -1;
        int chipScroll = this.chips == null ? 0 : this.chips.scroll();
        int chipCursor = this.chips == null ? -1 : this.chips.cursor();
        if (this.selectedScrollNext >= 0) {
            chipScroll = this.selectedScrollNext;
            this.selectedScrollNext = -1;
        }

        this.queryChanged = false;
        this.rebuild.begin();
        int headerY = this.layout.bodyTop();
        int selectedTop = headerY + 18 + 6;
        int selectedRows = Math.min(3, (this.selected.size() + columns() - 1) / columns());
        this.searchY = selectedTop + selectedRows * 24 + (selectedRows > 0 ? 6 : 0);
        int lineY = headerY + 2;
        int lineRight = left + CellGrid.cellArea(width);
        if (!this.selected.isEmpty()) {
            this.addRenderableWidget(
                this.rebuild
                    .keep(
                        "clear",
                        ThemedButton.of(
                            Lang.tr(this.clearArmed ? "cpg.commands.clear.confirm" : "cpg.commands.clear"), b -> this.clearAll(), lineRight - 76, lineY, 76, 14
                        )
                    )
            );
            lineRight -= 80;
        }

        this.addRenderableWidget(
            this.rebuild
                .keep(
                    "groups",
                    ThemedButton.of(
                            Lang.tr("cpg.commands.groups"),
                            b -> Mc.setScreen(new GroupPickScreen(this, this.selected, this.conflicting, this.onChange)),
                            lineRight - 76,
                            lineY,
                            76,
                            14
                        )
                        .withExplanation(Lang.tr("cpg.commands.groups.hint"))
                )
        );
        this.labelRoom = lineRight - 76 - 4 - left;
        this.chips = null;
        if (selectedRows > 0) {
            this.chips = new CellGrid<>(
                    left, selectedTop, width, selectedRows * 24, columns(), 24, this.selected, Names::display, this::paintChip, this::removeSelected
                )
                .removing(Lang.tr("cpg.chip.remove.usage"))
                .withTooltip(id -> Component.literal(Names.display(id).getString() + " — " + Lang.str("cpg.commands.block.chosen.remove")))
                .withCursor(Math.min(chipCursor, this.selected.size() - 1))
                .withScroll(chipScroll);
            this.addRenderableWidget(this.rebuild.keep("chips", this.chips));
        }

        int searchWidth = width - 58 - 8;
        this.searchBox = Rebuild.searchBox(this.searchBox, this.font, left, this.searchY, searchWidth, 18, this.query, text -> {
            this.query = text;
            this.queryChanged = true;
        });
        this.searchBox.withBacking();
        this.addRenderableWidget(this.rebuild.keep("search", this.searchBox));
        int stepX = left + searchWidth + 8;
        ThemedButton minusButton = ThemedButton.of(Component.literal("−"), b -> {
            Config.get().pickerColumns = Math.max(3, Config.get().pickerColumns - 1);
            Config.get().save();
            this.rebuildWidgets();
        }, stepX, this.searchY, 16, 18);
        minusButton.withNarration(Lang.tr("cpg.commands.block.columns.fewer")).setTooltip(Draw.tooltip(Lang.tr("cpg.commands.block.columns.fewer")));
        this.addRenderableWidget(this.rebuild.keep("fewer", minusButton));
        this.badgeX = stepX + 16 + 2;
        ThemedButton plusButton = ThemedButton.of(Component.literal("+"), b -> {
            Config.get().pickerColumns = Math.min(12, Config.get().pickerColumns + 1);
            Config.get().save();
            this.rebuildWidgets();
        }, this.badgeX + 22 + 2, this.searchY, 16, 18);
        plusButton.withNarration(Lang.tr("cpg.commands.block.columns.more")).setTooltip(Draw.tooltip(Lang.tr("cpg.commands.block.columns.more")));
        this.addRenderableWidget(this.rebuild.keep("more", plusButton));
        this.shown = this.matching();
        int gridTop = this.searchY + 18 + 6;
        this.grid = new CellGrid<>(
                left, gridTop, width, Math.max(0, this.layout.bodyBottom() - gridTop), columns(), 24, this.shown, Names::display, this::paintCell, this::add
            )
            .withTooltip(Names::display)
            .withCursor(Math.min(gridCursor, this.shown.size() - 1))
            .withScroll(gridScroll);
        this.addRenderableWidget(this.rebuild.keep("grid", this.grid));
    }

    private static boolean matches(String candidate, String typed) {
        return !typed.isEmpty() && !candidate.toLowerCase(Locale.ROOT).contains(typed)
            ? Names.display(candidate).getString().toLowerCase(Locale.ROOT).contains(typed)
            : true;
    }

    private List<String> matching() {
        String typed = this.query.strip().toLowerCase(Locale.ROOT);
        List<String> taken = new ArrayList<>(this.selected);
        taken.addAll(this.conflicting.get());
        List<String> found = new ArrayList<>();

        for (String candidate : this.candidates.get()) {
            if (!contains(taken, candidate) && matches(candidate, typed)) {
                found.add(candidate);
            }
        }

        return found;
    }

    private static boolean contains(List<String> ids, String id) {
        for (String existing : ids) {
            if (existing.equalsIgnoreCase(id)) {
                return true;
            }
        }

        return false;
    }

    private void add(int index) {
        if (index >= 0 && index < this.shown.size()) {
            this.clearArmed = false;
            this.selected.add(this.shown.get(index));
            this.onChange.run();
            this.selectedScrollNext = Integer.MAX_VALUE;
            this.rebuild.focusNext(keyboard() ? "grid" : "search");
            this.rebuildWidgets();
        }
    }

    private void clearAll() {
        this.clearedThisClick = true;
        this.rebuild.focusNext("clear");
        if (!this.clearArmed) {
            this.clearArmed = true;
            this.rebuildWidgets();
        } else {
            this.clearArmed = false;
            this.selected.clear();
            this.selectedScrollNext = 0;
            this.onChange.run();
            this.rebuildWidgets();
        }
    }

    private void removeSelected(int index) {
        if (index >= 0 && index < this.selected.size()) {
            this.clearArmed = false;
            this.selected.remove(index);
            this.onChange.run();
            this.rebuild.focusNext(keyboard() && !this.selected.isEmpty() ? "chips" : "search");
            this.rebuildWidgets();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        boolean handled = super.mouseClicked(event, doubled);
        if (this.clearArmed && !this.clearedThisClick) {
            this.clearArmed = false;
            if (Mc.screen() == this) {
                this.rebuildWidgets();
            }
        }

        this.clearedThisClick = false;
        return handled;
    }

    @Override
    protected void setInitialFocus() {
        if (this.rebuild.target("search", keyboard()) instanceof GuiEventListener widget) {
            this.setInitialFocus(widget);
        }
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        if (focused == null || this.children().contains(focused)) {
            super.setFocused(focused);
            this.rebuild.focusChanged(focused);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.queryChanged) {
            this.rebuildWidgets();
        }

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        String label = this.selected.isEmpty()
            ? Lang.str("cpg.commands.block.chosen.none")
            : Lang.str("cpg.commands.block.chosen", String.valueOf(this.selected.size()));
        this.paintLine(graphics, label, this.layout.left(), this.layout.bodyTop() + (18 - 9) / 2, this.labelRoom, mouseX, mouseY);
        this.paintColumnBadge(graphics, mouseX, mouseY);
        if (this.shown.isEmpty()) {
            this.paintLine(
                graphics, Lang.str("cpg.commands.search.none"), this.layout.left() + 4, this.grid.getY() + 4, this.layout.contentWidth() - 4, mouseX, mouseY
            );
        }
    }

    private void paintLine(GuiGraphicsExtractor graphics, String text, int x, int y, int room, int mouseX, int mouseY) {
        Theme t = Theme.now();
        TextFit.Line line = TextFit.line(text, room, this.font::width);
        graphics.text(this.font, line.text(), x, y, t.muted, t.shadow());
        if (line.cut() && mouseX >= x && mouseX < x + room && mouseY >= y && mouseY < y + 9) {
            Draw.tooltipNow(graphics, this.font, this.font.split(Component.literal(text), 220), mouseX, mouseY);
        }
    }

    private void paintCellFrame(GuiGraphicsExtractor graphics, int x, int y, int cw) {
        int edge = Theme.now().cellEdge();
        graphics.fill(x, y, x + cw, y + 1, edge);
        graphics.fill(x, y, x + 1, y + 24, edge);
        graphics.fill(x, y + 24 - 1, x + cw, y + 24, edge);
        graphics.fill(x + cw - 1, y, x + cw, y + 24, edge);
    }

    private void paintCell(GuiGraphicsExtractor graphics, String id, int x, int y, int cw, int height, boolean hovered) {
        Theme t = Theme.now();
        ItemStack stack = Names.stack(id);
        int iconX = x + (cw - 16) / 2;
        int iconY = y + 4;
        if (t == Theme.CLASSIC) {
            Draw.vanillaSlot(graphics, iconX, iconY, hovered, stack.isEmpty() ? null : () -> graphics.item(stack, iconX, iconY));
        } else {
            this.paintCellFrame(graphics, x, y, cw);
            if (hovered) {
                Draw.rounded(graphics, x + 1, y + 1, x + cw - 1, y + 24 - 1, t.radius(), t.hover());
            }

            if (!stack.isEmpty()) {
                graphics.item(stack, iconX, iconY);
            } else {
                Draw.rounded(graphics, iconX, iconY, iconX + 16, iconY + 16, 2, t.hover());
            }
        }
    }

    private void paintChip(GuiGraphicsExtractor graphics, String id, int x, int y, int cw, int height, boolean hovered) {
        Theme t = Theme.now();
        if (t == Theme.CLASSIC) {
            Draw.vanillaSlot(graphics, x + (cw - 16) / 2, y + 4, hovered, () -> this.paintCellIcon(graphics, id, x, y, cw));
        } else {
            this.paintCellFrame(graphics, x, y, cw);
            if (hovered) {
                Draw.rounded(graphics, x + 1, y + 1, x + cw - 1, y + 24 - 1, t.radius(), t.dangerSoft());
            }

            this.paintCellIcon(graphics, id, x, y, cw);
        }
    }

    private void paintCellIcon(GuiGraphicsExtractor graphics, String id, int x, int y, int cw) {
        ItemStack stack = Names.stack(id);
        int iconX = x + (cw - 16) / 2;
        int iconY = y + 4;
        if (!stack.isEmpty()) {
            graphics.item(stack, iconX, iconY);
        } else {
            Draw.placeholderIcon(graphics, this.font, Names.display(id).getString(), iconX, iconY, 16, Theme.now().muted);
        }
    }

    private void paintColumnBadge(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Theme t = Theme.now();
        int badgeBottom = this.searchY + 18;
        DialogChrome.fieldBacking(graphics, this.badgeX, this.searchY, this.badgeX + 22, badgeBottom);
        String count = String.valueOf(columns());
        int textX = this.badgeX + (22 - this.font.width(count)) / 2;
        graphics.text(this.font, count, textX, this.searchY + (18 - 9) / 2, t.text, t.shadow());
        if (mouseX >= this.badgeX && mouseX < this.badgeX + 22 && mouseY >= this.searchY && mouseY < badgeBottom) {
            Draw.tooltipNow(graphics, this.font, Lang.tr("cpg.commands.block.columns", count), mouseX, mouseY);
        }
    }
}
