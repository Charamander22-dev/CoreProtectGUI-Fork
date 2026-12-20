package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

abstract class DialogScreen extends Screen {
    protected final Screen parent;
    private final String titleText;
    private final String subtitleText;
    private final String highlight;
    private final int maxWidth;
    protected DialogLayout layout;
    private final List<ThemedButton> footer = new ArrayList<>();

    protected DialogScreen(Screen parent, String title, String subtitle, String highlight, int maxWidth) {
        super(Component.literal(title));
        this.parent = parent;
        this.titleText = title;
        this.subtitleText = subtitle;
        this.highlight = highlight;
        this.maxWidth = maxWidth;
    }

    @Override
    protected final void init() {
        Component notice = this.headerNotice();
        this.layout = DialogLayout.of(
            this.width,
            this.height,
            this.maxWidth,
            this.titleText,
            this.subtitleText,
            notice == null ? null : notice.getString(),
            this.font::width,
            9,
            Theme.now().minorScale()
        );
        if (Theme.now().textured()) {
            this.layout = this.layout.liftBody(8);
        }

        if (!Draw.classic()) {
            this.layout = this.layout.fitBody(this.bodyHeight());
        }

        this.footer.clear();
        this.addRenderableWidget(DialogChrome.closeButton(this.layout.right(), this.layout.panelTop(), this::onClose));
        this.initBody();
        List<DialogScreen.FooterButton> footer = this.footerButtons();
        List<Layout.Slot> slots = this.footerSlots(footer.size());

        for (int i = 0; i < footer.size(); i++) {
            DialogScreen.FooterButton b = footer.get(i);
            ThemedButton button = ThemedButton.of(b.label(), x -> b.action().run(), slots.get(i).x(), this.layout.footerY(), slots.get(i).width(), 20);
            if (b.primary()) {
                button.asPrimary();
            }

            this.footer.add(this.addRenderableWidget(button));
        }
    }

    protected int bodyHeight() {
        return -1;
    }

    protected boolean drawsOwnFrame() {
        return false;
    }

    protected ThemedButton footer(int index) {
        return this.footer.get(index);
    }

    protected Component headerNotice() {
        return null;
    }

    protected int headerNoticeColour() {
        return Theme.now().warning();
    }

    @Override
    public void resize(int width, int height) {
        GuiEventListener focused = this.getFocused();
        int index = focused == null ? -1 : this.children().indexOf(focused);
        super.resize(width, height);
        if (index >= 0 && index < this.children().size() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            this.setFocused(this.children().get(index));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return unwritten(event) ? true : super.mouseClicked(event, doubled);
    }

    protected static boolean unwritten(MouseButtonEvent event) {
        return !AtlasAnim.ready((int)event.x(), (int)event.y());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return this.unwritten(event) ? true : super.keyPressed(event);
    }

    protected boolean unwritten(KeyEvent event) {
        return event.key() != 41 && this.getFocused() instanceof AbstractWidget w && !AtlasAnim.ready(w.getX(), w.getBottom() - 1);
    }

    protected List<Layout.Slot> footerSlots(int count) {
        return this.layout.footer(count);
    }

    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false));
    }

    protected abstract void initBody();

    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!this.drawsOwnFrame()) {
            if (Draw.classic()) {
                super.extractBackground(graphics, mouseX, mouseY, partialTick);
                Draw.classicList(graphics, 0, this.layout.dividerY() + 2, this.width, this.layout.bodyBottom(), 0);
            } else {
                DialogChrome.panel(
                    graphics, this.layout.panelLeft(), this.layout.panelTop(), this.layout.panelRight(), this.layout.panelBottom(), this.width, this.height
                );
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Telemetry.guard("DialogScreen.render", () -> this.extractGuarded(graphics, mouseX, mouseY, partialTick));
    }

    private void extractGuarded(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        boolean ownFrame = this.drawsOwnFrame();
        if (!ownFrame) {
            DialogChrome.paint(graphics, this.font, this.layout, this.highlight, this.headerNoticeColour());
        }

        this.extractBody(graphics, mouseX, mouseY, partialTick);
        if (!ownFrame
            && this.layout.headerCut()
            && mouseY >= this.layout.panelTop()
            && mouseY < this.layout.dividerY()
            && mouseX >= this.layout.left()
            && mouseX < this.layout.closeX()) {
            MutableComponent full = Component.literal(this.titleText);
            if (this.subtitleText != null && !this.subtitleText.isEmpty()) {
                full.append("\n").append(this.subtitleText);
            }

            Component notice = this.headerNotice();
            if (notice != null) {
                full.append("\n").append(notice);
            }

            Draw.tooltipNow(graphics, this.font, this.font.split(full, 220), mouseX, mouseY);
        }

        Atlas.coverOnTop(graphics);
    }

    @Override
    public void onClose() {
        Mc.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    protected void addCommandExtras(
        String verb, int left, int y, int width, Supplier<String> command, Supplier<Templates.Saved> current, Consumer<Templates.Saved> apply
    ) {
        int gap = 4;
        int quarter = (width - 3 * gap) / 4;
        int lastW = width - 3 * (quarter + gap);
        this.addRenderableWidget(ThemedButton.of(Lang.tr("cpg.commands.copy"), b -> {
            String copied = "/" + command.get();
            Minecraft.getInstance().keyboardHandler.setClipboard(copied);
            CoreProtectGui.notice(Lang.str("cpg.commands.copied", copied));
        }, left, y, quarter, 18).withExplanation(Lang.tr("cpg.commands.copy.hint")));
        this.addRenderableWidget(ThemedButton.of(Component.literal("Chat"), b -> {
            String cmd = "/" + command.get();
            Mc.setScreen(new ChatScreen(cmd, false));
        }, left + quarter + gap, y, quarter, 18).withExplanation(Component.literal("Prefill chat with this command without sending")));
        this.addRenderableWidget(
            ThemedButton.of(
                    Lang.tr("cpg.commands.templates"), b -> Mc.setScreen(new TemplateScreen(this, verb, current, apply)), left + 2 * (quarter + gap), y, quarter, 18
                )
                .withExplanation(Lang.tr("cpg.commands.templates.hint"))
        );
        this.addRenderableWidget(
            ThemedButton.of(
                    Lang.tr("cpg.commands.history"), b -> Mc.setScreen(new CommandHistoryScreen(this, verb, apply)), left + 3 * (quarter + gap), y, lastW, 18
                )
                .withExplanation(Lang.tr("cpg.commands.history.hint"))
        );
    }

    protected static Button button(Component label, Runnable action, int x, int y, int width) {
        return ThemedButton.of(label, b -> action.run(), x, y, width, 20);
    }

    protected record FooterButton(Component label, Runnable action, boolean primary) {
    }
}
