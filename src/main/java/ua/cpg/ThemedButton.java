package ua.cpg;

import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.Button.Plain;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class ThemedButton extends Plain {
    private String[] icon;
    private boolean primary;
    private Tooltip explicitTooltip;
    private boolean autoTooltip;
    private Component narration;
    private String[] leadingIcon;
    private static final int ICON_GAP = 3;
    private Component explanation;
    private Component autoTooltipFor;
    private BooleanSupplier lit;
    private Component plainLabel;
    private int ribbon;
    private Tooltip heldTooltip;
    private boolean tooltipShown = true;
    private final int wear = Atlas.newWear();
    private float pullShown;
    private long pullAt;
    private boolean ribbonLeft;
    private static final int PADDING = 3;

    private static int accentHovered(Theme theme) {
        int rgb = theme.accentSolid();
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        r = (int)(r + (255 - r) * 0.2F);
        g = (int)(g + (255 - g) * 0.2F);
        b = (int)(b + (255 - b) * 0.2F);
        return 0xFF000000 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    private ThemedButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
    }

    @Override
    public void setTooltip(Tooltip tooltip) {
        this.explicitTooltip = tooltip;
        this.autoTooltip = false;
        this.autoTooltipFor = null;
        this.offerTooltip(tooltip);
    }

    public ThemedButton withNarration(Component name) {
        this.narration = name;
        return this;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return this.narration != null ? wrapDefaultNarrationMessage(this.narration) : super.createNarrationMessage();
    }

    public ThemedButton withLeadingIcon(String[] shape) {
        this.leadingIcon = shape;
        return this;
    }

    private static String valueOf(Component message) {
        if (message.getContents() instanceof TranslatableContents t && t.getArgs().length > 0) {
            Object arg = t.getArgs()[0];
            return arg instanceof Component c ? c.getString() : String.valueOf(arg);
        } else {
            return message.getString();
        }
    }

    public ThemedButton withExplanation(Component text) {
        this.explanation = text;
        return this;
    }

    private void autoTooltip(boolean labelHidden, Component message) {
        if (this.explicitTooltip == null) {
            Component content = labelHidden ? (this.explanation == null ? message : message.copy().append("\n").append(this.explanation)) : this.explanation;
            if (content == null) {
                if (this.autoTooltip) {
                    this.offerTooltip(null);
                    this.autoTooltip = false;
                    this.autoTooltipFor = null;
                }
            } else {
                if (!this.autoTooltip || !content.equals(this.autoTooltipFor)) {
                    this.offerTooltip(Draw.tooltip(content));
                    this.autoTooltip = true;
                    this.autoTooltipFor = content;
                }
            }
        }
    }

    static boolean dropsDoubleClick(boolean doubled, boolean armed) {
        return doubled && armed;
    }

    static int focusGap(boolean primary) {
        return primary ? 1 : 0;
    }

    public static ThemedButton of(Component message, OnPress onPress, int x, int y, int width, int height) {
        return new ThemedButton(x, y, width, height, message, onPress);
    }

    public ThemedButton withIcon(String[] shape) {
        this.icon = shape;
        this.setTooltip(Draw.tooltip(this.getMessage()));
        return this;
    }

    public ThemedButton withLit(BooleanSupplier on) {
        this.lit = on;
        this.plainLabel = this.getMessage();
        return this;
    }

    @Override
    public void setMessage(Component message) {
        if (this.lit != null) {
            this.plainLabel = message;
        }

        super.setMessage(message);
    }

    public ThemedButton asPrimary() {
        this.primary = true;
        return this;
    }

    public ThemedButton asRibbon(int dye) {
        this.ribbon = dye;
        return this;
    }

    private void offerTooltip(Tooltip tooltip) {
        this.heldTooltip = tooltip;
    }

    @Override
    public void updateWidgetNarration(NarrationElementOutput output) {
        super.updateWidgetNarration(output);
        if (this.heldTooltip != null) {
            this.heldTooltip.updateNarration(output);
        }
    }

    private void holdTooltip() {
        this.tooltipShown = AtlasAnim.ready(this.getX(), this.getY());
    }

    public ThemedButton onLeft() {
        this.ribbonLeft = true;
        return this;
    }

    private void extractAtlas(GuiGraphicsExtractor graphics, Theme theme, boolean isLit) {
        Font font = Minecraft().font;
        boolean pressed = this.isHovered && this.active && Minecraft().mouseHandler.isLeftPressed();
        int x = this.getX();
        int y = this.getY();
        float settle = AtlasAnim.settle(x, y);
        if (this.ribbon != 0) {
            int edge = this.ribbonLeft ? x + this.getWidth() : x;
            boolean out = this.isHovered || this.isFocused() || isLit;
            int visible = this.getWidth() - 4;
            float target = out && !pressed ? 3.0F : 0.0F;
            long now = System.nanoTime();
            if (this.pullAt != 0L && AtlasAnim.on()) {
                this.pullShown = Anim.approach(this.pullShown, target, now - this.pullAt, 0.05);
            } else {
                this.pullShown = target;
            }

            this.pullAt = now;
            int pulled = Math.round(this.pullShown) - Math.round((visible + 2) * (1.0F - settle));
            if (!(settle <= 0.0F)) {
                Atlas.ribbon(graphics, edge, y, this.ribbon, pulled, this.ribbonLeft, visible, this.getHeight());
                if (this.isFocused() && visible + pulled > 0) {
                    Draw.focusRing(
                        graphics,
                        this.ribbonLeft ? edge - visible - pulled : edge - 1,
                        y,
                        this.ribbonLeft ? edge + 1 : edge + visible + pulled,
                        y + this.getHeight(),
                        0
                    );
                }

                int left = this.ribbonLeft ? edge - visible - pulled : edge + pulled;
                if (this.icon != null) {
                    int scale = Icons.widthOf(this.icon) * 2 <= visible - 2 && Icons.heightOf(this.icon) * 2 <= this.getHeight() - 4 ? 2 : 1;
                    int iw = Icons.widthOf(this.icon) * scale;
                    int ih = Icons.heightOf(this.icon) * scale;
                    int ix = left + (visible - iw) / 2 + (this.ribbonLeft ? 1 : 0);
                    int iy = y + (this.getHeight() - ih) / 2;
                    Icons.draw(graphics, this.icon, ix + 1, iy + 1, -1728053248, scale);
                    Icons.draw(graphics, this.icon, ix, iy, isLit ? -2344 : -924736, scale);
                } else {
                    graphics.text(font, this.getMessage(), left + 3, y + (this.getHeight() - 9) / 2 + 1, -924736, false);
                }
            }
        } else if (!(settle <= 0.0F)) {
            y += Atlas.settleDrop(settle);
            Atlas.Button style = this.primary ? Atlas.Button.PRIMARY : Atlas.Button.PLAIN;
            Atlas.button(graphics, style, x, y, this.getWidth(), this.getHeight(), this.active, this.isHovered, pressed, this.isFocused(), settle, this.wear);
            int colour = Anim.fadeAlpha(
                isLit && this.active && style == Atlas.Button.PLAIN ? theme.added : Atlas.labelColour(style, this.active, this.isHovered), settle
            );
            int shift = pressed && style == Atlas.Button.PLAIN ? 1 : 0;
            if (this.icon != null) {
                Icons.draw(
                    graphics,
                    this.icon,
                    x + (this.getWidth() - Icons.widthOf(this.icon)) / 2,
                    y + shift + (this.getHeight() - Icons.heightOf(this.icon)) / 2,
                    colour,
                    1
                );
            } else {
                Component label = this.fitted();
                graphics.text(font, label, x + (this.getWidth() - font.width(label)) / 2, y + shift + (this.getHeight() - 9) / 2 + 1, colour, false);
            }
        }
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.holdTooltip();
        if (this.tooltipShown) {
            Draw.widgetTooltip(graphics, this, this.heldTooltip, mouseX, mouseY);
        }

        Theme theme = Theme.now();
        boolean isLit = this.lit != null && this.lit.getAsBoolean();
        if (theme.textured()) {
            this.extractAtlas(graphics, theme, isLit);
        } else if (theme.stripesRows()) {
            if (this.lit != null) {
                super.setMessage(isLit ? this.plainLabel.copy().withColor(theme.added) : this.plainLabel);
            }

            if (this.icon != null) {
                Component full = this.getMessage();
                super.setMessage(Component.empty());
                super.extractContents(graphics, mouseX, mouseY, partialTick);
                super.setMessage(full);
                int colour = !this.active ? theme.muted : (isLit ? theme.added : theme.text);
                Icons.draw(
                    graphics,
                    this.icon,
                    this.getX() + (this.getWidth() - Icons.widthOf(this.icon)) / 2,
                    this.getY() + (this.getHeight() - Icons.heightOf(this.icon)) / 2,
                    colour,
                    1
                );
            } else if (this.leadingIcon != null) {
                Component full = this.getMessage();
                super.setMessage(Component.empty());
                super.extractContents(graphics, mouseX, mouseY, partialTick);
                super.setMessage(full);
                this.drawIconAndValue(graphics, this.active ? theme.text : theme.muted);
            } else {
                Component full = this.getMessage();
                Component shown = this.fitted();
                if (shown != full) {
                    super.setMessage(shown.copy().withStyle(full.getStyle()));
                }

                super.extractContents(graphics, mouseX, mouseY, partialTick);
                if (shown != full) {
                    super.setMessage(full);
                }
            }
        } else {
            int left = this.getX();
            int top = this.getY();
            int right = left + this.getWidth();
            int bottom = top + this.getHeight();
            boolean hovered = this.isHovered;
            int radius = this.primary ? Math.max(theme.radius(), 3) : theme.radius();
            int surface;
            if (!this.active) {
                surface = Theme.now().disabledFill();
            } else if (this.primary) {
                surface = hovered ? accentHovered(theme) : theme.accentSolid();
            } else {
                surface = hovered ? Theme.now().hover() : theme.button;
            }

            Draw.rounded(graphics, left, top, right, bottom, radius, surface);
            if (this.isFocused()) {
                int g = focusGap(this.primary);
                Draw.focusRing(graphics, left - g, top - g, right + g, bottom + g, radius + g);
            }

            if (!this.primary) {
                graphics.fill(left + radius, top, right - radius, top + 1, hovered ? Theme.now().hover() : Theme.now().hairline());
            }

            int colour = !this.active ? theme.disabledText() : (this.primary ? Theme.now().onAccent() : (isLit ? theme.added : theme.text));
            if (this.icon != null) {
                Icons.draw(
                    graphics,
                    this.icon,
                    left + (this.getWidth() - Icons.widthOf(this.icon)) / 2,
                    top + (this.getHeight() - Icons.heightOf(this.icon)) / 2,
                    colour,
                    1
                );
            } else if (this.leadingIcon != null) {
                this.drawIconAndValue(graphics, colour);
            } else {
                int textY = top + (this.getHeight() - 9) / 2 + 1;
                Draw.centered(graphics, Minecraft().font, this.fitted(), left + this.getWidth() / 2, textY, colour);
            }
        }
    }

    private Component fitted() {
        Font font = Minecraft().font;
        Component message = this.getMessage();
        String full = message.getString();
        TextFit.Line line = TextFit.choose(full, shortForm(message), this.getWidth() - 6, font::width);
        this.autoTooltip(line.cut(), message);
        return line.cut() ? Component.literal(line.text()) : message;
    }

    private void drawIconAndValue(GuiGraphicsExtractor graphics, int colour) {
        Font font = Minecraft().font;
        Component message = this.getMessage();
        int iconWidth = Icons.widthOf(this.leadingIcon);
        int room = this.getWidth() - 6 - iconWidth - 3;
        TextFit.Line value = TextFit.line(valueOf(message), room, font::width);
        this.autoTooltip(true, message);
        int groupWidth = iconWidth + 3 + font.width(value.text());
        int x = this.getX() + Math.max(3, (this.getWidth() - groupWidth) / 2);
        Icons.draw(graphics, this.leadingIcon, x, this.getY() + (this.getHeight() - Icons.heightOf(this.leadingIcon)) / 2, colour, 1);
        graphics.text(font, value.text(), x + iconWidth + 3, this.getY() + (this.getHeight() - 9) / 2 + 1, colour, Theme.now().shadow());
    }

    static String shortForm(Component message) {
        return message.getContents() instanceof TranslatableContents t ? Lang.shortStr(t.getKey(), t.getArgs()) : null;
    }

    private static Minecraft Minecraft() {
        return Minecraft.getInstance();
    }
}
