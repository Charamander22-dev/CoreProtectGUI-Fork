package ua.cpg;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HelpResultScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 34;
    private static final int MAX_WIDTH = 440;
    private static final int INSET = 4;
    private static final int ACTION_GAP = 6;
    private final List<HelpEntry> entries;
    private RowList<HelpEntry> list;
    private HelpEntry armed;
    private int heldKey = -1;

    public HelpResultScreen(Screen parent, List<HelpEntry> entries) {
        super(parent, Lang.str("cpg.commands.help"), Lang.str("cpg.commands.help.result_summary"), null, 440);
        this.entries = entries;
    }

    @Override
    protected int bodyHeight() {
        return this.entries.size() * 34;
    }

    @Override
    protected void initBody() {
        int scroll = this.list == null ? -1 : this.list.scroll();
        int cursor = this.list == null ? -1 : this.list.cursor();
        this.list = new RowList<>(
            this.layout.left(),
            this.layout.bodyTop(),
            this.layout.contentWidth(),
            this.layout.bodyBottom() - this.layout.bodyTop(),
            34,
            this.entries,
            this::spoken,
            this::paintRow,
            this::act
        );
        this.list.withTooltip(this::tooltipFor).withPickable(HelpResultScreen::actionable).withWheelStep(17).withCursor(cursor).withCursorOnFirst();
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }

        this.addRenderableWidget(this.list);
        this.setInitialFocus(this.list);
    }

    private void act(HelpEntry entry) {
        boolean second = entry == this.armed;
        this.armed = null;
        if (entry.opensScreen()) {
            Screen next = switch (entry.subcommand()) {
                case "lookup" -> new LookupScreen(this.parent);
                case "rollback" -> new RollbackScreen(this.parent);
                case "restore" -> new RestoreScreen(this.parent);
                case "purge" -> new PurgeScreen(this.parent);
                default -> null;
            };
            if (next != null) {
                Mc.setScreen(next);
            }
        } else {
            if (entry.runsBare()) {
                if (!second) {
                    this.armed = entry;
                    return;
                }

                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.getConnection() == null) {
                    return;
                }

                String command = "co " + entry.subcommand();
                minecraft.getConnection().sendCommand(command);
                CoreProtectGui.notice(Lang.str("cpg.commands.sent", "/" + command));
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (ThemedButton.dropsDoubleClick(doubled, this.armed != null)) {
            return true;
        }

        HelpEntry before = this.armed;
        boolean handled = super.mouseClicked(event, doubled);
        if (this.armed == before) {
            this.armed = null;
        }

        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isSelection()) {
            if (event.key() == this.heldKey) {
                return true;
            }

            this.heldKey = event.key();
        }

        boolean handled = super.keyPressed(event);
        int cursor = this.list.cursor();
        if (this.armed != null && (this.getFocused() != this.list || cursor < 0 || this.entries.get(cursor) != this.armed)) {
            this.armed = null;
        }

        return handled;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldKey) {
            this.heldKey = -1;
        }

        return super.keyReleased(event);
    }

    private static boolean actionable(HelpEntry entry) {
        return entry.opensScreen() || entry.runsBare();
    }

    private static String command(HelpEntry entry) {
        return entry.subcommand() == null ? null : "/co " + entry.subcommand() + (entry.placeholder() != null ? " " + entry.placeholder() : "");
    }

    private String action(HelpEntry entry) {
        if (!actionable(entry)) {
            return null;
        } else if (entry.opensScreen()) {
            return Lang.str("cpg.commands.help.open_screen");
        } else {
            return entry == this.armed ? Lang.str("cpg.commands.help.run_confirm") : Lang.str("cpg.commands.help.run_command");
        }
    }

    private Component spoken(HelpEntry entry) {
        String command = command(entry);
        String action = this.action(entry);
        return Component.literal((command == null ? "" : command + ", ") + entry.describe() + (action == null ? "" : ", " + action));
    }

    private TextFit.Line actionLine(HelpEntry entry, int width) {
        String action = this.action(entry);
        return action == null ? null : TextFit.line(action, (int)(width / 3 / Theme.now().minorScale()), this.font::width);
    }

    private int commandRoom(HelpEntry entry, int width) {
        TextFit.Line action = this.actionLine(entry, width);
        int actionWidth = action == null ? 0 : Draw.scaledWidth(this.font, action.text(), Theme.now().minorScale()) + 6;
        return width - 8 - actionWidth;
    }

    private int descriptionRoom(int width) {
        return (int)((width - 8) / Theme.now().minorScale());
    }

    private Component tooltipFor(HelpEntry entry) {
        int width = this.list.rowWidth();
        String command = command(entry);
        TextFit.Line action = this.actionLine(entry, width);
        boolean actionCut = action != null && action.cut();
        boolean cut = actionCut
            || command != null && this.font.width(command) > this.commandRoom(entry, width)
            || this.font.width(entry.describe()) > this.descriptionRoom(width);
        return !cut ? null : Component.literal((command == null ? "" : command + "\n") + entry.describe() + (actionCut ? "\n" + this.action(entry) : ""));
    }

    private void paintRow(GuiGraphicsExtractor graphics, HelpEntry entry, int left, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        boolean actionable = actionable(entry);
        int textLeft = left + 4;
        int textY = y + 4;
        String command = command(entry);
        if (command != null) {
            String shown = TextFit.line(command, this.commandRoom(entry, width), this.font::width).text();
            graphics.text(this.font, Component.literal(shown), textLeft, textY, actionable ? t.rich : t.muted, t.shadow());
            textY += 9 + 2;
        }

        int descColour = t.stripesRows() ? t.text : (actionable ? t.text : t.muted);
        float scale = t.minorScale();
        String description = TextFit.line(entry.describe(), this.descriptionRoom(width), this.font::width).text();
        Draw.scaledText(graphics, this.font, description, textLeft, textY, descColour, scale);
        TextFit.Line actionLine = this.actionLine(entry, width);
        if (actionLine != null) {
            String action = actionLine.text();
            int actionWidth = Draw.scaledWidth(this.font, action, scale);
            Draw.scaledText(graphics, this.font, action, left + width - 4 - actionWidth, y + 4, t.added, scale);
        }
    }
}
