package ua.cpg;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class BugReportScreen extends DialogScreen {
    private static final int MAX_WIDTH = 400;
    private static final int BOX_HEIGHT = 64;
    private static final int GAP = 6;
    private static final int PREVIEW_LINES = 7;
    private static final int DESCRIPTION_MAX = 2000;
    private String description = "";
    private boolean details = false;
    private MultiLineEditBox box;
    private int previewY;
    private int statusY;
    private List<FormattedCharSequence> preview;
    private String previewOf;

    BugReportScreen(Screen parent) {
        super(parent, Lang.str("cpg.report.title"), Lang.str("cpg.help.report.body"), null, 400);
        Telemetry.refreshBlocklistSoon();
    }

    private ThemedCheckbox detailsBox() {
        return new ThemedCheckbox(this.font, Lang.tr("cpg.report.details"), this.layout.contentWidth(), this.details, v -> this.details = v);
    }

    private int lineHeight() {
        return 9 + 2;
    }

    @Override
    protected int bodyHeight() {
        return 70 + this.detailsBox().getHeight() + 6 + 8 * this.lineHeight() + 6 + 2 * this.lineHeight();
    }

    @Override
    protected void initBody() {
        Theme t = Theme.now();
        int left = this.layout.left();
        int top = this.layout.bodyTop();
        this.box = MultiLineEditBox.builder()
            .setX(left)
            .setY(top)
            .setPlaceholder(Lang.tr("cpg.report.placeholder"))
            .setShowBackground(t.stripesRows())
            .setTextColor(t.text)
            .setCursorColor(t.text)
            .setTextShadow(t.shadow())
            .build(this.font, this.layout.contentWidth(), 64, Lang.tr("cpg.report.title"));
        this.box.setCharacterLimit(2000);
        this.box.setValue(this.description);
        this.box.setValueListener(text -> this.description = text);
        this.addRenderableWidget(this.box);
        this.setInitialFocus(this.box);
        ThemedCheckbox check = this.detailsBox();
        check.setPosition(left, top + 64 + 6);
        this.addRenderableWidget(check);
        this.previewY = check.getY() + check.getHeight() + 6;
        this.statusY = this.layout.bodyBottom() - 2 * this.lineHeight();
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false),
            new DialogScreen.FooterButton(Lang.tr("cpg.report.copy"), this::copy, false),
            new DialogScreen.FooterButton(Lang.tr("cpg.report.send"), this::send, true)
        );
    }

    private Reports.Report report() {
        return Telemetry.bugReport(this.description, this.details);
    }

    private void copy() {
        Minecraft.getInstance().keyboardHandler.setClipboard(Telemetry.plain(this.report()));
        CoreProtectGui.notice(Lang.str("cpg.report.copied"));
    }

    private void send() {
        if (Telemetry.bugBlocker(this.description) == null) {
            Telemetry.sendBug(this.report());
            this.onClose();
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        if (this.box != null && !Theme.now().stripesRows()) {
            DialogChrome.fieldBacking(graphics, this.box.getX(), this.box.getY(), this.box.getRight(), this.box.getBottom());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.footer(2).active = Telemetry.bugBlocker(this.description) == null;
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        graphics.text(this.font, Lang.tr("cpg.report.preview"), left, this.previewY, t.text, t.shadow());
        String text = Telemetry.plain(this.report());
        if (!text.equals(this.previewOf)) {
            this.previewOf = text;
            this.preview = this.font.split(Component.literal(text), this.layout.contentWidth());
        }

        Draw.scissor(graphics, left, this.previewY, this.layout.right(), this.statusY - 6);
        int y = this.previewY + this.lineHeight();

        for (FormattedCharSequence line : this.preview) {
            graphics.text(this.font, line, left, y, t.muted, t.shadow());
            y += this.lineHeight();
        }

        graphics.disableScissor();
        int room = this.layout.contentWidth();
        graphics.text(
            this.font,
            TextFit.line(Lang.str("cpg.report.client", Config.get().clientId), room, this.font::width).text(),
            left,
            this.statusY,
            t.muted,
            t.shadow()
        );
        Component blocker = Telemetry.bugBlocker(this.description);
        if (blocker != null) {
            graphics.text(
                this.font, TextFit.line(blocker.getString(), room, this.font::width).text(), left, this.statusY + this.lineHeight(), t.warning(), t.shadow()
            );
        }
    }
}
