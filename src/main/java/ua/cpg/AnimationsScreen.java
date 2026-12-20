package ua.cpg;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class AnimationsScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 30;
    private static final int MAX_WIDTH = 380;
    private static final int INSET = 8;
    static final List<AnimationsScreen.Toggle> TOGGLES = List.of(
        new AnimationsScreen.Toggle("cpg.atlas_anims.book", c -> c.atlasAnimBook, (c, v) -> c.atlasAnimBook = v),
        new AnimationsScreen.Toggle("cpg.atlas_anims.ink", c -> c.atlasAnimInk, (c, v) -> c.atlasAnimInk = v),
        new AnimationsScreen.Toggle("cpg.atlas_anims.dialogs", c -> c.atlasAnimDialogs, (c, v) -> c.atlasAnimDialogs = v),
        new AnimationsScreen.Toggle("cpg.atlas_anims.controls", c -> c.atlasAnimControls, (c, v) -> c.atlasAnimControls = v),
        new AnimationsScreen.Toggle("cpg.atlas_anims.rows", c -> c.atlasAnimRows, (c, v) -> c.atlasAnimRows = v),
        new AnimationsScreen.Toggle("cpg.atlas_anims.page_turn", c -> c.atlasAnimPageTurn, (c, v) -> c.atlasAnimPageTurn = v)
    );
    private RowList<AnimationsScreen.Toggle> list;
    private final float[] shown = new float[TOGGLES.size()];
    private final long[] shownAt = new long[TOGGLES.size()];
    private final int[] wear = TOGGLES.stream().mapToInt(t -> Atlas.newWear()).toArray();

    static long countOn(Config config) {
        return TOGGLES.stream().filter(t -> t.on().test(config)).count();
    }

    AnimationsScreen(Screen parent) {
        super(parent, Lang.str("cpg.atlas_anims.title"), Lang.str("cpg.atlas_anims.subtitle"), null, 380);
    }

    @Override
    protected int bodyHeight() {
        return TOGGLES.size() * 30;
    }

    @Override
    protected Component headerNotice() {
        return Anim.enabled() ? null : Lang.tr("cpg.atlas_anims.all_off");
    }

    @Override
    protected void initBody() {
        int scroll = this.list == null ? -1 : this.list.scroll();
        int cursor = this.list == null ? -1 : this.list.cursor();
        this.list = new RowList<>(
            this.layout.left(),
            this.layout.bodyTop(),
            this.layout.contentWidth(),
            this.layout.bodyBottom() - this.layout.bodyTop(),
            30,
            TOGGLES,
            this::narration,
            this::paintRow,
            this::flip
        );
        this.list.withTooltip(this::tooltipFor);
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }

        if (cursor >= 0) {
            this.list.withCursor(cursor);
        }

        this.addRenderableWidget(this.list);
        this.setInitialFocus(this.list);
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false),
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.reset"), () -> {
                Config.get().resetAtlasAnims();
                Config.get().save();
            }, false)
        );
    }

    private void flip(AnimationsScreen.Toggle toggle) {
        Config config = Config.get();
        toggle.set().accept(config, !toggle.on().test(config));
        config.save();
    }

    private static Component state(AnimationsScreen.Toggle toggle) {
        return Lang.tr(toggle.on().test(Config.get()) ? "cpg.settings.on" : "cpg.settings.off");
    }

    private Component narration(AnimationsScreen.Toggle toggle) {
        return Lang.tr(toggle.key()).copy().append(", ").append(state(toggle));
    }

    private int textRoom() {
        int width = this.list == null ? this.layout.contentWidth() : this.list.rowWidth();
        return width - 8 - 34 - 8 - 8;
    }

    private Component tooltipFor(AnimationsScreen.Toggle toggle) {
        int room = this.textRoom();
        Component label = Lang.tr(toggle.key());
        Component hint = Lang.tr(toggle.key() + ".hint");
        boolean cut = this.font.width(label) > room || this.font.width(hint) > room / Theme.now().minorScale();
        return cut ? label.copy().append("\n").append(hint) : null;
    }

    private void paintRow(GuiGraphicsExtractor graphics, AnimationsScreen.Toggle toggle, int left, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        boolean on = toggle.on().test(Config.get());
        int textLeft = left + 8;
        int room = this.textRoom();
        String label = TextFit.line(Lang.str(toggle.key()), room, this.font::width).text();
        graphics.text(this.font, label, textLeft, y + 4, t.text, t.shadow());
        float scale = t.minorScale();
        String hint = TextFit.line(Lang.str(toggle.key() + ".hint"), (int)(room / scale), this.font::width).text();
        Draw.scaledText(graphics, this.font, hint, textLeft, y + 4 + 9 + 2, t.muted, scale);
        int i = TOGGLES.indexOf(toggle);
        long now = System.nanoTime();
        float target = on ? 1.0F : 0.0F;
        this.shown[i] = this.shownAt[i] == 0L ? target : Anim.approach(this.shown[i], target, now - this.shownAt[i], 0.04);
        this.shownAt[i] = now;
        ThemedToggle.paint(graphics, left + width - 8 - 34, y + (height - 20) / 2, 34, 20, this.shown[i], true, hovered, false, this.wear[i]);
    }

    record Toggle(String key, Predicate<Config> on, BiConsumer<Config, Boolean> set) {
    }
}
