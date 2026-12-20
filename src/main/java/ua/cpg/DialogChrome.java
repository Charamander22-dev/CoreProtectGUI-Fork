package ua.cpg;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

final class DialogChrome {
    static final int TOP_LINE_HEIGHT = 2;
    static final int CLOSE_SIZE = 18;
    static final int CLOSE_MARGIN = 6;

    private DialogChrome() {
    }

    static void panel(GuiGraphicsExtractor graphics, int panelLeft, int panelTop, int panelRight, int panelBottom, int screenWidth, int screenHeight) {
        graphics.fill(0, 0, screenWidth, screenHeight, Theme.now().scrim());
        Theme t = Theme.now();
        if (t.textured()) {
            Atlas.panel(graphics, panelLeft, panelTop, panelRight, panelBottom);
        } else if (!t.chrome) {
            graphics.fill(panelLeft, panelTop, panelRight, panelBottom, t.panel);
        } else {
            int radius = t.radius();
            Draw.rounded(graphics, panelLeft - 1, panelTop - 1, panelRight + 1, panelBottom + 1, radius + 1, Theme.now().edge());
            Draw.rounded(graphics, panelLeft, panelTop, panelRight, panelBottom, radius, t.panel);
            graphics.fill(panelLeft + radius, panelTop, panelRight - radius, panelTop + 1, Theme.now().highlight());
        }
    }

    static void fieldBacking(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        Theme t = Theme.now();
        if (!t.stripesRows()) {
            if (t.textured()) {
                Atlas.field(graphics, left, top, right - left, bottom - top, false);
            } else {
                Draw.rounded(graphics, left, top, right, bottom, t.radius(), t.field());
            }
        }
    }

    static Button closeButton(int panelRight, int panelTop, Runnable onClose) {
        Button button = ThemedButton.of(Component.literal("×"), b -> onClose.run(), panelRight - 18 - 6, panelTop + 6, 18, 18);
        button.setTooltip(Draw.tooltip(Lang.tr("cpg.settings.done")));
        return button;
    }

    static void paint(GuiGraphicsExtractor graphics, Font font, DialogLayout layout, String highlight, int noticeColour) {
        Theme t = Theme.now();
        boolean textured = t.textured();
        boolean classic = t == Theme.CLASSIC;
        int centreX = (layout.left() + layout.right()) / 2;
        if (!textured && !classic) {
            graphics.fill(layout.left(), layout.panelTop(), layout.right(), layout.panelTop() + 2, t.accentSolid());
        }

        Object window = Mc.screen();
        String title = layout.title();
        float titleScale = textured ? Draw.titleScale(font, title, layout.contentWidth() - 48) : (classic ? 1.0F : 1.45F);
        int titleY = layout.titleY() - (textured ? 3 : 0) + (classic ? (Draw.scaledHeight(font, 1.45F) - 9) / 2 : 0);
        int titleWidth = Draw.scaledWidth(font, title, titleScale);
        int titleX = Math.round(centreX - titleWidth / 2.0F);
        int titleHeight = Draw.scaledHeight(font, titleScale);
        float ink = AtlasAnim.steady(window, 120L, 420L);
        Atlas.writeStart(graphics, titleX, titleY, titleWidth, titleHeight, ink);
        Draw.scaledText(graphics, font, title, centreX - titleWidth / 2.0F, titleY, t.text, titleScale);
        Atlas.writeEnd(graphics, titleX, titleY, titleWidth, titleHeight, ink);
        float scale = t.minorScale();
        float pen = AtlasAnim.steady(window, 380L, 420L);
        int y = layout.subtitleY();

        for (String line : layout.subtitle()) {
            int w = Draw.scaledWidth(font, line, scale);
            Atlas.writeStart(graphics, centreX - w / 2, y, w, 9, pen);
            paintHighlighted(graphics, font, line, highlight, centreX, y, t.muted, classic ? t.text : t.accentSolid(), scale);
            Atlas.writeEnd(graphics, centreX - w / 2, y, w, 9, pen);
            y += Math.round(9.0F * scale) + 1;
        }

        y = layout.noticeY();

        for (String line : layout.notice()) {
            int w = Draw.scaledWidth(font, line, scale);
            Atlas.writeStart(graphics, centreX - w / 2, y, w, 9, pen);
            Draw.scaledText(graphics, font, line, centreX - w / 2.0F, y, noticeColour, scale);
            Atlas.writeEnd(graphics, centreX - w / 2, y, w, 9, pen);
            y += Math.round(9.0F * scale) + 1;
        }

        if (textured) {
            Atlas.divider(graphics, layout.left(), layout.right(), layout.dividerY(), AtlasAnim.progress(window, 300L, 420L));
        } else if (!classic) {
            graphics.fill(layout.left(), layout.dividerY(), layout.right(), layout.dividerY() + 1, t.divider());
        }
    }

    private static void paintHighlighted(
        GuiGraphicsExtractor graphics, Font font, String full, String highlight, int centreX, int y, int mutedColour, int accentColour, float scale
    ) {
        int index = highlight == null ? -1 : full.indexOf(highlight);
        int totalWidth = Draw.scaledWidth(font, full, scale);
        float x = centreX - totalWidth / 2.0F;
        if (index < 0) {
            Draw.scaledText(graphics, font, full, x, y, mutedColour, scale);
        } else {
            String before = full.substring(0, index);
            String after = full.substring(index + highlight.length());
            Draw.scaledText(graphics, font, before, x, y, mutedColour, scale);
            x += Draw.scaledWidth(font, before, scale);
            Draw.scaledText(graphics, font, highlight, x, y, accentColour, scale);
            x += Draw.scaledWidth(font, highlight, scale);
            Draw.scaledText(graphics, font, after, x, y, mutedColour, scale);
        }
    }
}
