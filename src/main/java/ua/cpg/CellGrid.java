package ua.cpg;

import java.util.List;
import java.util.function.Function;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class CellGrid<T> extends AbstractWidget {
    public static final int GUTTER = 6;
    private final int columns;
    private final int cellHeight;
    private final List<T> items;
    private final Function<T, Component> name;
    private final CellGrid.Painter<T> painter;
    private final IntConsumer onPick;
    private final Scrollbar scrollbar = new Scrollbar();
    private Function<T, Component> tooltip = item -> null;
    private Component usage;
    private boolean removing;
    private int scroll;
    private int cursor = -1;

    public CellGrid(
        int x,
        int y,
        int width,
        int height,
        int columns,
        int cellHeight,
        List<T> items,
        Function<T, Component> name,
        CellGrid.Painter<T> painter,
        IntConsumer onPick
    ) {
        super(x, y, width, height, Component.empty());
        this.columns = Math.max(1, columns);
        this.cellHeight = cellHeight;
        this.items = List.copyOf(items);
        this.name = name;
        this.painter = painter;
        this.onPick = onPick;
    }

    public static int cellArea(int width) {
        return width - 6 - 6;
    }

    public int cellWidth() {
        return cellArea(this.getWidth()) / this.columns;
    }

    public CellGrid<T> withTooltip(Function<T, Component> text) {
        this.tooltip = text;
        return this;
    }

    public CellGrid<T> removing(Component usage) {
        this.removing = true;
        this.usage = usage;
        return this;
    }

    public CellGrid<T> withScroll(int value) {
        this.scroll = Math.clamp(value, 0, this.maxScroll());
        return this;
    }

    public CellGrid<T> withCursor(int index) {
        if (index >= 0 && !this.items.isEmpty()) {
            this.moveCursor(index);
        }

        return this;
    }

    public int scroll() {
        return this.scroll;
    }

    public int cursor() {
        return this.cursor;
    }

    private int rows() {
        return (this.items.size() + this.columns - 1) / this.columns;
    }

    private int maxScroll() {
        int excess = this.rows() * this.cellHeight - this.getHeight();
        return excess <= 0 ? 0 : (excess + this.cellHeight - 1) / this.cellHeight * this.cellHeight;
    }

    private int cellAt(double mouseX, double mouseY) {
        if (!(mouseX < this.getX())
            && !(mouseX >= this.getX() + cellArea(this.getWidth()))
            && !(mouseY < this.getY())
            && !(mouseY >= this.getY() + this.getHeight())) {
            int column = (int)((mouseX - this.getX()) / this.cellWidth());
            if (column >= this.columns) {
                return -1;
            }

            int index = (int)((mouseY - this.getY() + this.scroll) / this.cellHeight) * this.columns + column;
            return index >= 0 && index < this.items.size() ? index : -1;
        } else {
            return -1;
        }
    }

    private void moveCursor(int index) {
        this.cursor = Math.clamp(index, 0, this.items.size() - 1);
        int top = this.cursor / this.columns * this.cellHeight;
        if (top < this.scroll) {
            this.scroll = top;
        } else if (top + this.cellHeight > this.scroll + this.getHeight()) {
            this.scroll = top + this.cellHeight - this.getHeight();
        }

        this.scroll = Math.clamp(this.scroll, 0, this.maxScroll());
    }

    static int move(int cursor, int count, int columns, int pageRows, CellGrid.Move move) {
        if (count <= 0) {
            return -1;
        }

        if (cursor < 0) {
            return 0;
        }

        int last = count - 1;

        return switch (move) {
            case LEFT -> cursor % columns == 0 ? cursor : cursor - 1;
            case RIGHT -> cursor % columns != columns - 1 && cursor != last ? cursor + 1 : cursor;
            case UP -> cursor - columns >= 0 ? cursor - columns : cursor;
            case DOWN -> cursor + columns <= last ? cursor + columns : (cursor / columns < last / columns ? last : cursor);
            case PAGE_UP -> Math.max(cursor % columns, cursor - columns * pageRows);
            case PAGE_DOWN -> Math.min(last, cursor + columns * pageRows);
            case HOME -> 0;
            case END -> last;
        };
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.active && this.visible && !this.items.isEmpty()) {
            int key = event.key();
            CellGrid.Move move = event.isLeft()
                ? CellGrid.Move.LEFT
                : (
                    event.isRight()
                        ? CellGrid.Move.RIGHT
                        : (
                            event.isUp()
                                ? CellGrid.Move.UP
                                : (
                                    event.isDown()
                                        ? CellGrid.Move.DOWN
                                        : (
                                            key == 75
                                                ? CellGrid.Move.PAGE_UP
                                                : (
                                                    key == 78
                                                        ? CellGrid.Move.PAGE_DOWN
                                                        : (key == 74 ? CellGrid.Move.HOME : (key == 77 ? CellGrid.Move.END : null))
                                                )
                                        )
                                )
                        )
                );
            if (move != null) {
                int next = move(this.cursor, this.items.size(), this.columns, Math.max(1, this.getHeight() / this.cellHeight - 1), move);
                if (next == this.cursor) {
                    return false;
                }

                this.moveCursor(next);
                return true;
            } else {
                boolean pick = event.isSelection() || this.removing && (key == 76 || key == 42);
                if (pick && this.cursor >= 0) {
                    this.onPick.accept(this.cursor);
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (this.active && this.visible) {
            if (this.scrollbar.handles(event.x(), event.y())) {
                this.scroll = this.scrollbar.press(event.x(), event.y(), this.scroll);
                return true;
            }

            int cell = this.cellAt(event.x(), event.y());
            if (cell < 0) {
                return false;
            }

            this.cursor = cell;
            this.onPick.accept(cell);
            return true;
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
            this.scroll = Math.clamp(this.scroll - (int)Math.signum(scrollY) * this.cellHeight, 0, this.maxScroll());
            return true;
        } else {
            return false;
        }
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int hovered = this.cellAt(mouseX, mouseY);
        int cw = this.cellWidth();
        int area = cellArea(this.getWidth());
        Draw.scissor(graphics, this.getX(), this.getY(), this.getX() + area, this.getY() + this.getHeight());
        int firstRow = Math.max(0, this.scroll / this.cellHeight);
        int lastRow = Math.min(this.rows() - 1, (this.scroll + this.getHeight()) / this.cellHeight);

        for (int row = firstRow; row <= lastRow; row++) {
            int y = this.getY() + row * this.cellHeight - this.scroll;

            for (int column = 0; column < this.columns; column++) {
                int i = row * this.columns + column;
                if (i >= this.items.size()) {
                    break;
                }

                int x = this.getX() + column * cw;
                this.painter.paint(graphics, this.items.get(i), x, y, cw, this.cellHeight, i == hovered);
                if (i == this.cursor && this.isFocused()) {
                    Draw.roundedOutline(graphics, x + 1, y + 1, x + cw - 1, y + this.cellHeight - 1, t.radius(), t.focusRing());
                }
            }
        }

        graphics.disableScissor();
        this.scrollbar.place(this.getX() + this.getWidth() - 6, this.getY(), this.getY() + this.getHeight(), this.rows() * this.cellHeight, this.maxScroll());
        this.scrollbar.paint(graphics, this.scroll, mouseX, mouseY);
        if (hovered >= 0) {
            Component text = this.tooltip.apply(this.items.get(hovered));
            if (text != null) {
                Font font = Minecraft.getInstance().font;
                Draw.tooltipNow(graphics, font, font.split(text, 220), mouseX, mouseY);
            }
        }
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused && this.cursor < 0 && !this.items.isEmpty() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.moveCursor(0);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        if (this.cursor >= 0 && this.cursor < this.items.size()) {
            output.add(NarratedElementType.TITLE, this.name.apply(this.items.get(this.cursor)));
            output.add(
                NarratedElementType.POSITION,
                Lang.tr(
                    "cpg.grid.position",
                    String.valueOf(this.cursor / this.columns + 1),
                    String.valueOf(this.rows()),
                    String.valueOf(this.cursor % this.columns + 1),
                    String.valueOf(this.columns)
                )
            );
            if (this.usage != null) {
                output.add(NarratedElementType.USAGE, this.usage);
            }
        }
    }

    enum Move {
        LEFT,
        RIGHT,
        UP,
        DOWN,
        PAGE_UP,
        PAGE_DOWN,
        HOME,
        END;
    }

    @FunctionalInterface
    public interface Painter<T> {
        void paint(GuiGraphicsExtractor var1, T var2, int var3, int var4, int var5, int var6, boolean var7);
    }
}
