package ua.cpg;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TimePickScreen extends DialogScreen {
    private static final UaTime.Unit[] STEPS = new UaTime.Unit[]{UaTime.Unit.SECOND, UaTime.Unit.MINUTE, UaTime.Unit.HOUR, UaTime.Unit.DAY, UaTime.Unit.WEEK};
    private static final int MAX_WIDTH = 320;
    private static final int PRESET_COLUMNS = 3;
    private static final int PRESET_HEIGHT = 20;
    private static final int GAP = 4;
    private static final int BOX_HEIGHT = 18;
    private static final int SECTION_GAP = 12;
    private final Consumer<String> onChange;
    private final List<Stepper.Step> steps;
    private String value;
    private ThemedEditBox writtenBox;
    private ThemedEditBox clockBox;
    private ThemedEditBox dateBox;
    private final WidgetScroller scroller = new WidgetScroller();
    private int readingY;
    private int presetsLabelY;
    private int stepLabelY;
    private int stepRowY;
    private int momentLabelY;
    private int writtenLabelY;
    private String clockError = "";

    public TimePickScreen(Screen parent, String initial, Consumer<String> onChange) {
        super(parent, Lang.str("cpg.commands.time.title"), Lang.str("cpg.commands.time.summary"), null, 320);
        this.value = initial == null ? "" : initial;
        this.onChange = onChange;
        this.steps = Arrays.stream(STEPS)
            .map(
                unit -> {
                    String name = unit.name().toLowerCase(Locale.ROOT);
                    return new Stepper.Step(
                        unitLabel(unit),
                        Component.literal("−"),
                        Component.literal("+"),
                        Lang.tr("cpg.commands.time.step.decrease." + name),
                        Lang.tr("cpg.commands.time.step.increase." + name),
                        () -> this.step(unit, false),
                        () -> this.step(unit, true)
                    );
                }
            )
            .toList();
    }

    private static List<String> presets() {
        return List.of("10m", "30m", "1h", "6h", "1d", "3d", "7d", "14d", "30d");
    }

    @Override
    protected int bodyHeight() {
        int presetRows = (presets().size() + 3 - 1) / 3;
        return 52 + presetRows * 24 - 4 + 12 + 10 + Stepper.height(this.steps) + 12 + 10 + 18 + 12 + 10 + 18 + 14;
    }

    @Override
    protected void initBody() {
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        this.readingY = this.layout.bodyTop();
        this.scroller.reset(this.readingY, Math.max(this.readingY + 30, this.layout.bodyBottom()), this.layout.right() + 2);
        this.presetsLabelY = this.readingY + 30 + 12;
        int presetsTop = this.presetsLabelY + 10;
        int presetWidth = (contentWidth - 8) / 3;
        List<String> presets = presets();

        for (int i = 0; i < presets.size(); i++) {
            String preset = presets.get(i);
            int column = i % 3;
            int row = i / 3;
            this.scroller
                .track(
                    this.addRenderableWidget(
                        ThemedButton.of(
                            Component.literal(spellOut(preset)),
                            b -> this.set(preset),
                            left + column * (presetWidth + 4),
                            presetsTop + row * 24,
                            presetWidth,
                            20
                        )
                    )
                );
        }

        int presetRows = (presets.size() + 3 - 1) / 3;
        int presetsBottom = presetsTop + presetRows * 24 - 4;
        this.stepLabelY = presetsBottom + 12;
        this.stepRowY = this.stepLabelY + 10;

        for (ThemedButton button : Stepper.buttons(this.steps, left, this.stepRowY, contentWidth)) {
            this.scroller.track(this.addRenderableWidget(button));
        }

        this.momentLabelY = this.stepRowY + Stepper.height(this.steps) + 12;
        int momentRowY = this.momentLabelY + 10;
        int clockWidth = (contentWidth - 4) / 2;
        if (this.clockBox == null) {
            this.clockBox = this.field("cpg.commands.time.clock.hint");
            this.clockBox.setResponder(text -> this.applyMoment());
            this.dateBox = this.field("cpg.commands.time.date.hint");
            this.dateBox.setResponder(text -> this.applyMoment());
        }

        this.place(this.clockBox, left, momentRowY, clockWidth);
        this.place(this.dateBox, left + clockWidth + 4, momentRowY, contentWidth - clockWidth - 4);
        this.writtenLabelY = momentRowY + 18 + 12;
        if (this.writtenBox == null) {
            this.writtenBox = this.field("cpg.commands.field.time.hint");
            this.writtenBox.setValue(this.value);
            this.writtenBox.setResponder(text -> {
                this.value = text;
                this.onChange.accept(text);
            });
        }

        this.place(this.writtenBox, left, this.writtenLabelY + 10, contentWidth);
        this.scroller.reserveTo(this.writtenBox.getY() + 18 + 14);
        this.scroller.apply();
    }

    private ThemedEditBox field(String hintKey) {
        ThemedEditBox box = new ThemedEditBox(this.font, 0, 0, 0, 18, Lang.tr("cpg.commands.field.time"));
        box.setMaxLength(32);
        box.setHint(Component.literal(Lang.str(hintKey)));
        boolean themed = !Theme.now().stripesRows();
        box.setBordered(!themed);
        if (themed) {
            box.setTextColor(Theme.now().text);
            box.withBacking();
        }

        return box;
    }

    private void place(ThemedEditBox box, int x, int y, int width) {
        box.setX(x);
        box.setY(y);
        box.setWidth(width);
        this.scroller.track(this.addRenderableWidget(box));
    }

    private static String unitLabel(UaTime.Unit unit) {
        return Lang.str("cpg.commands.time.unit." + unit.name().toLowerCase(Locale.ROOT));
    }

    private static String spellOut(String preset) {
        long seconds = UaTime.toSeconds(preset);
        return seconds <= 0L ? preset : Names.duration(seconds);
    }

    private void set(String written) {
        this.value = written;
        this.writtenBox.setValue(written);
        this.onChange.accept(written);
    }

    private void step(UaTime.Unit unit, boolean up) {
        this.set(UaTime.fromSeconds(UaTime.step(this.value, unit, up)));
    }

    private void applyMoment() {
        String clockText = this.clockBox.getValue().strip();
        String dateText = this.dateBox.getValue().strip();
        this.clockError = "";
        if (!clockText.isEmpty() || !dateText.isEmpty()) {
            LocalTime clock = ClockTime.parseTime(clockText);
            LocalDate date = ClockTime.parseDate(dateText);
            if ((clockText.isEmpty() || clock != null) && (dateText.isEmpty() || date != null)) {
                long seconds = ClockTime.secondsAgo(date, clock, LocalDateTime.now(), ZoneId.systemDefault());
                if (seconds < 0L) {
                    this.clockError = Lang.str("cpg.commands.time.moment.future");
                } else {
                    this.set(UaTime.fromSeconds(seconds));
                }
            }
        }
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

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Theme t = Theme.now();
        int left = this.layout.left();
        int contentWidth = this.layout.contentWidth();
        int shift = this.scroller.scroll();
        this.paintReading(graphics, t, this.readingY - shift, mouseX, mouseY);
        this.paintSectionLabel(graphics, "cpg.commands.time.presets", this.presetsLabelY - shift, mouseX, mouseY);
        this.paintSectionLabel(graphics, "cpg.commands.time.fine", this.stepLabelY - shift, mouseX, mouseY);
        int unitY = this.stepRowY - shift;
        if (this.scroller.visible(unitY, 10)) {
            Stepper.paintCaptions(graphics, this.font, this.steps, left, unitY, contentWidth, mouseX, mouseY);
        }

        this.paintSectionLabel(graphics, "cpg.commands.time.moment", this.momentLabelY - shift, mouseX, mouseY);
        this.paintSectionLabel(graphics, "cpg.commands.custom", this.writtenLabelY - shift, mouseX, mouseY);
        if (this.writtenBox.visible && !this.clockError.isEmpty()) {
            Stepper.text(
                graphics,
                this.font,
                this.clockError,
                left + contentWidth / 2,
                this.writtenBox.getY() + 18 + 4,
                contentWidth,
                t.removed,
                t.minorScale(),
                true,
                mouseX,
                mouseY
            );
        }

        this.scroller.paint(graphics, mouseX, mouseY);
    }

    private void paintSectionLabel(GuiGraphicsExtractor graphics, String key, int y, int mouseX, int mouseY) {
        if (this.scroller.visible(y, 10)) {
            Stepper.text(
                graphics, this.font, Lang.str(key), this.layout.left(), y + 1, this.layout.contentWidth(), Theme.now().muted, 1.0F, false, mouseX, mouseY
            );
        }
    }

    private void paintReading(GuiGraphicsExtractor graphics, Theme t, int readingY, int mouseX, int mouseY) {
        if (this.scroller.visible(readingY, 30)) {
            int left = this.layout.left();
            int contentWidth = this.layout.contentWidth();
            Stepper.readingBacking(graphics, left, readingY, contentWidth);
            long seconds = UaTime.toSeconds(this.value);
            int centreX = left + contentWidth / 2;
            int room = contentWidth - 8;
            if (seconds <= 0L) {
                Stepper.text(
                    graphics, this.font, Lang.str("cpg.commands.time.required"), centreX, readingY + (30 - 9) / 2, room, t.removed, 1.0F, true, mouseX, mouseY
                );
            } else {
                Stepper.text(graphics, this.font, Names.duration(seconds), centreX, readingY + 5, room, t.text, 1.0F, true, mouseX, mouseY);
                String since = Lang.str("cpg.commands.time.since", ClockTime.describeStart(seconds, LocalDateTime.now(), ZoneId.systemDefault()));
                Stepper.text(graphics, this.font, since, centreX, readingY + 5 + 9 + 2, room, t.muted, t.minorScale(), true, mouseX, mouseY);
            }
        }
    }
}
