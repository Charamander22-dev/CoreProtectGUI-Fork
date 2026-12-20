package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

public final class CommandReplyScreen extends DialogScreen implements ReplyWindow {
    private static final int MAX_WIDTH = 320;
    private static final int LINE_GAP = 4;
    private final String command;
    private final List<String> lines = new ArrayList<>();
    private int scroll;
    private final Scrollbar bar = new Scrollbar();

    public CommandReplyScreen(String command, List<String> lines) {
        super(null, Lang.str("cpg.commands.reply.title"), subtitle(command), command != null && !command.isEmpty() ? "/" + command : null, 320);
        this.command = command == null ? "" : command;
        this.lines.addAll(lines);
    }

    private static String subtitle(String command) {
        return command != null && !command.isEmpty() ? Lang.str("cpg.commands.reply.subtitle", "/" + command) : "";
    }

    @Override
    public void add(String line) {
        this.lines.add(line);
        this.rebuildWidgets();
    }

    private int textWidth() {
        return this.layout.contentWidth() - 6 - 6;
    }

    private List<FormattedCharSequence> wrapped() {
        List<FormattedCharSequence> out = new ArrayList<>();

        for (String line : this.lines) {
            out.addAll(this.font.split(Component.literal(line), this.textWidth()));
        }

        return out;
    }

    private int textHeight() {
        return this.wrapped().size() * (9 + 4);
    }

    @Override
    protected int bodyHeight() {
        return this.textHeight();
    }

    @Override
    protected void initBody() {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));
    }

    private int maxScroll() {
        return Math.max(0, this.textHeight() - (this.layout.bodyBottom() - this.layout.bodyTop()));
    }

    private void placeBar() {
        this.bar.place(this.layout.right() - 6, this.layout.bodyTop(), this.layout.bodyBottom(), this.textHeight(), this.maxScroll());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (unwritten(event)) {
            return true;
        } else {
            this.placeBar();
            if (this.bar.handles(event.x(), event.y())) {
                this.scroll = this.bar.press(event.x(), event.y(), this.scroll);
                return true;
            } else {
                return super.mouseClicked(event, doubled);
            }
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        this.placeBar();
        if (this.bar.dragging()) {
            this.scroll = this.bar.drag(event.y(), this.scroll);
            return true;
        } else {
            return super.mouseDragged(event, dragX, dragY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.bar.release();
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.maxScroll() > 0) {
            int line = 9 + 4;
            int page = Math.max(line, this.layout.bodyBottom() - this.layout.bodyTop() - line);
            int key = event.key();
            int to = event.isUp()
                ? this.scroll - line
                : (
                    event.isDown()
                        ? this.scroll + line
                        : (
                            key == 75
                                ? this.scroll - page
                                : (key == 78 ? this.scroll + page : (key == 74 ? 0 : (key == 77 ? this.maxScroll() : Integer.MIN_VALUE)))
                        )
                );
            if (to != Integer.MIN_VALUE) {
                this.scroll = Math.max(0, Math.min(this.maxScroll(), to));
                return true;
            }
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.maxScroll() > 0 && mouseY >= this.layout.bodyTop() && mouseY < this.layout.bodyBottom()) {
            int step = (int)Math.signum(scrollY) * (9 + 4);
            this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - step));
            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        int top = this.layout.bodyTop();
        int bottom = this.layout.bodyBottom();
        Draw.scissor(graphics, left, top, left + this.textWidth(), bottom);
        int y = top - this.scroll;

        for (FormattedCharSequence line : this.wrapped()) {
            if (y + 9 > top && y < bottom) {
                graphics.text(this.font, line, left, y, t.text, t.shadow());
            }

            y += 9 + 4;
        }

        graphics.disableScissor();
        this.placeBar();
        this.bar.paint(graphics, this.scroll, mouseX, mouseY);
    }
}
