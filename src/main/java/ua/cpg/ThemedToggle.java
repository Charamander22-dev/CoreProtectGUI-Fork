package ua.cpg;

import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

final class ThemedToggle extends AbstractButton {
    static final int WIDTH = 34;
    private static final Identifier TRACK = Identifier.withDefaultNamespace("widget/slider");
    private static final Identifier TRACK_LIT = Identifier.withDefaultNamespace("widget/slider_highlighted");
    private static final Identifier KNOB = Identifier.withDefaultNamespace("widget/slider_handle");
    private static final Identifier KNOB_LIT = Identifier.withDefaultNamespace("widget/slider_handle_highlighted");
    private final BooleanSupplier on;
    private final Runnable flip;
    private final int wear = Atlas.newWear();
    private float shown;
    private long shownAt;

    ThemedToggle(int x, int y, int width, int height, Component name, BooleanSupplier on, Runnable flip) {
        super(x, y, width, height, name);
        this.on = on;
        this.flip = flip;
        this.shown = on.getAsBoolean() ? 1.0F : 0.0F;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.flip.run();
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(
            Component.translatable("options.generic_value", this.getMessage(), Lang.tr(this.on.getAsBoolean() ? "cpg.settings.on" : "cpg.settings.off"))
        );
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }

    static int knobLeft(float shown, int left, int width, int knob, int margin) {
        float t = Math.max(0.0F, Math.min(1.0F, shown));
        return left + margin + Math.round(t * (width - knob - margin * 2));
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float target = this.on.getAsBoolean() ? 1.0F : 0.0F;
        long now = System.nanoTime();
        this.shown = this.shownAt == 0L ? target : Anim.approach(this.shown, target, now - this.shownAt, 0.04);
        this.shownAt = now;
        paint(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.shown, this.active, this.isHovered, this.isFocused(), this.wear);
    }

    static void paint(GuiGraphicsExtractor graphics, int x, int top, int w, int h, float shown, boolean active, boolean hovered, boolean focused, int wear) {
        float t = Anim.easeInOutCubic(shown);
        boolean lit = hovered || focused;
        Theme theme = Theme.now();
        if (theme.stripesRows()) {
            int tint = active ? Anim.mix(-1, -8593284, t) : -6250336;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, lit ? TRACK_LIT : TRACK, x, top, w, h, tint);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, active && lit ? KNOB_LIT : KNOB, knobLeft(t, x, w, 8, 0), top, 8, h);
        } else if (theme.textured()) {
            float settle = AtlasAnim.settle(x, top);
            if (!(settle <= 0.0F)) {
                int y = top + Atlas.settleDrop(settle);
                Atlas.field(graphics, x, top, w, h, focused, wear);
                int knob = 14;
                int kx = knobLeft(t, x, w, knob, 1);
                if (kx > x + 3) {
                    graphics.fill(x + 3, y + 4, kx, y + h - 4, Anim.fadeAlpha(Anim.fadeAlpha(theme.added, 0.45F * t), settle));
                }

                Atlas.button(
                    graphics, t >= 0.5F ? Atlas.Button.PRIMARY : Atlas.Button.PLAIN, kx, y + 1, knob, h - 2, active, hovered, false, focused, settle, wear
                );
            }
        } else {
            boolean solid = theme.solid();
            int trackTop = top + h / 2 - 7;
            int trackBottom = trackTop + 14;
            int radius = solid ? 0 : 7;
            int off = solid ? -16777216 : theme.track();
            int fill = !active ? theme.disabledFill() : Anim.mix(off, theme.accentSolid(), t);
            Draw.rounded(graphics, x + 2, trackTop, x + w - 2, trackBottom, radius, fill);
            if (solid) {
                graphics.outline(x + 2, trackTop, w - 4, 14, lit ? theme.focusRing() : theme.frame());
            } else if (lit && active) {
                Draw.roundedOutline(graphics, x + 2, trackTop, x + w - 2, trackBottom, radius, theme.hover());
            }

            int knob = 10;
            int kx = knobLeft(t, x + 2, w - 4, knob, 2);
            int knobColour = !active ? theme.disabledText() : (solid ? Anim.mix(theme.text, theme.onAccent(), t) : theme.text);
            Draw.rounded(graphics, kx, trackTop + 2, kx + knob, trackTop + 2 + knob, solid ? 0 : 5, knobColour);
            if (focused) {
                Draw.focusRing(graphics, x + 2, trackTop, x + w - 2, trackBottom, radius);
            }
        }
    }
}
