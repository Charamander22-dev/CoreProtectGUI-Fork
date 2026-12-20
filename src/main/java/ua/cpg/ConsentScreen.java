package ua.cpg;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.FormattedCharSequence;

final class ConsentScreen extends DialogScreen {
    private static final int MAX_WIDTH = 360;
    private static final int LINE_GAP = 2;
    private static final int SECTION_GAP = 8;
    private boolean stats;
    private boolean errors;
    private boolean chosen;
    private int textBottom;

    ConsentScreen(Screen parent) {
        super(parent, Lang.str("cpg.consent.title"), Lang.str("cpg.consent.subtitle"), null, 360);
    }

    private List<FormattedCharSequence> text() {
        return this.font.split(Lang.tr("cpg.consent.body"), this.layout.contentWidth());
    }

    private ThemedCheckbox box(String key, boolean on, Consumer<Boolean> set) {
        return new ThemedCheckbox(this.font, Lang.tr(key), this.layout.contentWidth(), on, set);
    }

    @Override
    protected int bodyHeight() {
        return this.text().size() * (9 + 2)
            + 8
            + this.box("cpg.consent.stats", false, v -> {}).getHeight()
            + 8
            + this.box("cpg.consent.errors", false, v -> {}).getHeight();
    }

    @Override
    protected void initBody() {
        ThemedCheckbox statsBox = this.box("cpg.consent.stats", this.stats, v -> this.choose(() -> this.stats = v));
        ThemedCheckbox errorsBox = this.box("cpg.consent.errors", this.errors, v -> this.choose(() -> this.errors = v));
        int errorsY = this.layout.bodyBottom() - errorsBox.getHeight();
        int statsY = errorsY - 8 - statsBox.getHeight();
        this.textBottom = statsY - 8;
        statsBox.setPosition(this.layout.left(), statsY);
        errorsBox.setPosition(this.layout.left(), errorsY);
        this.addRenderableWidget(statsBox);
        this.addRenderableWidget(errorsBox);
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.consent.later"), this::onClose, false),
            this.chosen
                ? new DialogScreen.FooterButton(Lang.tr("cpg.consent.save"), this::save, true)
                : new DialogScreen.FooterButton(Lang.tr("cpg.consent.agree"), this::agree, true)
        );
    }

    private void choose(Runnable change) {
        change.run();
        if (!this.chosen) {
            this.chosen = true;
            this.rebuildWidgets();
        }
    }

    private void agree() {
        this.stats = true;
        this.errors = true;
        this.save();
    }

    private void save() {
        Config config = Config.get();
        config.shareStats = this.stats;
        config.shareErrors = this.errors;
        this.onClose();
    }

    @Override
    public void onClose() {
        Config config = Config.get();
        config.telemetryAsked = true;
        config.save();
        super.onClose();
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int top = this.layout.bodyTop();
        Draw.scissor(graphics, this.layout.left(), top, this.layout.right(), this.textBottom);
        int y = top;

        for (FormattedCharSequence line : this.text()) {
            graphics.text(this.font, line, this.layout.left(), y, t.text, t.shadow());
            y += 9 + 2;
        }

        graphics.disableScissor();
    }
}
