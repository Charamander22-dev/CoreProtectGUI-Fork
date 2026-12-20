package ua.cpg;

import net.minecraft.client.gui.GuiGraphicsExtractor;

final class Scrollbar {
    static final int WIDTH = 6;
    private static final int MIN_THUMB = 32;
    private int x;
    private int top;
    private int bottom;
    private int contentHeight;
    private int maxScroll;
    private boolean dragging;

    void place(int x, int top, int bottom, int contentHeight, int maxScroll) {
        this.x = x;
        this.top = top;
        this.bottom = bottom;
        this.contentHeight = contentHeight;
        this.maxScroll = maxScroll;
    }

    boolean visible() {
        return this.maxScroll > 0 && this.bottom > this.top;
    }

    boolean dragging() {
        return this.dragging;
    }

    private int trackHeight() {
        return this.bottom - this.top;
    }

    private int thumbHeight() {
        int track = this.trackHeight();
        return this.contentHeight > track && this.contentHeight > 0 ? Math.max(32, Math.min(track, (int)((long)track * track / this.contentHeight))) : track;
    }

    private int thumbY(int scroll) {
        int usable = this.trackHeight() - this.thumbHeight();
        return this.maxScroll > 0 && usable > 0 ? this.top + (int)((long)usable * scroll / this.maxScroll) : this.top;
    }

    boolean handles(double mouseX, double mouseY) {
        return this.visible() && mouseX >= this.x && mouseX < this.x + 6 && mouseY >= this.top && mouseY < this.bottom;
    }

    private boolean onThumb(double mouseX, double mouseY, int scroll) {
        int y = this.thumbY(scroll);
        return mouseX >= this.x && mouseX < this.x + 6 && mouseY >= y && mouseY < y + this.thumbHeight();
    }

    private int positionFor(double mouseY) {
        int usable = this.trackHeight() - this.thumbHeight();
        if (usable <= 0) {
            return this.maxScroll;
        }

        double ratio = (mouseY - this.top - this.thumbHeight() / 2.0) / usable;
        return (int)Math.round(Math.max(0.0, Math.min(1.0, ratio)) * this.maxScroll);
    }

    int press(double mouseX, double mouseY, int scroll) {
        this.dragging = true;
        return this.onThumb(mouseX, mouseY, scroll) ? scroll : this.positionFor(mouseY);
    }

    int drag(double mouseY, int scroll) {
        return this.dragging ? this.positionFor(mouseY) : scroll;
    }

    void release() {
        this.dragging = false;
    }

    void paint(GuiGraphicsExtractor graphics, int scroll, int mouseX, int mouseY) {
        if (this.visible()) {
            boolean active = this.dragging || this.onThumb(mouseX, mouseY, scroll);
            if (Theme.now().textured()) {
                Atlas.scrollbar(graphics, this.x + 3 - 3, this.top, this.bottom, this.thumbY(scroll), this.thumbHeight());
            } else if (Draw.classic()) {
                Draw.vanillaScroller(graphics, this.x, this.top, this.bottom, 6, this.thumbY(scroll), this.thumbHeight());
            } else {
                int radius = 3;
                Draw.rounded(graphics, this.x, this.top, this.x + 6, this.bottom, radius, Theme.now().scrollTrack());
                int thumbTop = this.thumbY(scroll);
                Draw.rounded(
                    graphics,
                    this.x,
                    thumbTop,
                    this.x + 6,
                    thumbTop + this.thumbHeight(),
                    radius,
                    active ? Theme.now().accentSolid() : Theme.now().scrollThumb()
                );
            }
        }
    }
}
