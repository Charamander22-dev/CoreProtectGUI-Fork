package ua.cpg;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

final class ThemedCheckbox extends AbstractButton {
    private static final Identifier SELECTED_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/checkbox_selected_highlighted");
    private static final Identifier SELECTED = Identifier.withDefaultNamespace("widget/checkbox_selected");
    private static final Identifier HIGHLIGHTED = Identifier.withDefaultNamespace("widget/checkbox_highlighted");
    private static final Identifier PLAIN = Identifier.withDefaultNamespace("widget/checkbox");
    private static final int SPACING = 4;
    private static final int ROWS = 2;
    private final Font font;
    private final Consumer<Boolean> onChange;
    private final List<FormattedCharSequence> lines;
    private boolean selected;

    ThemedCheckbox(Font font, Component message, int maxWidth, boolean selected, Consumer<Boolean> onChange) {
        super(0, 0, 0, 0, message);
        this.font = font;
        this.onChange = onChange;
        this.selected = selected;
        int box = Checkbox.getBoxSize(font);
        this.width = Math.min(box + 4 + font.width(message), maxWidth);
        List<FormattedCharSequence> split = font.split(message, Math.max(1, this.width - box - 4));
        this.lines = split.subList(0, Math.min(2, split.size()));
        this.height = Math.max(box, this.lines.size() * 9);
    }

    boolean selected() {
        return this.selected;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.selected = !this.selected;
        this.onChange.accept(this.selected);
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, this.createNarrationMessage());
        if (this.active) {
            output.add(
                NarratedElementType.USAGE,
                Component.translatable(
                    this.isFocused()
                        ? (this.selected ? "narration.checkbox.usage.focused.uncheck" : "narration.checkbox.usage.focused.check")
                        : (this.selected ? "narration.checkbox.usage.hovered.uncheck" : "narration.checkbox.usage.hovered.check")
                )
            );
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int box = Checkbox.getBoxSize(this.font);
        int x = this.getX();
        int y = this.getY();
        boolean classic = t.stripesRows();
        if (classic) {
            Identifier sprite = this.selected ? (this.isFocused() ? SELECTED_HIGHLIGHTED : SELECTED) : (this.isFocused() ? HIGHLIGHTED : PLAIN);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, box, box, ARGB.white(this.alpha));
        } else {
            DialogChrome.fieldBacking(graphics, x, y, x + box, y + box);
            if (!t.textured()) {
                graphics.outline(x, y, box, box, !this.selected && !this.isFocused() ? t.muted : t.accentSolid());
            }

            if (this.selected) {
                Draw.rounded(graphics, x + 3, y + 3, x + box - 3, y + box - 3, 2, t.accentSolid());
            }
        }

        int textX = x + box + 4;
        int textY = y + box / 2 - this.lines.size() * 9 / 2;

        for (FormattedCharSequence line : this.lines) {
            graphics.text(this.font, line, textX, textY, classic ? ARGB.white(this.alpha) : t.text, classic || t.shadow());
            textY += 9;
        }
    }
}
