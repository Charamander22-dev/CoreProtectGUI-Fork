package ua.cpg;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class CommandsScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 26;
    private static final int MAX_WIDTH = 360;
    private static final int TEXT_INSET = 6;
    private static final int TITLE_HEIGHT = 14;
    private static final int SPREAD_ROW = 24;
    private static final int SPREAD_LIST_TOP = 50;
    private static final int ATLAS_PAGE_WIDTH = 200;
    private static final int MIN_PAGE_WIDTH = 150;
    private static final int SINGLE_LIST_TOP = 36;
    private final List<CommandsScreen.Entry> entries = List.of(
        CommandsScreen.Entry.title("cpg.commands.section.lookup"),
        new CommandsScreen.Entry("cpg.commands.lookup", () -> Mc.setScreen(new LookupScreen(this))),
        new CommandsScreen.Entry("cpg.commands.inspect", () -> this.sendBare("inspect")),
        new CommandsScreen.Entry("cpg.commands.near", () -> this.sendBare("near")),
        CommandsScreen.Entry.title("cpg.commands.section.rollback"),
        CommandsScreen.Entry.form("cpg.commands.rollback", () -> Mc.setScreen(new RollbackScreen(this))),
        CommandsScreen.Entry.form("cpg.commands.restore", () -> Mc.setScreen(new RestoreScreen(this))),
        CommandsScreen.Entry.title("cpg.commands.section.preview"),
        new CommandsScreen.Entry("cpg.commands.undo", () -> this.sendBare("undo"), "cpg.commands.undo.confirm"),
        new CommandsScreen.Entry("cpg.commands.apply", () -> this.sendBare("apply"), "cpg.commands.apply.confirm"),
        new CommandsScreen.Entry("cpg.commands.cancel", () -> this.sendBare("cancel")),
        CommandsScreen.Entry.title("cpg.commands.section.maintenance"),
        CommandsScreen.Entry.form("cpg.commands.purge", () -> Mc.setScreen(new PurgeScreen(this))),
        new CommandsScreen.Entry("cpg.commands.reload", () -> this.sendBare("reload")),
        new CommandsScreen.Entry("cpg.commands.status", () -> this.sendBare("status")),
        new CommandsScreen.Entry("cpg.commands.help", this::sendHelp)
    );
    private String armed;
    private RowList<CommandsScreen.Entry> list;
    private List<CommandsScreen.Entry> listItems;
    private RowList<CommandsScreen.Entry> rightPage;
    private List<CommandsScreen.Entry> rightItems;
    private Atlas.Book book;
    private TextFit.Lines summaryFit;
    private int focusedChild = -1;
    private int heldKey = -1;

    public CommandsScreen(Screen parent) {
        super(parent, Lang.str("cpg.commands.title"), Lang.str("cpg.commands.summary"), null, 360);
    }

    @Override
    protected boolean drawsOwnFrame() {
        return this.book != null;
    }

    @Override
    protected int bodyHeight() {
        if (!Theme.now().textured()) {
            return this.entries.stream().mapToInt(e -> e.isTitle() ? 14 : 26).sum();
        }

        if (this.spreadPage() < 150) {
            return -1;
        }

        int chrome = this.layout.bodyTop() - this.layout.panelTop() + this.layout.footerY() - this.layout.bodyBottom();
        return this.spreadHeight() + 4 - chrome;
    }

    @Override
    protected void initBody() {
        this.heldKey = -1;
        CommandsScreen.Entry leftAt = cursorOn(this.list, this.listItems);
        CommandsScreen.Entry rightAt = cursorOn(this.rightPage, this.rightItems);
        int scroll = this.list == null ? 0 : this.list.scroll();
        this.book = null;
        this.rightPage = null;
        this.rightItems = null;
        int x = this.layout.left();
        int top = this.layout.bodyTop();
        int w = this.layout.contentWidth();
        int bottom = this.layout.bodyBottom();
        if (Theme.now().textured()) {
            int bookBottom = this.layout.footerY() - 4;
            int page = this.spreadPage();
            Atlas.Book spread = Atlas.spread(this.width / 2, this.layout.panelTop(), bookBottom, page);
            if (page >= 150 && this.spreadFits(spread)) {
                this.book = spread;
            } else {
                w = Math.min(w, this.width - 8 - 36 - 22 - 4);
                this.book = Atlas.single(this.width / 2, this.layout.panelTop(), bookBottom, w);
                x = this.book.leftContentLeft();
                top = this.book.contentTop() + 36;
                bottom = this.book.contentBottom();
            }

            if (this.children().getFirst() instanceof AbstractWidget close) {
                close.setPosition(this.book.right() - 18, this.book.top() + 2);
            }

            this.summaryFit = TextFit.wrap(
                Lang.str("cpg.commands.summary"), this.summaryTo() - this.summaryFrom(), this.book.spread() ? 2 : 1, this.font::width
            );
        }

        if (this.book != null && this.book.spread()) {
            int listTop = this.book.contentTop() + 50;
            int pageWidth = this.book.leftContentRight() - this.book.leftContentLeft();
            int listHeight = this.spreadRows() * 24;
            this.listItems = this.pageItems(false);
            this.rightItems = this.pageItems(true);
            this.list = this.rows(this.listItems, this.book.leftContentLeft(), listTop, pageWidth, listHeight, 24, 0, leftAt, rightAt);
            this.rightPage = this.rows(this.rightItems, this.book.rightContentLeft(), listTop, pageWidth, listHeight, 24, 0, leftAt, rightAt);
            this.addRenderableWidget(this.list);
            this.addRenderableWidget(this.rightPage);
        } else {
            this.listItems = this.entries;
            this.list = this.rows(this.entries, x, top, w, bottom - top, 26, scroll, leftAt, rightAt);
            this.addRenderableWidget(this.list);
        }

        if (this.focusedChild >= 0 && this.focusedChild < this.children().size() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.setFocused(this.children().get(this.focusedChild));
        }
    }

    private RowList<CommandsScreen.Entry> rows(
        List<CommandsScreen.Entry> items, int x, int y, int w, int h, int rowHeight, int scroll, CommandsScreen.Entry leftAt, CommandsScreen.Entry rightAt
    ) {
        RowList<CommandsScreen.Entry> rows = new RowList<>(x, y, w, Math.max(rowHeight, h), rowHeight, items, this::spoken, this::paintRow, this::press)
            .withTooltip(this::tooltipFor)
            .withRowHeights(entry -> entry.isTitle() ? 14 : rowHeight)
            .withPickable(entry -> !entry.isTitle())
            .withScroll(scroll);

        for (CommandsScreen.Entry at : new CommandsScreen.Entry[]{rightAt, leftAt}) {
            if (at != null && items.contains(at)) {
                rows.withCursorOn(at);
            }
        }

        return rows.withCursorOnFirst();
    }

    private static CommandsScreen.Entry cursorOn(RowList<CommandsScreen.Entry> rows, List<CommandsScreen.Entry> items) {
        return rows != null && rows.cursor() >= 0 ? items.get(rows.cursor()) : null;
    }

    private List<CommandsScreen.Entry> pageItems(boolean changesWorld) {
        return this.entries.stream().filter(entry -> !entry.isTitle() && entry.changesWorld() == changesWorld).toList();
    }

    private int spreadPage() {
        return Math.min(200, Atlas.spreadContent(this.width - 8));
    }

    private int spreadRows() {
        return Math.max(this.pageItems(true).size(), this.pageItems(false).size());
    }

    private int spreadHeight() {
        int content = 50 + this.spreadRows() * 24 - 4;
        return 15 + content + 10 - 2 + 9 + 6;
    }

    private boolean spreadFits(Atlas.Book spread) {
        return spread.contentTop() + 50 + this.spreadRows() * 24 - 4 <= spread.contentBottom();
    }

    @Override
    public void resize(int width, int height) {
        boolean onRight = this.getFocused() != null && this.getFocused() == this.rightPage;
        boolean onPage = onRight || this.getFocused() != null && this.getFocused() == this.list;
        super.resize(width, height);
        if (onPage && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.setFocused(onRight && this.rightPage != null ? this.rightPage : this.list);
        }
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        super.setFocused(focused);
        if (focused != null) {
            this.focusedChild = this.children().indexOf(focused);
        }
    }

    private Component label(CommandsScreen.Entry entry) {
        return Lang.tr(entry.key().equals(this.armed) ? entry.confirmKey() : entry.key());
    }

    private Component spoken(CommandsScreen.Entry entry) {
        return entry.isTitle() ? Lang.tr(entry.key()) : this.label(entry).copy().append(", ").append(Lang.tr(entry.key() + ".hint"));
    }

    private TextFit.Line fitted(CommandsScreen.Entry entry, int width) {
        return TextFit.line(this.label(entry).getString(), width - 12, this.font::width);
    }

    private Component tooltipFor(CommandsScreen.Entry entry) {
        if (entry.isTitle()) {
            return this.titleLine(entry, this.list.rowWidth()).cut() ? Lang.tr(entry.key()) : null;
        }

        Component hint = Lang.tr(entry.key() + ".hint");
        return this.fitted(entry, this.list.rowWidth()).cut() ? this.label(entry).copy().append("\n").append(hint) : hint;
    }

    private TextFit.Line titleLine(CommandsScreen.Entry entry, int width) {
        return TextFit.line(Lang.str(entry.key()), (int)((width - 12) / Theme.now().minorScale()), this.font::width);
    }

    private void paintRow(GuiGraphicsExtractor graphics, CommandsScreen.Entry entry, int x, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        float p = t.textured() ? AtlasAnim.settle(x, y) : 1.0F;
        if (!(p <= 0.0F)) {
            if (entry.isTitle()) {
                float scale = t.minorScale();
                Draw.scaledText(
                    graphics, this.font, this.titleLine(entry, width).text(), x + 6, y + height - Math.round(9.0F * scale), Anim.fadeAlpha(t.muted, p), scale
                );
            } else {
                String text = this.fitted(entry, width).text();
                int textX = x + (width - this.font.width(text)) / 2;
                int textY = y + (height - 9) / 2 + 1;
                if (t.textured()) {
                    Atlas.Button style = entry.changesWorld() ? Atlas.Button.DANGER : Atlas.Button.PLAIN;
                    Atlas.button(graphics, style, x, y, width, height, true, hovered, false, false, p);
                    graphics.text(this.font, text, textX, textY, Anim.fadeAlpha(Atlas.labelColour(style, true, hovered), p), false);
                } else {
                    if (t == Theme.CLASSIC) {
                        boolean keys = this.list != null && this.list.isFocused() && cursorOn(this.list, this.listItems) == entry;
                        Draw.vanillaButton(graphics, x, y, width, height, true, hovered || keys);
                    } else {
                        int r = t.radius();
                        if (!hovered) {
                            Draw.rounded(graphics, x, y, x + width, y + height, r, t.button);
                            graphics.fill(x + r, y, x + width - r, y + 1, t.hairline());
                        }

                        if (t.solid()) {
                            Draw.roundedOutline(graphics, x, y, x + width, y + height, r, t.muted);
                        }
                    }

                    graphics.text(this.font, text, textX, textY, t.text, t.shadow());
                }
            }
        }
    }

    private void press(CommandsScreen.Entry entry) {
        if (entry.asksTwice() && !entry.key().equals(this.armed)) {
            this.armed = entry.key();
        } else {
            this.armed = null;
            entry.action().run();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isSelection()) {
            if (event.key() == this.heldKey) {
                return true;
            }

            this.heldKey = event.key();
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return ThemedButton.dropsDoubleClick(doubled, this.armed != null) ? true : super.mouseClicked(event, doubled);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldKey) {
            this.heldKey = -1;
        }

        return super.keyReleased(event);
    }

    private void sendHelp() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() != null) {
            CoreProtectGui.expectHelp();
            minecraft.getConnection().sendCommand("co help");
        }
    }

    private void sendBare(String verb) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.getConnection() != null) {
            String command = "co " + verb;
            CoreProtectGui.expectResult(command);
            minecraft.getConnection().sendCommand(command);
            Telemetry.count("sent." + verb);
            CoreProtectGui.notice(Lang.str("cpg.commands.sent", "/" + command));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        if (this.book != null) {
            graphics.fill(0, 0, this.width, this.height, Theme.now().scrim());
            AtlasAnim.book(this);
            Atlas.book(graphics, this.book, AtlasAnim.swing(this));
            int top = this.book.contentTop();
            if (this.book.spread()) {
                float rules = AtlasAnim.progress(this, 300L, 420L);
                Atlas.divider(graphics, this.book.leftContentLeft(), this.book.leftContentRight(), top + 20, rules);
                Atlas.divider(graphics, this.book.rightContentLeft(), this.book.rightContentRight(), top + 20, rules);
                Atlas.heading(
                    graphics,
                    this.font,
                    Lang.str("cpg.atlas.commands.read"),
                    this.book.leftContentLeft(),
                    this.book.leftContentRight(),
                    top + 34,
                    AtlasAnim.progress(this, 420L, 420L)
                );
                Atlas.heading(
                    graphics,
                    this.font,
                    Lang.str("cpg.atlas.commands.change"),
                    this.book.rightContentLeft(),
                    this.book.rightContentRight(),
                    top + 34,
                    AtlasAnim.progress(this, 540L, 420L)
                );
            } else {
                Atlas.divider(graphics, this.book.leftContentLeft(), this.book.leftContentRight(), top + 30, AtlasAnim.progress(this, 300L, 420L));
            }
        }
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.book != null) {
            this.paintAtlasTitles(graphics, mouseX, mouseY);
            Atlas.coverLeaf(graphics, this.book, AtlasAnim.swing(this));
        }
    }

    private int summaryFrom() {
        return this.book.spread() ? this.book.rightContentLeft() + 6 : this.book.leftContentLeft();
    }

    private int summaryTo() {
        return this.book.spread() ? this.book.rightContentRight() - 6 : this.book.leftContentRight();
    }

    private void paintAtlasTitles(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Theme t = Theme.now();
        String title = this.getTitle().getString();
        String summary = Lang.str("cpg.commands.summary");
        int top = this.book.contentTop();
        int from = this.book.leftContentLeft();
        int to = this.book.leftContentRight();
        float scale = Draw.titleScale(this.font, title, to - from);
        int tw = Draw.scaledWidth(this.font, title, scale);
        int tx = (from + to) / 2 - tw / 2;
        int ty = top + (scale < 2.0F ? 4 : 0);
        float ink = AtlasAnim.steady(this, 180L, 420L);
        if (ink > 0.0F) {
            Atlas.writeStart(graphics, tx, ty, tw, Draw.scaledHeight(this.font, scale), ink);
            Draw.scaledText(graphics, this.font, title, tx, ty, t.text, scale);
            Atlas.writeEnd(graphics, tx, ty, tw, Draw.scaledHeight(this.font, scale), ink);
        }

        boolean spread = this.book.spread();
        int sFrom = this.summaryFrom();
        int sTo = this.summaryTo();
        TextFit.Lines fit = this.summaryFit;
        int centre = (sFrom + sTo) / 2;
        int y0 = spread ? top + (fit.lines().size() > 1 ? -2 : 4) : top + 18;
        int y = y0;

        for (int i = 0; i < fit.lines().size(); i++) {
            String line = fit.lines().get(i);
            int lw = this.font.width(line);
            int lx = centre - lw / 2;
            float pen = spread ? AtlasAnim.steady(this, 380L + i * 300L, 340L) : AtlasAnim.steady(this, 380L, 400L);
            if (pen > 0.0F) {
                Atlas.writeStart(graphics, lx, y, lw, 9, pen);
                Draw.centered(graphics, this.font, line, centre, y, t.muted);
                Atlas.writeEnd(graphics, lx, y, lw, 9, pen);
            }

            y += 9 + 1;
        }

        if (fit.cut() && mouseX >= sFrom && mouseX < sTo && mouseY >= y0 && mouseY < y) {
            Draw.tooltipNow(graphics, this.font, Component.literal(summary), mouseX, mouseY);
        }
    }

    private record Entry(String key, Runnable action, String confirmKey, boolean changesWorld) {
        Entry(String key, Runnable action) {
            this(key, action, null, false);
        }

        Entry(String key, Runnable action, String confirmKey) {
            this(key, action, confirmKey, true);
        }

        static CommandsScreen.Entry form(String key, Runnable action) {
            return new CommandsScreen.Entry(key, action, null, true);
        }

        static CommandsScreen.Entry title(String key) {
            return new CommandsScreen.Entry(key, null, null, false);
        }

        boolean isTitle() {
            return this.action == null;
        }

        boolean asksTwice() {
            return this.confirmKey != null;
        }
    }
}
