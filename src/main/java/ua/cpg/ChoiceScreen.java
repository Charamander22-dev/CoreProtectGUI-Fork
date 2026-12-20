package ua.cpg;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ChoiceScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 30;
    private static final int MAX_WIDTH = 360;
    private static final int INSET = 8;
    private static final String TICK = "✔";
    private final List<ChoiceScreen.Choice> choices;
    private final String current;
    private final Consumer<String> onPick;
    private RowList<ChoiceScreen.Choice> list;

    public ChoiceScreen(Screen parent, String title, String subtitle, List<ChoiceScreen.Choice> choices, String current, Consumer<String> onPick) {
        super(parent, title, subtitle, null, 360);
        this.choices = choices;
        this.current = current == null ? "" : current;
        this.onPick = onPick;
    }

    @Override
    protected int bodyHeight() {
        return this.choices.size() * 30;
    }

    @Override
    protected void initBody() {
        int scroll = this.list == null ? -1 : this.list.scroll();
        this.list = new RowList<>(
            this.layout.left(),
            this.layout.bodyTop(),
            this.layout.contentWidth(),
            this.layout.bodyBottom() - this.layout.bodyTop(),
            30,
            this.choices,
            ChoiceScreen.Choice::label,
            this::paintRow,
            choice -> {
                this.onPick.accept(choice.value());
                this.onClose();
            }
        );
        this.list.withTooltip(this::tooltipFor).withSelected(c -> Draw.classic() && c.value().equals(this.current));
        this.choices.stream().filter(c -> c.value().equals(this.current)).findFirst().ifPresent(this.list::withCursorOn);
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }

        this.addRenderableWidget(this.list);
        this.setInitialFocus(this.list);
    }

    private int textRoom(ChoiceScreen.Choice choice) {
        int iconRoom = choice.icon() == null ? 0 : Icons.widthOf(choice.icon()) * 2 + 8;
        int width = this.list == null ? this.layout.contentWidth() : this.list.rowWidth();
        return width - 8 - iconRoom - this.font.width("✔") - 8 - 8;
    }

    private Component tooltipFor(ChoiceScreen.Choice choice) {
        int room = this.textRoom(choice);
        float scale = Theme.now().minorScale();
        String description = choice.description().getString();
        boolean cut = this.font.width(choice.label().getString()) > room || !description.isEmpty() && this.font.width(description) > room / scale;
        if (!cut) {
            return null;
        } else {
            return description.isEmpty() ? choice.label() : choice.label().copy().append("\n").append(choice.description());
        }
    }

    private void paintRow(GuiGraphicsExtractor graphics, ChoiceScreen.Choice choice, int left, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        boolean picked = choice.value().equals(this.current);
        if (picked && !hovered && t != Theme.CLASSIC) {
            Draw.rounded(graphics, left, y, left + width, y + height, t.radius(), t.hover());
        }

        int textLeft = left + 8;
        if (choice.icon() != null) {
            int size = Icons.widthOf(choice.icon()) * 2;
            int iconY = y + (height - Icons.heightOf(choice.icon()) * 2) / 2;
            Icons.drawAction(graphics, choice.verb(), choice.icon(), textLeft, iconY, choice.colour(), size);
            textLeft += size + 8;
        }

        int textRoom = left + width - 8 - this.font.width("✔") - 8 - textLeft;
        String label = TextFit.line(choice.label().getString(), textRoom, this.font::width).text();
        String description = choice.description().getString();
        if (description.isEmpty()) {
            graphics.text(this.font, label, textLeft, y + (height - 9) / 2, t.text, t.shadow());
        } else {
            graphics.text(this.font, label, textLeft, y + 4, t.text, t.shadow());
            float scale = t.minorScale();
            String fitted = TextFit.line(description, (int)(textRoom / scale), this.font::width).text();
            Draw.scaledText(graphics, this.font, fitted, textLeft, y + 4 + 9 + 2, t.muted, scale);
        }

        if (picked) {
            graphics.text(this.font, "✔", left + width - this.font.width("✔") - 8, y + (height - 9) / 2, t.added, t.shadow());
        }
    }

    public record Choice(String value, Component label, Component description, String[] icon, String verb, int colour) {
        public Choice(String value, Component label, Component description) {
            this(value, label, description, null, null, 0);
        }
    }
}
