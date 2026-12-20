package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class SettingRow extends AbstractWidget {
    static final int HEIGHT = 22;
    private static final int ICON_LEFT = 6;
    private static final int LABEL_LEFT = 26;
    private static final int EDGE_PAD = 8;
    private static final int VALUE_ICON = 16;
    private static final int VALUE_ICON_GAP = 2;
    private static final int VALUE_TEXT_GAP = 4;
    private static final int LABEL_GAP = 8;
    private static final String CHEVRON = "›";
    private final String[] icon;
    private final String labelKey;
    private final Supplier<SettingRow.Value> value;
    private final Runnable onClick;
    private int clipTop = Integer.MIN_VALUE;
    private int clipBottom = Integer.MAX_VALUE;
    private boolean separatorAbove;

    SettingRow(String[] icon, String labelKey, Supplier<SettingRow.Value> value, Runnable onClick) {
        super(0, 0, 0, 22, Lang.tr(labelKey));
        this.icon = icon;
        this.labelKey = labelKey;
        this.value = value;
        this.onClick = onClick;
    }

    private boolean hit(double mouseX, double mouseY) {
        return this.visible
            && mouseX >= this.getX()
            && mouseX < this.getX() + this.getWidth()
            && mouseY >= Math.max(this.getY(), this.clipTop)
            && mouseY < Math.min(this.getY() + 22, this.clipBottom);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return this.hit(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (this.active && this.hit(event.x(), event.y())) {
            this.onClick.run();
            return true;
        } else {
            return false;
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.active && this.visible && event.isSelection()) {
            this.onClick.run();
            return true;
        } else {
            return false;
        }
    }

    private int room(Font font) {
        return this.getWidth() - 26 - 8 - font.width("›") - 4;
    }

    private static int iconsShown(SettingRow.Value shown, int room) {
        return Math.clamp(room / 2 / 18, 0, shown.icons().size());
    }

    private FormLayout.RowText fit(Font font, SettingRow.Value shown) {
        int room = this.room(font);
        int icons = iconsShown(shown, room);
        int textGap = shown.text().isEmpty() ? 0 : 4;
        int iconsWidth = icons == 0 ? 0 : icons * 18 - 2 + textGap;
        FormLayout.RowText text = FormLayout.row(Lang.str(this.labelKey), shown.text(), room, iconsWidth, 8, font::width);
        return icons < shown.icons().size() ? new FormLayout.RowText(text.label(), text.value(), true) : text;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.getY() + 22 > this.clipTop && this.getY() < this.clipBottom) {
            Font font = Minecraft.getInstance().font;
            Theme t = Theme.now();
            int left = this.getX();
            int top = this.getY();
            int width = this.getWidth();
            float ink = t.textured() ? AtlasAnim.settle(left, top) : 1.0F;
            if (!(ink <= 0.0F)) {
                boolean scissor = top < this.clipTop || top + 22 > this.clipBottom;
                if (scissor) {
                    Draw.scissor(graphics, left, Math.max(top, this.clipTop), left + width, Math.min(top + 22, this.clipBottom));
                }

                if (t.textured()) {
                    Atlas.writeStart(graphics, left, top, width, 18, ink);
                }

                boolean hovered = this.hit(mouseX, mouseY);
                boolean keyboardFocus = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
                if (t == Theme.CLASSIC) {
                    Draw.vanillaButton(graphics, left, top, width, 20, true, hovered || keyboardFocus);
                } else {
                    if (this.separatorAbove) {
                        graphics.fill(left, top, left + width, top + 1, t.rule());
                    }

                    if (hovered) {
                        Draw.rounded(graphics, left, top, left + width, top + 22, t.radius(), t.rowHover);
                    }

                    if (keyboardFocus) {
                        Draw.roundedOutline(graphics, left + 1, top + 1, left + width - 1, top + 22 - 1, t.radius(), t.focusRing());
                    }
                }

                int centreY = top + (22 - 9) / 2;
                Icons.draw(graphics, this.icon, left + 6, top + (22 - Icons.heightOf(this.icon)) / 2, t.muted, 1);
                SettingRow.Value shown = this.value.get();
                FormLayout.RowText text = this.fit(font, shown);
                graphics.text(font, text.label(), left + 26, centreY, t.text, t.shadow());
                int x = left + width - 8;
                graphics.text(font, "›", x - font.width("›"), centreY, t.muted, t.shadow());
                x -= font.width("›") + 4;
                if (!text.value().isEmpty()) {
                    int textWidth = font.width(text.value());
                    graphics.text(font, text.value(), x - textWidth, centreY, shown.missing() ? t.removed : t.muted, t.shadow());
                    x -= textWidth + 4;
                }

                List<SettingRow.IconDrawer> icons = shown.icons().subList(0, iconsShown(shown, this.room(font)));
                int pictureY = top + 3;

                for (int i = icons.size() - 1; i >= 0; i--) {
                    x -= 16;
                    icons.get(i).draw(graphics, x, pictureY, 16);
                    x -= 2;
                }

                if (t.textured()) {
                    Atlas.writeEnd(graphics, left, top, width, 18, ink);
                }

                if (scissor) {
                    graphics.disableScissor();
                }

                if (hovered && text.cut()) {
                    Draw.tooltipNow(graphics, font, font.split(Lang.tr(this.labelKey).copy().append("\n").append(shown.text()), 220), mouseX, mouseY);
                }
            }
        }
    }

    private Component spoken() {
        SettingRow.Value shown = this.value.get();
        MutableComponent text = Lang.tr(this.labelKey).copy();
        if (!shown.text().isEmpty()) {
            text.append(", ").append(shown.text());
        }

        return text;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(this.spoken());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }

    static int paintNote(GuiGraphicsExtractor graphics, Font font, String text, int left, int right, int y, int maxLines, int colour, int mouseX, int mouseY) {
        if (text != null && !text.isEmpty()) {
            Theme t = Theme.now();
            float scale = t.minorScale();
            TextFit.Lines lines = TextFit.wrap(text, (int)((right - left) / scale), maxLines, font::width);
            int centreX = (left + right) / 2;
            int top = y;
            float ink = t.textured() ? AtlasAnim.settle(left, y) : 1.0F;

            for (String line : lines.lines()) {
                if (ink > 0.0F) {
                    int w = Draw.scaledWidth(font, line, scale);
                    Atlas.writeStart(graphics, centreX - w / 2, y, w, 9, ink);
                    Draw.scaledText(graphics, font, line, centreX - w / 2.0F, y, colour, scale);
                    Atlas.writeEnd(graphics, centreX - w / 2, y, w, 9, ink);
                }

                y += 11;
            }

            if (lines.cut() && mouseX >= left && mouseX < right && mouseY >= top && mouseY < y) {
                Draw.tooltipNow(graphics, font, font.split(Component.literal(text), 300), mouseX, mouseY);
            }

            return y;
        } else {
            return y;
        }
    }

    interface IconDrawer {
        void draw(GuiGraphicsExtractor var1, int var2, int var3, int var4);
    }

    static final class Stack {
        private final List<SettingRow> rows = new ArrayList<>();
        private final Scrollbar bar = new Scrollbar();
        private int left;
        private int top;
        private int bottom;
        private int width;
        private int scroll;

        void reset(List<SettingRow> rows, int left, int top, int bottom, int width) {
            this.rows.clear();
            this.rows.addAll(rows);
            this.left = left;
            this.top = top;
            this.bottom = bottom;
            this.width = width;
            this.apply();
        }

        private int contentHeight() {
            return this.rows.size() * 22;
        }

        private int maxScroll() {
            return Math.max(0, this.contentHeight() - (this.bottom - this.top));
        }

        private int rowsWidth() {
            return this.maxScroll() > 0 ? this.width - 6 - 6 : this.width;
        }

        private void apply() {
            this.scroll = Math.clamp(this.scroll, 0, this.maxScroll());
            int y = this.top - this.scroll;

            for (int i = 0; i < this.rows.size(); i++) {
                SettingRow row = this.rows.get(i);
                row.setX(this.left);
                row.setY(y);
                row.setWidth(this.rowsWidth());
                row.clipTop = this.top;
                row.clipBottom = this.bottom;
                row.separatorAbove = i > 0;
                y += 22;
            }

            this.bar.place(this.left + this.rowsWidth() + 6, this.top, this.bottom, this.contentHeight(), this.maxScroll());
        }

        void reveal(GuiEventListener focused) {
            int index = this.rows.indexOf(focused);
            if (index >= 0) {
                int rowTop = index * 22;
                if (rowTop < this.scroll) {
                    this.scroll = rowTop;
                } else if (rowTop + 22 > this.scroll + (this.bottom - this.top)) {
                    this.scroll = rowTop + 22 - (this.bottom - this.top);
                }

                this.apply();
            }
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

        boolean wheel(double mouseY, double amount) {
            if (this.maxScroll() != 0 && !(mouseY < this.top) && !(mouseY >= this.bottom)) {
                this.scroll = this.scroll - (int)Math.signum(amount) * 22;
                this.apply();
                return true;
            } else {
                return false;
            }
        }

        void paint(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            this.bar.paint(graphics, this.scroll, mouseX, mouseY);
        }
    }

    record Value(List<SettingRow.IconDrawer> icons, String text, boolean missing) {
        static SettingRow.Value of(String text) {
            return new SettingRow.Value(List.of(), text, false);
        }

        static SettingRow.Value required(String text) {
            return new SettingRow.Value(List.of(), text, true);
        }

        static SettingRow.Value of(List<SettingRow.IconDrawer> icons, String text) {
            return new SettingRow.Value(icons, text, false);
        }
    }
}
