package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;

final class WidgetScroller {
    private final List<AbstractWidget> widgets = new ArrayList<>();
    private final List<Integer> placedAt = new ArrayList<>();
    private final Scrollbar bar = new Scrollbar();
    private int top;
    private int bottom;
    private int contentBottom;
    private int barX;
    private int scroll;

    void reset(int top, int bottom, int barX) {
        this.widgets.clear();
        this.placedAt.clear();
        this.top = top;
        this.bottom = bottom;
        this.contentBottom = top;
        this.barX = barX;
    }

    <T extends AbstractWidget> T track(T widget) {
        this.widgets.add(widget);
        this.placedAt.add(widget.getY());
        this.contentBottom = Math.max(this.contentBottom, widget.getY() + widget.getHeight());
        return widget;
    }

    void reserveTo(int y) {
        this.contentBottom = Math.max(this.contentBottom, y);
    }

    int scroll() {
        return this.scroll;
    }

    int maxScroll() {
        return Math.max(0, this.contentBottom - this.bottom);
    }

    boolean scrollable() {
        return this.maxScroll() > 0;
    }

    void apply() {
        this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll));

        for (int i = 0; i < this.widgets.size(); i++) {
            AbstractWidget widget = this.widgets.get(i);
            int y = this.placedAt.get(i) - this.scroll;
            widget.setY(y);
            widget.visible = y >= this.top && y + widget.getHeight() <= this.bottom;
        }

        this.bar.place(this.barX, this.top, this.bottom, this.contentBottom - this.top, this.maxScroll());
    }

    boolean pressed(double mouseX, double mouseY) {
        if (!this.bar.handles(mouseX, mouseY)) {
            return false;
        }

        this.scroll = this.bar.press(mouseX, mouseY, this.scroll);
        this.apply();
        return true;
    }

    boolean dragged(double mouseY) {
        if (!this.bar.dragging()) {
            return false;
        }

        this.scroll = this.bar.drag(mouseY, this.scroll);
        this.apply();
        return true;
    }

    void released() {
        this.bar.release();
    }

    boolean wheel(double mouseY, double amount, int step) {
        if (this.scrollable() && !(mouseY < this.top) && !(mouseY >= this.bottom)) {
            this.scroll = Math.max(0, Math.min(this.maxScroll(), this.scroll - (int)Math.signum(amount) * step));
            this.apply();
            return true;
        } else {
            return false;
        }
    }

    void paint(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        this.bar.paint(graphics, this.scroll, mouseX, mouseY);
    }

    boolean visible(int y, int height) {
        return y >= this.top && y + height <= this.bottom;
    }
}
