package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

final class Stepper {
    static final int HEIGHT = 20;
    static final int READING_HEIGHT = 30;
    static final int CAPTION_HEIGHT = 10;
    static final int GAP = 4;
    static final int PAIR_GAP = 2;

    private Stepper() {
    }

    static List<Layout.Slot> cells(int left, int width, int count) {
        List<Layout.Slot> out = new ArrayList<>(count);
        if (count <= 0) {
            return out;
        }

        int cell = Math.max(0, (width - (count - 1) * 4) / count);

        for (int i = 0; i < count; i++) {
            out.add(new Layout.Slot(left + i * (cell + 4), cell));
        }

        return out;
    }

    static List<Layout.Slot> pair(Layout.Slot cell) {
        int half = Math.max(0, (cell.width() - 2) / 2);
        return List.of(new Layout.Slot(cell.x(), half), new Layout.Slot(cell.x() + cell.width() - half, half));
    }

    static int height(List<Stepper.Step> steps) {
        return captioned(steps) ? 30 : 20;
    }

    private static boolean captioned(List<Stepper.Step> steps) {
        return steps.stream().anyMatch(s -> s.caption() != null);
    }

    static List<ThemedButton> buttons(List<Stepper.Step> steps, int left, int y, int width) {
        int buttonY = captioned(steps) ? y + 10 : y;
        List<Layout.Slot> cells = cells(left, width, steps.size());
        List<ThemedButton> out = new ArrayList<>();

        for (int i = 0; i < steps.size(); i++) {
            Stepper.Step step = steps.get(i);
            List<Layout.Slot> pair = pair(cells.get(i));
            out.add(ThemedButton.of(step.down(), b -> step.onDown().run(), pair.get(0).x(), buttonY, pair.get(0).width(), 20).withNarration(step.spokenDown()));
            out.add(ThemedButton.of(step.up(), b -> step.onUp().run(), pair.get(1).x(), buttonY, pair.get(1).width(), 20).withNarration(step.spokenUp()));
        }

        return out;
    }

    static void paintCaptions(GuiGraphicsExtractor graphics, Font font, List<Stepper.Step> steps, int left, int y, int width, int mouseX, int mouseY) {
        List<Layout.Slot> cells = cells(left, width, steps.size());

        for (int i = 0; i < steps.size(); i++) {
            String caption = steps.get(i).caption();
            if (caption != null) {
                Layout.Slot cell = cells.get(i);
                text(graphics, font, caption, cell.x() + cell.width() / 2, y, cell.width(), Theme.now().muted, 1.0F, true, mouseX, mouseY);
            }
        }
    }

    static void readingBacking(GuiGraphicsExtractor graphics, int left, int y, int width) {
        DialogChrome.fieldBacking(graphics, left, y, left + width, y + 30);
    }

    static void text(
        GuiGraphicsExtractor graphics, Font font, String text, int x, int y, int room, int colour, float scale, boolean centred, int mouseX, int mouseY
    ) {
        TextFit.Line line = TextFit.line(text, (int)(room / scale), font::width);
        int drawn = Draw.scaledWidth(font, line.text(), scale);
        float left = centred ? x - drawn / 2.0F : x;
        Draw.scaledText(graphics, font, line.text(), left, y, colour, scale);
        if (line.cut() && mouseX >= left && mouseX < left + drawn && mouseY >= y && mouseY < y + Draw.scaledHeight(font, scale)) {
            Draw.tooltipNow(graphics, font, font.split(Component.literal(text), 220), mouseX, mouseY);
        }
    }

    record Step(String caption, Component down, Component up, Component spokenDown, Component spokenUp, Runnable onDown, Runnable onUp) {
    }
}
