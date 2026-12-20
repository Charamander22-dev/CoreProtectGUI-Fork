package ua.cpg;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class RowList<T> extends AbstractWidget {
    private static final int ROW_GAP = 2;
    private final List<T> items;
    private final Function<T, Component> name;
    private final RowList.Painter<T> painter;
    private final Consumer<T> onPick;
    private final Scrollbar scrollbar = new Scrollbar();
    private int[] offsets;
    private Predicate<T> pickable = item -> true;
    private Predicate<T> selected = item -> false;
    private Function<T, Component> tooltip = item -> null;
    private int wheelStep;
    private int scroll;
    private int cursor = -1;

    public RowList(
        int x, int y, int width, int height, int rowHeight, List<T> items, Function<T, Component> name, RowList.Painter<T> painter, Consumer<T> onPick
    ) {
        super(x, y, width, height, Component.empty());
        this.items = List.copyOf(items);
        this.name = name;
        this.painter = painter;
        this.onPick = onPick;
        this.wheelStep = rowHeight;
        this.heights(item -> rowHeight);
    }

    private void heights(ToIntFunction<T> height) {
        this.offsets = new int[this.items.size() + 1];

        for (int i = 0; i < this.items.size(); i++) {
            this.offsets[i + 1] = this.offsets[i] + Math.max(3, height.applyAsInt(this.items.get(i)));
        }
    }

    public RowList<T> withRowHeights(ToIntFunction<T> height) {
        this.heights(height);
        this.scroll = Math.clamp(this.scroll, 0, this.maxScroll());
        return this;
    }

    public RowList<T> withPickable(Predicate<T> canPick) {
        this.pickable = canPick;
        if (this.cursor >= 0 && !this.pickable.test(this.items.get(this.cursor))) {
            this.cursor = -1;
        }

        return this;
    }

    public RowList<T> withSelected(Predicate<T> isSelected) {
        this.selected = isSelected;
        return this;
    }

    public RowList<T> withWheelStep(int pixels) {
        this.wheelStep = Math.max(1, pixels);
        return this;
    }

    public RowList<T> withTooltip(Function<T, Component> text) {
        this.tooltip = text;
        return this;
    }

    public int rowWidth() {
        return this.maxScroll() > 0 ? this.getWidth() - 6 - 2 : this.getWidth();
    }

    private int contentHeight() {
        return this.offsets[this.items.size()];
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight() - this.getHeight());
    }

    public int scroll() {
        return this.scroll;
    }

    public RowList<T> withScroll(int value) {
        this.scroll = Math.clamp(value, 0, this.maxScroll());
        return this;
    }

    public int cursor() {
        return this.cursor;
    }

    public RowList<T> withCursor(int index) {
        if (index >= 0 && index < this.items.size() && this.pickable.test(this.items.get(index))) {
            this.moveCursorTo(index);
        }

        return this;
    }

    public RowList<T> withCursorOn(T item) {
        return this.withCursor(this.items.indexOf(item));
    }

    public RowList<T> withCursorOnFirst() {
        if (this.cursor < 0) {
            this.step(-1, 1);
        }

        return this;
    }

    private int rowAt(double mouseX, double mouseY) {
        if (!(mouseX < this.getX()) && !(mouseX >= this.getX() + this.rowWidth()) && !(mouseY < this.getY()) && !(mouseY >= this.getY() + this.getHeight())) {
            int y = (int)(mouseY - this.getY()) + this.scroll;

            for (int i = 0; i < this.items.size(); i++) {
                if (y >= this.offsets[i] && y < this.offsets[i + 1]) {
                    return i;
                }
            }

            return -1;
        } else {
            return -1;
        }
    }

    private void moveCursorTo(int index) {
        this.cursor = index;
        int top = this.offsets[index];
        int bottom = this.offsets[index + 1];
        if (top < this.scroll) {
            this.scroll = top;
        } else if (bottom > this.scroll + this.getHeight()) {
            this.scroll = bottom - this.getHeight();
        }

        this.scroll = Math.clamp(this.scroll, 0, this.maxScroll());
    }

    private void step(int from, int direction, int count) {
        int target = -1;
        int i = from;
        int moved = 0;

        while (moved < count) {
            i += direction;
            if (i < 0 || i >= this.items.size()) {
                break;
            }

            if (this.pickable.test(this.items.get(i))) {
                target = i;
                moved++;
            }
        }

        if (target >= 0) {
            this.moveCursorTo(target);
        } else if (from >= 0 && from < this.items.size()) {
            this.moveCursorTo(from);
        }
    }

    private void step(int from, int direction) {
        this.step(from, direction, 1);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.active && this.visible && !this.items.isEmpty()) {
            int page = Math.max(1, this.getHeight() / Math.max(1, this.contentHeight() / this.items.size()) - 1);
            int key = event.key();
            if (event.isUp()) {
                if (this.cursor < 0) {
                    this.step(-1, 1);
                } else {
                    this.step(this.cursor, -1);
                }
            } else if (event.isDown()) {
                this.step(this.cursor, 1);
            } else if (key == 75) {
                this.step(this.cursor < 0 ? this.items.size() : this.cursor, -1, page);
            } else if (key == 78) {
                this.step(this.cursor, 1, page);
            } else if (key == 74) {
                this.step(-1, 1);
            } else if (key == 77) {
                this.step(this.items.size(), -1);
            } else {
                if (!event.isSelection() || this.cursor < 0) {
                    return false;
                }

                this.onPick.accept(this.items.get(this.cursor));
            }

            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (this.active && this.visible) {
            if (this.scrollbar.handles(event.x(), event.y())) {
                this.scroll = this.scrollbar.press(event.x(), event.y(), this.scroll);
                return true;
            } else {
                int row = this.rowAt(event.x(), event.y());
                if (row >= 0 && this.pickable.test(this.items.get(row))) {
                    this.cursor = row;
                    this.setFocused(true);
                    this.onPick.accept(this.items.get(row));
                    return true;
                } else {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.scrollbar.dragging()) {
            this.scroll = this.scrollbar.drag(event.y(), this.scroll);
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.scrollbar.release();
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (this.isMouseOver(mouseX, mouseY) && this.maxScroll() != 0) {
            this.scroll = Math.clamp(this.scroll - (int)Math.signum(scrollY) * this.wheelStep, 0, this.maxScroll());
            return true;
        } else {
            return false;
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        boolean ready = AtlasAnim.ready(mouseX, mouseY);
        int hovered = ready ? this.rowAt(mouseX, mouseY) : -1;
        if (hovered >= 0 && !this.pickable.test(this.items.get(hovered))) {
            hovered = -1;
        }

        int width = this.rowWidth();
        Draw.scissor(graphics, this.getX(), this.getY(), this.getX() + width, this.getY() + this.getHeight());

        for (int i = 0; i < this.items.size(); i++) {
            int y = this.getY() + this.offsets[i] - this.scroll;
            int height = this.offsets[i + 1] - this.offsets[i];
            if (y + height > this.getY() && y < this.getY() + this.getHeight()) {
                int bottom = y + height - 2;
                T item = this.items.get(i);
                if (t != Theme.CLASSIC) {
                    if (i == hovered && !this.selected.test(item)) {
                        Draw.rounded(graphics, this.getX(), y, this.getX() + width, bottom, t.radius(), t.rowHover);
                    }
                } else {
                    boolean keys = i == this.cursor && this.isFocused();
                    if (keys || i == hovered || this.selected.test(item)) {
                        Draw.vanillaSelection(graphics, this.getX(), y, this.getX() + width, bottom, keys);
                    }
                }

                this.painter.paint(graphics, item, this.getX(), y, width, height - 2, i == hovered);
                if (t != Theme.CLASSIC && i == this.cursor && this.isFocused() && AtlasAnim.settle(this.getX(), y) >= 1.0F) {
                    Draw.roundedOutline(graphics, this.getX() + 1, y + 1, this.getX() + width - 1, bottom - 1, t.radius(), t.focusRing());
                }
            }
        }

        graphics.disableScissor();
        this.scrollbar.place(this.getX() + this.getWidth() - 6, this.getY(), this.getY() + this.getHeight(), this.contentHeight(), this.maxScroll());
        this.scrollbar.paint(graphics, this.scroll, mouseX, mouseY);
        int under = ready ? this.rowAt(mouseX, mouseY) : -1;
        if (under >= 0) {
            Component text = this.tooltip.apply(this.items.get(under));
            if (text != null) {
                Font font = Minecraft.getInstance().font;
                Draw.tooltipNow(graphics, font, font.split(text, 220), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (this.cursor >= 0 && this.cursor < this.items.size()) {
            output.add(NarratedElementType.TITLE, this.name.apply(this.items.get(this.cursor)));
            output.add(NarratedElementType.POSITION, Component.translatable("narrator.position.list", this.cursor + 1, this.items.size()));
        }
    }

    @FunctionalInterface
    public interface Painter<T> {
        void paint(GuiGraphicsExtractor var1, T var2, int var3, int var4, int var5, int var6, boolean var7);
    }
}
