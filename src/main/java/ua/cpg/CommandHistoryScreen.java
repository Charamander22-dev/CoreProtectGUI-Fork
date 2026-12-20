package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class CommandHistoryScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 26;
    private static final int MAX_WIDTH = 400;
    private static final int INSET = 4;
    private final String verb;
    private final Consumer<Templates.Saved> apply;
    private final Rebuild rebuild = new Rebuild();
    private List<Templates.Recent> entries = List.of();
    private RowList<Templates.Recent> list;
    private boolean clearArmed;
    private boolean clearPressed;

    public CommandHistoryScreen(Screen parent, String verb, Consumer<Templates.Saved> apply) {
        super(parent, Lang.str("cpg.commands.history.title"), Lang.str("cpg.commands.history.summary"), null, 400);
        this.verb = verb;
        this.apply = apply;
    }

    @Override
    protected int bodyHeight() {
        return Math.max(1, Templates.history(this.verb).size()) * 26;
    }

    @Override
    protected void initBody() {
        int scroll = this.list == null ? -1 : this.list.scroll();
        int cursor = this.list == null ? -1 : this.list.cursor();
        this.rebuild.begin();
        this.entries = Templates.history(this.verb);
        this.list = new RowList<>(
            this.layout.left(),
            this.layout.bodyTop(),
            this.layout.contentWidth(),
            this.layout.bodyBottom() - this.layout.bodyTop(),
            26,
            this.entries,
            this::narrationOf,
            this::paintRow,
            this::load
        );
        this.list.withTooltip(this::tooltipOf);
        Rebuild.cursor(this.list, cursor);
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }

        this.addRenderableWidget(this.rebuild.keep("list", this.list));
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        List<DialogScreen.FooterButton> buttons = new ArrayList<>(super.footerButtons());
        if (!this.entries.isEmpty()) {
            buttons.add(
                new DialogScreen.FooterButton(
                    Lang.tr(this.clearArmed ? "cpg.commands.history.clear.confirm" : "cpg.commands.history.clear"), this::clear, false
                )
            );
        }

        return buttons;
    }

    private void load(Templates.Recent recent) {
        this.apply.accept(recent.filters.copy());
        Telemetry.count("history");
        CoreProtectGui.notice(Lang.str("cpg.commands.history.loaded", Templates.preview(this.verb, recent.filters)));
        Mc.setScreen(this.parent);
    }

    private void clear() {
        this.clearPressed = true;
        this.rebuild.focusNext("clear");
        if (!this.clearArmed) {
            this.clearArmed = true;
            this.rebuildWidgets();
        } else {
            this.clearArmed = false;
            Templates.clearHistory(this.verb);
            this.rebuildWidgets();
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (ThemedButton.dropsDoubleClick(doubled, this.clearArmed)) {
            return true;
        }

        boolean handled = super.mouseClicked(event, doubled);
        if (this.clearArmed && !this.clearPressed) {
            this.clearArmed = false;
            if (Mc.screen() == this) {
                this.rebuildWidgets();
            }
        }

        this.clearPressed = false;
        return handled;
    }

    @Override
    protected void setInitialFocus() {
        boolean keyboard = Minecraft.getInstance().getLastInputType().isKeyboard();
        Object target = this.rebuild.target("list", keyboard);
        if (keyboard && this.rebuild.focusIs("clear") && !this.entries.isEmpty()) {
            target = this.footer(1);
        }

        if (target instanceof GuiEventListener widget) {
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

    private String timeOf(Templates.Recent recent) {
        long secondsAgo = Math.max(0L, (System.currentTimeMillis() - recent.at) / 1000L);
        return Names.timeAgo(secondsAgo);
    }

    private int commandRoom() {
        return (int)((this.list.rowWidth() - 8) / Theme.now().minorScale());
    }

    private Component narrationOf(Templates.Recent recent) {
        return Component.literal(this.timeOf(recent) + ", " + Templates.preview(this.verb, recent.filters));
    }

    private Component tooltipOf(Templates.Recent recent) {
        String time = this.timeOf(recent);
        String command = Templates.preview(this.verb, recent.filters);
        String cut = (this.font.width(time) > this.list.rowWidth() - 8 ? time + "\n" : "")
            + (this.font.width(command) > this.commandRoom() ? command + "\n" : "");
        return Component.literal(cut).append(Lang.tr("cpg.commands.history.load.hint"));
    }

    private void paintRow(GuiGraphicsExtractor graphics, Templates.Recent recent, int x, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        String time = TextFit.line(this.timeOf(recent), width - 8, this.font::width).text();
        graphics.text(this.font, time, x + 4, y + 3, t.text, t.shadow());
        float scale = t.minorScale();
        String command = TextFit.line(Templates.preview(this.verb, recent.filters), this.commandRoom(), this.font::width).text();
        Draw.scaledText(graphics, this.font, command, x + 4, y + 3 + 9 + 1, t.muted, scale);
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.entries.isEmpty()) {
            Theme t = Theme.now();
            String none = Lang.str("cpg.commands.history.none");
            int room = this.layout.contentWidth() - 4;
            TextFit.Line line = TextFit.line(none, room, this.font::width);
            int y = this.layout.bodyTop() + 4;
            graphics.text(this.font, line.text(), this.layout.left() + 4, y, t.muted, t.shadow());
            if (line.cut() && mouseX >= this.layout.left() && mouseX < this.layout.right() && mouseY >= y && mouseY < y + 9) {
                Draw.tooltipNow(graphics, this.font, this.font.split(Component.literal(none), 220), mouseX, mouseY);
            }
        }
    }
}
