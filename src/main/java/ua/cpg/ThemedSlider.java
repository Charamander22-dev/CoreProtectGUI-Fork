package ua.cpg;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

final class ThemedSlider extends AbstractSliderButton {
    private static final int CLICK_SLOP = 2;
    private final ThemedSlider.Scale scale;
    private final IntConsumer onChange;
    private final IntFunction<Component> label;
    private final int wear = Atlas.newWear();
    private int current;
    private final int handleMin;
    private Component name;
    private Runnable typing;
    private boolean pressedHandle;
    private double pressX;
    private Tooltip heldTooltip;
    private boolean tooltipShown = true;

    static double fractionAt(double mouseX, int left, int width, int handle) {
        int travel = width - handle;
        return travel <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, (mouseX - left - handle / 2.0) / travel));
    }

    static int handleLeft(double fraction, int left, int width, int handle) {
        return left + (int)Math.round(fraction * (width - handle));
    }

    static boolean ticksFit(int positions, int travel) {
        return positions >= 2 && travel / (positions - 1) >= 4;
    }

    ThemedSlider(int x, int y, int width, int height, ThemedSlider.Scale scale, int current, IntFunction<Component> label, IntConsumer onChange) {
        super(x, y, width, height, label.apply(scale.clamp(current)), scale.fraction(current));
        this.scale = scale;
        this.label = label;
        this.onChange = onChange;
        this.current = scale.clamp(current);
        Font font = Minecraft.getInstance().font;
        int widest = Math.max(font.width(label.apply(scale.min())), font.width(label.apply(scale.max())));
        if (scale.positions() <= 8) {
            for (int i = 0; i < scale.positions(); i++) {
                widest = Math.max(widest, font.width(label.apply(scale.clamp(scale.min() + i * scale.step()))));
            }
        }

        this.handleMin = widest + 8;
    }

    ThemedSlider(int x, int y, int width, int height, int count, int current, IntFunction<Component> label, IntConsumer onChange) {
        this(x, y, width, height, ThemedSlider.Scale.choices(count), current, label, onChange);
    }

    ThemedSlider named(Component name) {
        this.name = name;
        return this;
    }

    ThemedSlider typing(Runnable typing) {
        this.typing = typing;
        return this;
    }

    int current() {
        return this.current;
    }

    void show(int value) {
        this.current = this.scale.clamp(value);
        this.value = this.scale.fraction(this.current);
        this.updateMessage();
    }

    void cycle() {
        this.select(this.scale.next(this.current));
    }

    private void select(int value) {
        int next = this.scale.clamp(value);
        this.value = this.scale.fraction(next);
        if (next != this.current) {
            this.current = next;
            this.onChange.accept(this.current);
        }

        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(this.label.apply(this.current));
    }

    @Override
    protected void applyValue() {
        this.select(this.scale.valueAt(this.value));
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        Component said = this.name == null ? this.getMessage() : Component.translatable("options.generic_value", this.name, this.getMessage());
        return Component.translatable("gui.narrate.slider", said);
    }

    private int handleWidth() {
        if (Theme.now().stripesRows()) {
            return 8;
        }

        int text = Minecraft.getInstance().font.width(this.getMessage()) + 8;
        return Math.max(24, Math.min(this.getWidth() - 12, Math.max(this.handleMin, text)));
    }

    private boolean onHandle(double mouseX) {
        int hw = this.handleWidth();
        int hx = handleLeft(this.value, this.getX(), this.getWidth(), hw);
        return mouseX >= hx && mouseX < hx + hw;
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubled) {
        this.pressedHandle = this.onHandle(event.x());
        this.pressX = event.x();
        if (!this.pressedHandle) {
            this.setValue(fractionAt(event.x(), this.getX(), this.getWidth(), this.handleWidth()));
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (!this.pressedHandle || !(Math.abs(event.x() - this.pressX) < 2.0)) {
            this.pressedHandle = false;
            this.setValue(fractionAt(event.x(), this.getX(), this.getWidth(), this.handleWidth()));
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        super.onRelease(event);
        if (this.pressedHandle && this.typing != null) {
            this.typing.run();
        }

        this.pressedHandle = false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isLeft() || event.isRight()) {
            this.select(this.scale.nudge(this.current, event.isLeft() ? -1 : 1));
            return true;
        } else if (event.isSelection() && this.typing != null) {
            this.typing.run();
            return true;
        } else {
            return super.keyPressed(event);
        }
    }

    @Override
    public void setTooltip(Tooltip tooltip) {
        this.heldTooltip = tooltip;
        this.tooltipShown = true;
        super.setTooltip(tooltip);
    }

    private void holdTooltip() {
        boolean ready = AtlasAnim.ready(this.getX(), this.getY());
        if (ready != this.tooltipShown) {
            this.tooltipShown = ready;
            super.setTooltip(ready ? this.heldTooltip : null);
        }
    }

    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.holdTooltip();
        Theme theme = Theme.now();
        int hw = this.handleWidth();
        if (theme.stripesRows()) {
            super.extractWidgetRenderState(graphics, mouseX, mouseY, partialTick);
            this.ticks(graphics, this.getY(), hw, Integer.MIN_VALUE, true);
        } else {
            float settle = theme.textured() ? AtlasAnim.settle(this.getX(), this.getY()) : 1.0F;
            if (!(settle <= 0.0F)) {
                int x = this.getX();
                int y = this.getY() + (theme.textured() ? Atlas.settleDrop(settle) : 0);
                int w = this.getWidth();
                int h = this.getHeight();
                int hx = handleLeft(this.value, x, w, hw);
                Font font = Minecraft.getInstance().font;
                String text = TextFit.choose(this.getMessage().getString(), ThemedButton.shortForm(this.getMessage()), hw - 6, font::width).text();
                int textX = hx + (hw - font.width(text)) / 2;
                int textY = y + (h - 9) / 2 + 1;
                if (theme.textured()) {
                    Atlas.field(graphics, x, this.getY(), w, h, this.isFocused(), this.wear);
                    this.ticks(graphics, y, hw, Anim.fadeAlpha(-8757178, settle), false);
                    Atlas.button(graphics, Atlas.Button.PLAIN, hx, y + 1, hw, h - 2, this.active, this.isHovered, false, this.isFocused(), settle, this.wear);
                    graphics.text(font, Component.literal(text), textX, textY, Anim.fadeAlpha(-12899814, settle), false);
                } else {
                    boolean solid = theme.solid();
                    int radius = theme.radius();
                    int mid = y + h / 2;
                    int centre = hx + hw / 2;
                    Draw.rounded(graphics, x + 2, mid - 2, x + w - 2, mid + 2, radius, theme.track());
                    if (this.active) {
                        Draw.rounded(graphics, x + 2, mid - 2, centre, mid + 2, radius, theme.accentSolid());
                    }

                    this.ticks(graphics, y, hw, solid ? theme.text : theme.muted, false);
                    boolean lit = this.isHovered || this.isFocused();
                    Draw.rounded(
                        graphics,
                        hx,
                        y + 2,
                        hx + hw,
                        y + h - 2,
                        Math.max(radius, solid ? 0 : 3),
                        !this.active
                            ? theme.disabledFill()
                            : (lit && !solid ? Anim.mix(theme.surfaceRaised(), theme.accentSolid(), 0.25F) : theme.surfaceRaised())
                    );
                    Draw.roundedOutline(
                        graphics,
                        hx,
                        y + 2,
                        hx + hw,
                        y + h - 2,
                        Math.max(radius, solid ? 0 : 3),
                        solid ? (lit ? theme.focusRing() : theme.frame()) : theme.accentSolid()
                    );
                    if (this.isFocused()) {
                        Draw.focusRing(graphics, x, y, x + w, y + h, radius);
                    }

                    graphics.text(font, Component.literal(text), textX, textY, this.active ? theme.text : theme.disabledText(), theme.shadow());
                }
            }
        }
    }

    private void ticks(GuiGraphicsExtractor graphics, int y, int hw, int colour, boolean skipHandle) {
        int n = this.scale.positions();
        int travel = this.getWidth() - hw;
        if (ticksFit(n, travel)) {
            int handleCentre = handleLeft(this.value, this.getX(), this.getWidth(), hw) + hw / 2;

            for (int i = 0; i < n; i++) {
                int tx = this.getX() + hw / 2 + Math.round((float)(travel * i) / (n - 1));
                if (!skipHandle || Math.abs(tx - handleCentre) >= hw / 2 + 1) {
                    graphics.fill(tx, y + this.getHeight() - 4, tx + 1, y + this.getHeight() - 2, colour);
                }
            }
        }
    }

    record Scale(int min, int max, int step) {
        Scale(int min, int max, int step) {
            if (max >= min && step >= 1) {
                this.min = min;
                this.max = max;
                this.step = step;
            } else {
                throw new IllegalArgumentException(min + ".." + max + " by " + step);
            }
        }

        static ThemedSlider.Scale choices(int count) {
            return new ThemedSlider.Scale(0, count - 1, 1);
        }

        int positions() {
            return (this.max - this.min + this.step - 1) / this.step + 1;
        }

        int clamp(int value) {
            return Math.max(this.min, Math.min(this.max, value));
        }

        double fraction(int value) {
            return this.max == this.min ? 0.0 : (double)(this.clamp(value) - this.min) / (this.max - this.min);
        }

        int valueAt(double fraction) {
            double raw = this.min + Math.max(0.0, Math.min(1.0, fraction)) * (this.max - this.min);
            int snapped = (int)Math.round((raw - this.min) / this.step) * this.step + this.min;
            return this.max - raw < Math.abs(raw - snapped) ? this.max : this.clamp(snapped);
        }

        int nudge(int value, int direction) {
            return this.clamp(value + direction * this.step);
        }

        int next(int value) {
            return value >= this.max ? this.min : this.nudge(value, 1);
        }
    }
}
