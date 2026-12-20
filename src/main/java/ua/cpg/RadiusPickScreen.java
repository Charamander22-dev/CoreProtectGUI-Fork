package ua.cpg;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class RadiusPickScreen extends DialogScreen {
    private static final int[] PRESETS = new int[]{5, 10, 25, 30, 50, 75, 100};
    private static final int[] STEPS = new int[]{1, 5, 25};
    private static final int MAX_WIDTH = 320;
    private static final int PRESET_COLUMNS = 2;
    private static final int PRESET_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int SPECIAL_HEIGHT = 20;
    private static final int PREVIEW_HEIGHT = 20;
    private static final int SECTION_GAP = 12;
    private static final int SELECTION_GAP = 3;
    private static final int MAX_RADIUS = 10000;
    private final Consumer<String> onChange;
    private final List<Stepper.Step> steps;
    private String value;
    private final WidgetScroller scroller = new WidgetScroller();
    private ThemedEditBox box;
    private Button previewButton;
    private int readingY;
    private int presetsLabelY;
    private int stepLabelY;
    private int specialLabelY;
    private int selectionY;

    public RadiusPickScreen(Screen parent, String initial, Consumer<String> onChange) {
        super(parent, Lang.str("cpg.commands.field.radius"), Lang.str("cpg.commands.radius.summary"), null, 320);
        this.value = initial == null ? "" : initial;
        this.onChange = onChange;
        this.steps = Arrays.stream(STEPS)
            .mapToObj(
                step -> new Stepper.Step(
                    null,
                    Component.literal("−" + step),
                    Component.literal("+" + step),
                    Lang.tr("cpg.commands.radius.step.decrease", String.valueOf(step)),
                    Lang.tr("cpg.commands.radius.step.increase", String.valueOf(step)),
                    () -> this.nudge(-step),
                    () -> this.nudge(step)
                )
            )
            .toList();
        WorldEditCui.request();
    }

    static String label(String value) {
        if (value == null || value.isEmpty()) {
            return Lang.str("cpg.commands.radius.preset.default");
        } else if (value.equals("#global")) {
            return Lang.str("cpg.commands.radius.preset.global");
        } else {
            return value.equals("#worldedit") ? Lang.str("cpg.commands.radius.preset.worldedit") : Lang.str("cpg.commands.radius.blocks", value);
        }
    }

    private int blocks() {
        return blocksOf(this.value);
    }

    private static int blocksOf(String value) {
        try {
            return Math.max(0, Math.min(10000, Integer.parseInt(value.strip())));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    protected int bodyHeight() {
        int presetRows = (PRESETS.length + 2 - 1) / 2;
        return 52 + presetRows * 24 - 4 + 12 + 10 + Stepper.height(this.steps) + 12 + 10 + 20 + 3 + 10 + 12 + 20;
    }

    @Override
    protected void initBody() {
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        int previewY = this.layout.bodyBottom() - 20;
        int sectionsTop = this.layout.bodyTop();
        this.scroller.reset(sectionsTop, Math.max(sectionsTop + 30, previewY - 12), this.layout.right() + 2);
        this.readingY = sectionsTop;
        if (this.box == null) {
            this.box = new ThemedEditBox(this.font, left, this.readingY, contentWidth, 30, Lang.tr("cpg.commands.field.radius"));
            this.box.setMaxLength(16);
            this.box.setHint(Component.literal(Lang.str("cpg.commands.radius.hint")));
            boolean themed = !Theme.now().stripesRows();
            this.box.setBordered(!themed);
            if (themed) {
                this.box.setTextColor(Theme.now().text);
                this.box.withBacking();
            }

            this.box.setValue(this.value);
            this.box.setResponder(text -> {
                this.value = text;
                this.onChange.accept(text);
                this.updatePreviewButton();
            });
        }

        this.box.setX(left);
        this.box.setY(this.readingY);
        this.box.setWidth(contentWidth);
        this.scroller.track(this.addRenderableWidget(this.box));
        this.presetsLabelY = this.readingY + 30 + 12;
        int presetsTop = this.presetsLabelY + 10;
        int presetWidth = (contentWidth - 4) / 2;

        for (int i = 0; i < PRESETS.length; i++) {
            String preset = String.valueOf(PRESETS[i]);
            int column = i % 2;
            int row = i / 2;
            this.scroller
                .track(
                    this.addRenderableWidget(
                        ThemedButton.of(
                            Lang.tr("cpg.commands.radius.blocks", preset),
                            b -> this.set(preset),
                            left + column * (presetWidth + 4),
                            presetsTop + row * 24,
                            presetWidth,
                            20
                        )
                    )
                );
        }

        int presetRows = (PRESETS.length + 2 - 1) / 2;
        int presetsBottom = presetsTop + presetRows * 24 - 4;
        this.stepLabelY = presetsBottom + 12;
        int stepRowY = this.stepLabelY + 10;

        for (ThemedButton button : Stepper.buttons(this.steps, left, stepRowY, contentWidth)) {
            this.scroller.track(this.addRenderableWidget(button));
        }

        this.specialLabelY = stepRowY + Stepper.height(this.steps) + 12;
        int specialTop = this.specialLabelY + 10;
        int specialWidth = (contentWidth - 8) / 3;
        this.scroller
            .track(
                this.addRenderableWidget(
                    ThemedButton.of(Lang.tr("cpg.commands.radius.preset.default"), b -> this.set(""), left, specialTop, specialWidth, 20)
                        .withExplanation(Lang.tr("cpg.commands.radius.preset.default.hint"))
                )
            );
        this.scroller
            .track(
                this.addRenderableWidget(
                    ThemedButton.of(
                            Lang.tr("cpg.commands.radius.preset.global"), b -> this.set("#global"), left + specialWidth + 4, specialTop, specialWidth, 20
                        )
                        .withExplanation(Lang.tr("cpg.commands.radius.preset.global.hint"))
                )
            );
        this.scroller
            .track(
                this.addRenderableWidget(
                    ThemedButton.of(
                            Lang.tr("cpg.commands.radius.preset.worldedit"),
                            b -> this.set("#worldedit"),
                            left + 2 * (specialWidth + 4),
                            specialTop,
                            specialWidth,
                            20
                        )
                        .withExplanation(Lang.tr("cpg.commands.radius.preset.worldedit.hint"))
                )
            );
        this.selectionY = specialTop + 20 + 3;
        this.scroller.reserveTo(this.selectionY + 10);
        this.previewButton = ThemedButton.of(Lang.tr("cpg.commands.radius.preview"), b -> preview(this.value), left, previewY, contentWidth, 20);
        this.addRenderableWidget(this.previewButton);
        this.updatePreviewButton();
        this.scroller.apply();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        return unwritten(event) ? true : this.scroller.pressed(event.x(), event.y()) || super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        return this.scroller.dragged(event.y()) || super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.scroller.released();
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return this.scroller.wheel(mouseY, scrollY, 24) || super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean isWorldEdit(String value) {
        return value.equals("#worldedit");
    }

    private void updatePreviewButton() {
        if (this.previewButton != null) {
            this.previewButton.active = isWorldEdit(this.value) ? WorldEditCui.previewable() : RadiusPreview.withinReach(this.blocks());
        }
    }

    private static void preview(String value) {
        if (isWorldEdit(value)) {
            RadiusPreview.stop();
            WorldEditCui.preview();
        } else {
            RadiusPreview.show(blocksOf(value));
        }
    }

    private void set(String written) {
        this.value = written;
        this.box.setValue(written);
        this.onChange.accept(written);
        this.updatePreviewButton();
        preview(written);
    }

    private void nudge(int step) {
        int next = Math.max(0, Math.min(10000, this.blocks() + step));
        this.set(next == 0 ? "" : String.valueOf(next));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (!RadiusPreview.showing() && !WorldEditCui.previewing()) {
            super.extractBackground(graphics, mouseX, mouseY, partialTick);
        } else {
            Theme t = Theme.now();
            int panelLeft = this.layout.panelLeft();
            int panelRight = this.layout.panelRight();
            int top = this.layout.panelTop();
            int bottom = this.layout.panelBottom();
            if (t.textured()) {
                Atlas.panel(graphics, panelLeft, top, panelRight, bottom);
            } else if (t == Theme.CLASSIC) {
                this.extractMenuBackground(graphics, panelLeft, top, panelRight - panelLeft, bottom - top);
            } else if (!t.chrome) {
                graphics.fill(panelLeft, top, panelRight, bottom, t.panel);
            } else {
                int radius = t.radius();
                Draw.rounded(graphics, panelLeft - 1, top - 1, panelRight + 1, bottom + 1, radius + 1, t.edge());
                Draw.rounded(graphics, panelLeft, top, panelRight, bottom, radius, t.panel);
                graphics.fill(panelLeft + radius, top, panelRight - radius, top + 1, t.highlight());
            }
        }
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        int shift = this.scroller.scroll();
        int y = this.readingY - shift;
        if (this.scroller.visible(y, 30)) {
            String reading = label(this.value);
            float scale = t.minorScale();
            int room = contentWidth / 3 - 6;
            int shown = Math.min(Draw.scaledWidth(this.font, reading, scale), room);
            Stepper.text(
                graphics,
                this.font,
                reading,
                left + contentWidth - shown - 6,
                Math.round(y + (30 - Draw.scaledHeight(this.font, scale)) / 2.0F),
                room,
                t.muted,
                scale,
                false,
                mouseX,
                mouseY
            );
        }

        this.paintSectionLabel(graphics, "cpg.commands.radius.presets", this.presetsLabelY - shift, mouseX, mouseY);
        this.paintSectionLabel(graphics, "cpg.commands.time.fine", this.stepLabelY - shift, mouseX, mouseY);
        this.paintSectionLabel(graphics, "cpg.commands.radius.whole", this.specialLabelY - shift, mouseX, mouseY);
        if (this.scroller.visible(this.selectionY - shift, 10)) {
            String selection = WorldEditCui.describe();
            Stepper.text(
                graphics,
                this.font,
                selection != null ? selection : Lang.str("cpg.commands.radius.worldedit.none"),
                this.layout.left(),
                this.selectionY - shift + 1,
                contentWidth,
                t.muted,
                t.minorScale(),
                false,
                mouseX,
                mouseY
            );
        }

        this.scroller.paint(graphics, mouseX, mouseY);
        this.updatePreviewButton();
        if (!isWorldEdit(this.value) && !RadiusPreview.withinReach(this.blocks()) && this.previewButton != null) {
            String note = Lang.str("cpg.commands.radius.preview.far", String.valueOf(RadiusPreview.maxReach()));
            Stepper.text(
                graphics, this.font, note, left + contentWidth / 2, this.previewButton.getY() - 11, contentWidth, t.muted, t.minorScale(), true, mouseX, mouseY
            );
        }
    }

    private void paintSectionLabel(GuiGraphicsExtractor graphics, String key, int y, int mouseX, int mouseY) {
        if (this.scroller.visible(y, 10)) {
            Stepper.text(
                graphics, this.font, Lang.str(key), this.layout.left(), y + 1, this.layout.contentWidth(), Theme.now().muted, 1.0F, false, mouseX, mouseY
            );
        }
    }

    @Override
    public void onClose() {
        RadiusPreview.stop();
        super.onClose();
    }
}
