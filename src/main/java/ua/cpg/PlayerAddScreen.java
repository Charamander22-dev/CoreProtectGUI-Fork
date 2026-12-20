package ua.cpg;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class PlayerAddScreen extends DialogScreen {
    private static final int MAX_WIDTH = 360;
    private static final int ROW_HEIGHT = 20;
    private static final int HEAD_SIZE = 16;
    private static final int SEARCH_HEIGHT = 18;
    private final List<String> selected;
    private final Runnable onChange;
    private static final int CHOSEN_MAX_ROWS = 3;
    private static final int CHOSEN_HEIGHT = 18;
    private static final int CHIP_WIDTH = 110;
    private static final int CLEAR_WIDTH = 76;
    private static final int CLEAR_HEIGHT = 14;
    private static final int HEADER_LINE = 18;
    private static final int HEADER_GAP = 6;
    private String query = "";
    private final Rebuild rebuild = new Rebuild();
    private ThemedEditBox searchBox;
    private RowList<PlayerAddScreen.Candidate> list;
    private CellGrid<String> chips;
    private List<PlayerAddScreen.Candidate> shown = List.of();
    private boolean queryChanged;
    private int chosenScrollNext = -1;
    private boolean clearArmed;
    private boolean clearedThisClick;
    private int clearX;

    public PlayerAddScreen(Screen parent, List<String> selected, Runnable onChange) {
        super(parent, Lang.str("cpg.commands.player.title"), Lang.str("cpg.commands.player.summary"), null, 360);
        this.selected = selected;
        this.onChange = onChange;
    }

    private static boolean keyboard() {
        return Minecraft.getInstance().getLastInputType().isKeyboard();
    }

    @Override
    protected int bodyHeight() {
        int columns = Math.max(1, CellGrid.cellArea(this.layout.contentWidth()) / 110);
        int chosenRows = Math.min(3, (this.selected.size() + columns - 1) / columns);
        int pool = Names.onlinePlayerNames().size() + Names.offlinePlayerCandidates().size() + Causes.ALL.size();
        return 24 + chosenRows * 18 + (chosenRows > 0 ? 6 : 0) + 18 + 6 + Math.max(1, pool) * 20;
    }

    @Override
    protected void initBody() {
        int left = this.layout.left();
        int width = this.layout.contentWidth();
        int listScroll = this.list != null && !this.queryChanged ? this.list.scroll() : -1;
        int listCursor = this.list != null && !this.queryChanged ? this.list.cursor() : -1;
        int chipScroll = this.chips == null ? 0 : this.chips.scroll();
        int chipCursor = this.chips == null ? -1 : this.chips.cursor();
        if (this.chosenScrollNext >= 0) {
            chipScroll = this.chosenScrollNext;
            this.chosenScrollNext = -1;
        }

        this.queryChanged = false;
        this.rebuild.begin();
        int headerY = this.layout.bodyTop();
        int chosenTop = headerY + 18 + 6;
        int columns = Math.max(1, CellGrid.cellArea(width) / 110);
        int chosenRows = Math.min(3, (this.selected.size() + columns - 1) / columns);
        int searchY = chosenTop + chosenRows * 18 + (chosenRows > 0 ? 6 : 0);
        this.clearX = left + CellGrid.cellArea(width);
        if (!this.selected.isEmpty()) {
            this.clearX -= 76;
            this.addRenderableWidget(
                this.rebuild
                    .keep(
                        "clear",
                        ThemedButton.of(
                            Lang.tr(this.clearArmed ? "cpg.commands.clear.confirm" : "cpg.commands.clear"),
                            b -> this.clearAll(),
                            this.clearX,
                            headerY + 2,
                            76,
                            14
                        )
                    )
            );
        }

        this.chips = null;
        if (chosenRows > 0) {
            this.chips = new CellGrid<>(left, chosenTop, width, chosenRows * 18, columns, 18, this.selected, Component::literal, this::paintChip, this::remove)
                .removing(Lang.tr("cpg.chip.remove.usage"))
                .withTooltip(name -> this.chipTooltip(name, columns))
                .withCursor(Math.min(chipCursor, this.selected.size() - 1))
                .withScroll(chipScroll);
            this.addRenderableWidget(this.rebuild.keep("chips", this.chips));
        }

        this.searchBox = Rebuild.searchBox(this.searchBox, this.font, left, searchY, width, 18, this.query, text -> {
            this.query = text;
            this.queryChanged = true;
        });
        this.searchBox.withBacking();
        this.addRenderableWidget(this.rebuild.keep("search", this.searchBox));
        this.shown = this.candidates();
        int listTop = searchY + 18 + 6;
        int listHeight = Math.max(0, this.layout.bodyBottom() - listTop) / 20 * 20;
        this.list = new RowList<>(left, listTop, width, listHeight, 20, this.shown, this::narrationOf, this::paintRow, this::add);
        this.list.withTooltip(this::rowTooltip);
        Rebuild.cursor(this.list, listCursor);
        if (listScroll >= 0) {
            this.list.withScroll(listScroll);
        }

        this.addRenderableWidget(this.rebuild.keep("list", this.list));
    }

    private List<PlayerAddScreen.Candidate> candidates() {
        String typed = this.query.strip().toLowerCase(Locale.ROOT);
        Set<String> chosen = new HashSet<>();

        for (String name : this.selected) {
            chosen.add(name.toLowerCase(Locale.ROOT));
        }

        Set<String> onlineLower = new HashSet<>();
        List<PlayerAddScreen.Candidate> pool = new ArrayList<>();

        for (String name : Names.onlinePlayerNames()) {
            onlineLower.add(name.toLowerCase(Locale.ROOT));
            pool.add(new PlayerAddScreen.Candidate(name, true, false));
        }

        for (String name : Names.offlinePlayerCandidates()) {
            if (!onlineLower.contains(name.toLowerCase(Locale.ROOT))) {
                pool.add(new PlayerAddScreen.Candidate(name, false, false));
            }
        }

        for (String cause : Causes.ALL) {
            pool.add(new PlayerAddScreen.Candidate(cause, false, true));
        }

        List<PlayerAddScreen.Candidate> found = new ArrayList<>();

        for (PlayerAddScreen.Candidate candidate : pool) {
            String lower = candidate.name().toLowerCase(Locale.ROOT);
            if (!chosen.contains(lower) && lower.contains(typed)) {
                found.add(candidate);
            }
        }

        found.sort(
            Comparator.comparing(PlayerAddScreen.Candidate::cause)
                .thenComparing(Comparator.comparing(PlayerAddScreen.Candidate::online).reversed())
                .thenComparing(c -> c.name().toLowerCase(Locale.ROOT))
        );
        return found;
    }

    private void add(PlayerAddScreen.Candidate candidate) {
        this.clearArmed = false;
        this.selected.add(candidate.name());
        this.onChange.run();
        this.chosenScrollNext = Integer.MAX_VALUE;
        this.rebuild.focusNext(keyboard() ? "list" : "search");
        this.rebuildWidgets();
    }

    private void remove(int index) {
        if (index >= 0 && index < this.selected.size()) {
            this.clearArmed = false;
            this.selected.remove(index);
            this.onChange.run();
            this.rebuild.focusNext(keyboard() && this.selected.size() > 0 ? "chips" : "search");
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
            this.chosenScrollNext = 0;
            this.onChange.run();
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
            Rebuild.cursorOnFocus(focused);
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
        int headerY = this.layout.bodyTop();
        String label = this.selected.isEmpty()
            ? Lang.str("cpg.commands.block.chosen.none")
            : Lang.str("cpg.commands.block.chosen", String.valueOf(this.selected.size()));
        int room = this.clearX - this.layout.left() - (this.selected.isEmpty() ? 0 : 4);
        this.paintLine(graphics, label, this.layout.left(), headerY + (18 - 9) / 2, room, mouseX, mouseY);
        if (this.shown.isEmpty()) {
            this.paintLine(
                graphics, Lang.str("cpg.commands.search.none"), this.layout.left() + 4, this.list.getY() + 4, this.layout.contentWidth() - 4, mouseX, mouseY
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

    private void paintChip(GuiGraphicsExtractor graphics, String name, int x, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        if (hovered && t == Theme.CLASSIC) {
            Draw.vanillaSelection(graphics, x, y, x + width - 2, y + height - 2, false);
        } else if (hovered) {
            Draw.rounded(graphics, x, y, x + width - 2, y + height - 2, t.radius(), t.dangerSoft());
        }

        int headY = y + (height - 2 - 12) / 2;
        if (Causes.isCause(name)) {
            ItemStack stack = Names.stack(Causes.iconId(name));
            if (!stack.isEmpty()) {
                graphics.item(stack, x + 2, headY);
            } else {
                Draw.placeholderIcon(graphics, this.font, Causes.bare(name), x + 2, headY, 12, t.muted);
            }
        } else {
            PlayerFaceExtractor.extractRenderState(graphics, Skins.skin(name), x + 2, headY, 12);
        }

        String fitted = TextFit.line(name, width - 20, this.font::width).text();
        graphics.text(this.font, fitted, x + 17, y + (height - 2 - 9) / 2, t.text, t.shadow());
    }

    private Component chipTooltip(String name, int columns) {
        Component remove = Lang.tr("cpg.commands.block.chosen.remove");
        int cellWidth = CellGrid.cellArea(this.layout.contentWidth()) / columns;
        return this.font.width(name) > cellWidth - 20 ? Component.literal(name + " — ").append(remove) : remove;
    }

    private String statusOf(PlayerAddScreen.Candidate candidate) {
        return candidate.cause()
            ? Lang.str("cpg.commands.player.cause")
            : Lang.str(candidate.online() ? "cpg.commands.player.online" : "cpg.commands.player.offline");
    }

    private Component narrationOf(PlayerAddScreen.Candidate candidate) {
        return Component.literal(candidate.name() + ", " + this.statusOf(candidate));
    }

    private int bodyWidth(int width) {
        return Math.min(width, this.list.getWidth() - 6 - 2);
    }

    private int nameRoom(PlayerAddScreen.Candidate candidate, int width) {
        width = this.bodyWidth(width);
        int statusWidth = Draw.scaledWidth(this.font, this.statusOf(candidate), Theme.now().minorScale());
        return width - 4 - 16 - 6 - statusWidth - 6 - 4;
    }

    private Component rowTooltip(PlayerAddScreen.Candidate candidate) {
        return this.font.width(candidate.name()) > this.nameRoom(candidate, this.list.rowWidth()) ? Component.literal(candidate.name()) : null;
    }

    private void paintRow(GuiGraphicsExtractor graphics, PlayerAddScreen.Candidate candidate, int x, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        int headX = x + 4;
        int headY = y + (height - 16) / 2;
        if (candidate.cause()) {
            ItemStack stack = Names.stack(Causes.iconId(candidate.name()));
            if (!stack.isEmpty()) {
                graphics.item(stack, headX, headY);
            } else {
                Draw.placeholderIcon(graphics, this.font, Causes.bare(candidate.name()), headX, headY, 16, t.muted);
            }
        } else {
            PlayerFaceExtractor.extractRenderState(graphics, Skins.skin(candidate.name()), headX, headY, 16);
            int dotColour = candidate.online() ? t.added : t.muted;
            graphics.fill(headX + 16 - 3, headY + 16 - 3, headX + 16 + 1, headY + 16 + 1, t.frame());
            graphics.fill(headX + 16 - 2, headY + 16 - 2, headX + 16, headY + 16, dotColour);
        }

        String name = TextFit.line(candidate.name(), this.nameRoom(candidate, width), this.font::width).text();
        graphics.text(this.font, name, headX + 16 + 6, y + (height - 9) / 2, t.text, t.shadow());
        String status = this.statusOf(candidate);
        float scale = t.minorScale();
        int statusWidth = Draw.scaledWidth(this.font, status, scale);
        Draw.scaledText(
            graphics,
            this.font,
            status,
            x + this.bodyWidth(width) - statusWidth - 6,
            y + (height - Draw.scaledHeight(this.font, scale)) / 2.0F,
            candidate.online() && !candidate.cause() ? t.added : t.muted,
            scale
        );
    }

    private record Candidate(String name, boolean online, boolean cause) {
    }
}
