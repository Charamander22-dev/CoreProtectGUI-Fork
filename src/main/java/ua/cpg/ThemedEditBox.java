package ua.cpg;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ThemedEditBox extends EditBox {
    private int textOffset;
    private static final int PAD = 4;
    private boolean padded;
    private final Font font;
    private Component fullHint;
    private Component shownHint;
    private Tooltip explicitTooltip;
    private Tooltip hintTooltip;
    private Tooltip shownTooltip;
    private boolean backing;

    public ThemedEditBox(Font font, int x, int y, int width, int height, Component message) {
        super(font, x, y, width, height, message);
        this.font = font;
    }

    @Override
    public void setHint(Component hint) {
        this.fullHint = hint;
        this.shownHint = hint;
        this.hintTooltip = null;
        super.setHint(hint);
    }

    @Override
    public void setWidth(int width) {
        super.setWidth(width);
        this.setCursorPosition(this.getCursorPosition());
    }

    @Override
    public void setTooltip(Tooltip tooltip) {
        this.explicitTooltip = tooltip;
        this.shownTooltip = tooltip;
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        super.updateWidgetNarration(output);
        if (this.shownTooltip != null) {
            this.shownTooltip.updateNarration(output);
        }
    }

    private void fitHint() {
        boolean cut = false;
        if (this.fullHint != null) {
            TextFit.Line line = TextFit.line(this.fullHint.getString(), this.getInnerWidth(), this.font::width);
            cut = line.cut();
            this.shownHint = cut ? Component.literal(line.text()).withStyle(this.fullHint.getStyle()) : this.fullHint;
            super.setHint(this.shownHint);
        }

        Tooltip wanted = this.explicitTooltip;
        if (wanted == null && cut && this.getValue().isEmpty()) {
            if (this.hintTooltip == null) {
                this.hintTooltip = Draw.tooltip(this.fullHint);
            }

            wanted = this.hintTooltip;
        }

        if (!AtlasAnim.ready(this.getX(), this.getY())) {
            wanted = null;
        }

        this.shownTooltip = wanted;
    }

    public void centreText() {
        this.textOffset = Math.max(0, (this.getHeight() - 8) / 2);
    }

    void padText() {
        this.padded = true;
    }

    private int pad() {
        return this.padded && !this.isBordered() ? 4 : 0;
    }

    @Override
    public int getInnerWidth() {
        return super.getInnerWidth() - this.pad() * 2;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        super.onClick(this.unpadded(event), doubleClick);
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        super.onDrag(this.unpadded(event), dx, dy);
    }

    private MouseButtonEvent unpadded(MouseButtonEvent event) {
        return this.pad() == 0 ? event : new MouseButtonEvent(event.x() - this.pad(), event.y(), event.buttonInfo());
    }

    ThemedEditBox withBacking() {
        this.backing = true;
        if (!this.isBordered()) {
            this.centreText();
            this.padText();
        }

        return this;
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.fitHint();
        Draw.widgetTooltip(graphics, this, this.shownTooltip, mouseX, mouseY);
        Theme theme = Theme.now();
        this.setTextShadow(theme.shadow());
        float settle = theme.textured() ? AtlasAnim.settle(this.getX(), this.getY()) : 1.0F;
        if (!(settle <= 0.0F)) {
            if (theme.textured()) {
                this.setTextColor(Anim.fadeAlpha(theme.text, settle));
            }

            boolean ownHint = !theme.shadow() && this.shownHint != null && this.getValue().isEmpty();
            if (ownHint) {
                super.setHint(Component.empty());
            }

            if (this.backing && !this.isBordered()) {
                int drop = theme.textured() ? Atlas.settleDrop(settle) : 0;
                DialogChrome.fieldBacking(graphics, this.getX(), this.getY() + drop, this.getRight(), this.getBottom() + drop);
            }

            graphics.pose().pushMatrix();
            graphics.pose().translate(this.pad(), this.textOffset + (theme.textured() ? Atlas.settleDrop(settle) : 0));
            super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
            if (ownHint) {
                int inset = this.isBordered() ? 4 : 0;
                int top = this.isBordered() ? this.getY() + (this.getHeight() - 8) / 2 : this.getY();
                graphics.text(this.font, this.shownHint, this.getX() + inset, top, Anim.fadeAlpha(theme.hint(), settle), false);
                super.setHint(this.shownHint);
            }

            graphics.pose().popMatrix();
        }
    }
}
