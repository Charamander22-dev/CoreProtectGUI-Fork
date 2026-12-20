package ua.cpg;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class FlagPickScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 30;
    private static final int MAX_WIDTH = 360;
    private static final int MARK = 14;
    private static final int INSET = 4;
    private static final int TEXT_GAP = 8;
    private final String verb;
    private final List<String> chosen;
    private final Runnable onChange;
    private List<Flags.Flag> flags = List.of();
    private RowList<Flags.Flag> list;
    private Flags.Flag lastToggled;

    public FlagPickScreen(Screen parent, String verb, List<String> chosen, Runnable onChange) {
        super(parent, Lang.str("cpg.commands.field.flags"), Lang.str("cpg.commands.flags.summary"), null, 360);
        this.verb = verb;
        this.chosen = chosen;
        this.onChange = onChange;
    }

    @Override
    protected int bodyHeight() {
        return Flags.forVerb(this.verb).size() * 30;
    }

    @Override
    protected void initBody() {
        this.flags = Flags.forVerb(this.verb);
        int scroll = this.list == null ? -1 : this.list.scroll();
        int cursor = this.list == null ? -1 : this.list.cursor();
        this.list = new RowList<>(
            this.layout.left(),
            this.layout.bodyTop(),
            this.layout.contentWidth(),
            this.layout.bodyBottom() - this.layout.bodyTop(),
            30,
            this.flags,
            this::spoken,
            this::paintRow,
            flag -> {
                Flags.toggle(this.chosen, flag.hashtag());
                this.lastToggled = flag;
                this.onChange.run();
            }
        );
        this.list.withTooltip(this::tooltipFor);
        if (cursor >= 0) {
            this.list.withCursor(cursor);
        } else if (this.lastToggled != null) {
            this.list.withCursorOn(this.lastToggled);
        }

        this.list.withCursorOnFirst();
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }

        this.addRenderableWidget(this.list);
        this.setInitialFocus(this.list);
    }

    private boolean on(Flags.Flag flag) {
        return this.chosen.contains(flag.hashtag());
    }

    private Component spoken(Flags.Flag flag) {
        return CommonComponents.optionNameValue(Lang.tr(flag.labelKey()), CommonComponents.optionStatus(this.on(flag)));
    }

    private int textLeft(int left) {
        return left + 4 + 14 + 8;
    }

    private TextFit.Line hashtag(Flags.Flag flag, int width) {
        return TextFit.line("#" + flag.hashtag(), (int)(width / 3 / Theme.now().minorScale()), this.font::width);
    }

    private int labelRoom(Flags.Flag flag, int left, int width) {
        int hashtag = Draw.scaledWidth(this.font, this.hashtag(flag, width).text(), Theme.now().minorScale());
        return left + width - 4 - hashtag - 8 - this.textLeft(left);
    }

    private int hintRoom(int left, int width) {
        return (int)((left + width - 4 - this.textLeft(left)) / Theme.now().minorScale());
    }

    private Component tooltipFor(Flags.Flag flag) {
        int width = this.list.rowWidth();
        String label = Lang.str(flag.labelKey());
        String hint = Lang.str(flag.hintKey());
        boolean hashtagCut = this.hashtag(flag, width).cut();
        boolean cut = hashtagCut || this.font.width(label) > this.labelRoom(flag, 0, width) || this.font.width(hint) > this.hintRoom(0, width);
        return cut ? Component.literal(label + "\n" + hint + (hashtagCut ? "\n#" + flag.hashtag() : "")) : null;
    }

    private void paintRow(GuiGraphicsExtractor graphics, Flags.Flag flag, int left, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        boolean on = this.on(flag);
        int markLeft = left + 4;
        int markY = y + 6;
        boolean classic = t == Theme.CLASSIC;
        if (classic) {
            Draw.vanillaCheckbox(graphics, markLeft, markY, 14, on, hovered);
        } else {
            DialogChrome.fieldBacking(graphics, markLeft, markY, markLeft + 14, markY + 14);
            if (!t.textured()) {
                graphics.outline(markLeft, markY, 14, 14, on ? t.accentSolid() : t.muted);
            }

            if (on) {
                Draw.rounded(graphics, markLeft + 3, markY + 3, markLeft + 14 - 3, markY + 14 - 3, 2, t.accentSolid());
            }
        }

        int textLeft = this.textLeft(left);
        String label = TextFit.line(Lang.str(flag.labelKey()), this.labelRoom(flag, left, width), this.font::width).text();
        graphics.text(this.font, label, textLeft, y + 4, on ? t.text : t.muted, t.shadow());
        float scale = t.minorScale();
        String hint = TextFit.line(Lang.str(flag.hintKey()), this.hintRoom(left, width), this.font::width).text();
        Draw.scaledText(graphics, this.font, hint, textLeft, y + 5 + 9, t.muted, scale);
        String hashtag = this.hashtag(flag, width).text();
        int hashtagWidth = Draw.scaledWidth(this.font, hashtag, scale);
        Draw.scaledText(graphics, this.font, hashtag, left + width - hashtagWidth - 4, y + 4, on ? (classic ? t.text : t.accentSolid()) : t.muted, scale);
    }
}
