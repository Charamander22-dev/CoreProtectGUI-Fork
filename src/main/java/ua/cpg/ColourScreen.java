package ua.cpg;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ColourScreen extends Screen {
    private static final int ROW_HEIGHT = 14;
    private static final int MARKER = -1;
    private static final int FIELD_STEPS = 48;
    private static final int HUE_HEIGHT = 12;
    private static final int SWATCH = 14;
    private static final int PANEL_TOP = 4;
    private static final int PREVIEW_SCALE = 2;
    private static final int PREVIEW_BOX = 20;
    private final Screen parent;
    private final List<String> actions = ActionColours.configured();
    private String selected = this.actions.isEmpty() ? "placed" : this.actions.getFirst();
    private float hue;
    private float saturation;
    private float value;
    private ColourLayout layout;
    private RowList<String> list;
    private ThemedEditBox hexField;
    private int left;
    private int listWidth;
    private int listGutter;
    private int mixerX;
    private int fieldY;
    private int fieldSize = 96;
    private int hueY;
    private int presetY;
    private int hexY;
    private int iconY;
    private int mixerScroll;
    private final Scrollbar mixerBar = new Scrollbar();
    private final long openedAt = System.currentTimeMillis();
    private final Anim.Tracker anim = new Anim.Tracker();
    private float fade = 1.0F;
    private final List<ColourScreen.Placed> mixerWidgets = new ArrayList<>();
    private float selectionY = Float.NaN;
    private float shownHue = Float.NaN;
    private float shownSaturation;
    private float shownValue;
    private boolean draggingField;
    private boolean draggingHue;
    private static final int FIELD_PADDING = 3;

    private static Theme theme() {
        return Theme.now();
    }

    private int listTop() {
        return this.layout.listTop();
    }

    private int listBottom() {
        return this.layout.listBottom();
    }

    public ColourScreen(Screen parent) {
        super(Lang.tr("cpg.colours.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String typedHex = this.hexField == null ? null : this.hexField.getValue();
        int listScroll = this.list == null ? 0 : this.list.scroll();
        int listCursor = this.list == null ? -1 : this.list.cursor();
        this.mixerWidgets.clear();
        this.layout = ColourLayout.of(this.width, this.height, this.actions.size());
        if (theme().textured()) {
            this.layout = new ColourLayout(
                this.layout.stacked(),
                this.layout.left(),
                this.layout.total(),
                this.layout.listWidth(),
                this.layout.listHeight(),
                this.layout.resetY(),
                this.layout.resetWidth(),
                this.layout.mixerX(),
                this.layout.viewTop(),
                Math.max(this.layout.viewTop(), this.layout.viewBottom() - 8),
                this.layout.fieldSize()
            );
        }

        this.left = this.layout.left();
        this.listWidth = this.layout.listWidth();
        this.mixerX = this.layout.mixerX();
        this.fieldSize = this.layout.fieldSize();
        this.mixerScroll = Math.clamp(this.mixerScroll, 0, this.layout.maxMixerScroll());
        IconLibrary.reload();
        this.loadSelected();
        this.listGutter = !this.layout.stacked() && this.actions.size() * 14 > this.layout.listHeight() ? 8 : 0;
        this.list = new RowList<>(
            this.left - 4,
            this.listTop(),
            this.listWidth + 8 + this.listGutter,
            this.listBottom() - this.listTop(),
            14,
            this.actions,
            action -> Component.literal(Names.verb(action)),
            this::paintAction,
            action -> {
                this.selected = action;
                this.loadSelected();
                this.refreshHex();
            }
        );
        this.list
            .withSelected(theme().stripesRows() ? action -> action.equals(this.selected) : action -> true)
            .withWheelStep(28)
            .withTooltip(this::actionTooltip)
            .withCursorOn(this.selected)
            .withCursor(listCursor)
            .withScroll(listScroll);
        this.addRenderableWidget(this.list);
        boolean themed = !theme().stripesRows();
        int hexX = themed ? this.mixerX + 3 : this.mixerX;
        this.hexField = new ThemedEditBox(this.font, hexX, 0, themed ? 72 : 78, 18, Lang.tr("cpg.colours.hex"));
        this.hexField.setMaxLength(7);
        this.hexField.setValue(typedHex != null ? typedHex : ActionColours.toHex(this.rgb()));
        if (themed) {
            this.hexField.setBordered(false);
            this.hexField.setTextColor(theme().text);
            this.hexField.centreText();
        }

        this.hexField.setResponder(text -> {
            Integer parsed = ActionColours.parse(text);
            if (parsed != null) {
                this.setRgb(parsed);
                this.store();
            }
        });
        this.addMixer(this.hexField, this.layout.hexOffset());
        this.addMixer(ThemedButton.of(Lang.tr("cpg.colours.reset_one"), button -> {
            ActionColours.restoreDefault(this.selected);
            Config.get().actionIcons.remove(this.selected);
            Config.get().save();
            this.loadSelected();
            this.refreshHex();
        }, this.mixerX + 84, 0, 100, 18), this.layout.hexOffset());
        this.addMixer(
            ThemedButton.of(Component.literal("◀"), button -> this.cycleIcon(-1), this.mixerX + 20 + 4, 0, 16, 18)
                .withNarration(Lang.tr("cpg.colours.icon.previous")),
            this.layout.iconOffset()
        );
        this.addMixer(
            ThemedButton.of(Component.literal("▶"), button -> this.cycleIcon(1), this.mixerX + 20 + 128, 0, 16, 18)
                .withNarration(Lang.tr("cpg.colours.icon.next")),
            this.layout.iconOffset()
        );
        ThemedButton folder = ThemedButton.of(Lang.tr("cpg.colours.icon.folder"), button -> {
            IconLibrary.openFolder();
            IconLibrary.reload();
        }, this.mixerX, 0, 100, 18);
        Path iconFolder = IconLibrary.folder();
        folder.withExplanation(iconFolder == null ? Lang.tr("cpg.colours.icon.folder.tooltip") : Component.literal(iconFolder.toString()));
        this.addMixer(folder, this.layout.iconOffset() + 22);
        this.addMixer(ThemedButton.of(Lang.tr("cpg.colours.icon.rescan"), button -> {
            IconLibrary.reload();
            this.pruneMissingIcons();
        }, this.mixerX + 104, 0, 100, 18), this.layout.iconOffset() + 22);
        ThemedSlider iconSet = new ThemedSlider(
            this.mixerX,
            0,
            204,
            18,
            Config.ICON_SETS.size(),
            Config.ICON_SETS.indexOf(Config.get().iconSet),
            i -> Lang.tr("cpg.colours.icon_set", ConfigScreen.iconSetLabel(Config.ICON_SETS.get(i))),
            i -> {
                Config.get().iconSet = Config.ICON_SETS.get(i);
                Config.get().save();
            }
        );
        iconSet.setTooltip(Draw.tooltip(Lang.tr("cpg.settings.icon_set.tooltip")));
        this.addMixer(iconSet, this.layout.iconOffset() + 44);
        this.addRenderableWidget(ThemedButton.of(Lang.tr("cpg.colours.reset_all"), button -> {
            ActionColours.restoreAllDefaults();
            Config.get().actionIcons.clear();
            Config.get().save();
            this.loadSelected();
            this.refreshHex();
        }, this.left, this.layout.resetY(), this.layout.resetWidth(), 18));
        this.addRenderableWidget(
            ThemedButton.of(Lang.tr("cpg.settings.done"), button -> this.onClose(), this.width / 2 - 100, ColourLayout.footerTop(this.height), 200, 20)
        );
        this.placeMixer();
    }

    private void addMixer(AbstractWidget widget, int offset) {
        this.addWidget(widget);
        this.mixerWidgets.add(new ColourScreen.Placed(widget, offset));
    }

    private void placeMixer() {
        int top = this.layout.viewTop() - this.mixerScroll;
        this.fieldY = top + this.layout.fieldOffset();
        this.hueY = top + this.layout.hueOffset();
        this.presetY = top + this.layout.presetOffset();
        this.hexY = top + this.layout.hexOffset();
        this.iconY = top + this.layout.iconOffset();

        for (ColourScreen.Placed placed : this.mixerWidgets) {
            placed.widget().setY(top + placed.offset());
        }
    }

    private boolean inMixerView(double y) {
        return y >= this.layout.viewTop() && y < this.layout.viewBottom();
    }

    private void scrollMixerTo(int value) {
        this.mixerScroll = Math.clamp(value, 0, this.layout.maxMixerScroll());
        this.placeMixer();
    }

    @Override
    public void setFocused(GuiEventListener listener) {
        super.setFocused(listener);

        for (ColourScreen.Placed placed : this.mixerWidgets) {
            if (placed.widget() == listener) {
                int view = this.layout.viewBottom() - this.layout.viewTop();
                int bottom = placed.offset() + placed.widget().getHeight();
                if (placed.offset() < this.mixerScroll) {
                    this.scrollMixerTo(placed.offset());
                } else if (bottom > this.mixerScroll + view) {
                    this.scrollMixerTo(bottom - view);
                }
            }
        }
    }

    private List<String> iconChoices() {
        List<String> choices = new ArrayList<>();
        choices.add("");
        choices.addAll(IconLibrary.names());
        return choices;
    }

    private String currentIcon() {
        String name = Config.get().actionIcons.get(this.selected);
        return name == null ? "" : name;
    }

    private void cycleIcon(int step) {
        List<String> choices = this.iconChoices();
        int index = Math.max(0, choices.indexOf(this.currentIcon()));
        String next = choices.get(Math.floorMod(index + step, choices.size()));
        if (next.isEmpty()) {
            Config.get().actionIcons.remove(this.selected);
        } else {
            Config.get().actionIcons.put(this.selected, next);
        }

        Config.get().save();
    }

    private void pruneMissingIcons() {
        List<String> available = IconLibrary.names();
        boolean changed = Config.get().actionIcons.values().removeIf(name -> name != null && !available.contains(name));
        if (changed) {
            Config.get().save();
        }
    }

    private int rgb() {
        return hsvToRgb(this.hue, this.saturation, this.value);
    }

    private void setRgb(int rgb) {
        float r = (rgb >> 16 & 0xFF) / 255.0F;
        float g = (rgb >> 8 & 0xFF) / 255.0F;
        float b = (rgb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float delta = max - min;
        if (delta < 1.0E-4F) {
            this.hue = 0.0F;
        } else if (max == r) {
            this.hue = (g - b) / delta % 6.0F / 6.0F;
        } else if (max == g) {
            this.hue = ((b - r) / delta + 2.0F) / 6.0F;
        } else {
            this.hue = ((r - g) / delta + 4.0F) / 6.0F;
        }

        if (this.hue < 0.0F) {
            this.hue++;
        }

        this.saturation = max <= 0.0F ? 0.0F : delta / max;
        this.value = max;
    }

    private static int hsvToRgb(float h, float s, float v) {
        return ActionColours.hsvToRgb(h, s, v);
    }

    private void loadSelected() {
        this.setRgb(ActionColours.of(this.selected, true) & 16777215);
    }

    private void store() {
        ActionColours.set(this.selected, this.rgb());
    }

    private void refreshHex() {
        if (this.hexField != null) {
            this.hexField.setValue(ActionColours.toHex(this.rgb()));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        float fade = Anim.fadeIn(this.openedAt, 180L);
        if (theme().stripesRows()) {
            Draw.classicList(graphics, this.left - 4, this.listTop(), this.left + this.listWidth + 4 + this.listGutter, this.listBottom(), this.list.scroll());
        } else {
            int panelLeft = this.left - 10;
            int panelRight = this.left + this.layout.total() + 10;
            int radius = theme().radius();
            if (theme().textured()) {
                Atlas.panel(graphics, panelLeft, 4, panelRight, this.height - 4);
                Atlas.field(
                    graphics, this.left - 5, this.listTop() - 5, this.listWidth + 10 + this.listGutter, this.listBottom() + 3 - (this.listTop() - 5), false
                );
                this.paintSelection(graphics, fade);
                Draw.scissor(graphics, this.mixerX, this.layout.viewTop(), this.mixerX + 78, this.layout.viewBottom());
                DialogChrome.fieldBacking(graphics, this.mixerX, this.hexY, this.mixerX + 78, this.hexY + 18);
                graphics.disableScissor();
            } else {
                Draw.rounded(graphics, panelLeft - 1, 3, panelRight + 1, this.height - 4 + 1, radius + 1, Anim.fadeAlpha(Theme.now().edge(), fade));
                Draw.rounded(graphics, panelLeft, 4, panelRight, this.height - 4, radius, Anim.fadeAlpha(theme().panel, fade));
                graphics.fill(panelLeft + radius, 4, panelRight - radius, 5, Anim.fadeAlpha(Theme.now().highlight(), fade));
                graphics.fill(panelLeft + 8, this.listTop() - 10, panelRight - 8, this.listTop() - 9, Anim.fadeAlpha(Theme.now().rule(), fade));
                Draw.rounded(
                    graphics,
                    this.left - 5,
                    this.listTop() - 5,
                    this.left + this.listWidth + 5 + this.listGutter,
                    this.listBottom() + 3,
                    radius,
                    Anim.fadeAlpha(Theme.now().well(), fade)
                );
                this.paintSelection(graphics, fade);
                Draw.scissor(graphics, this.mixerX, this.layout.viewTop(), this.mixerX + 78, this.layout.viewBottom());
                Draw.rounded(graphics, this.mixerX, this.hexY, this.mixerX + 78, this.hexY + 18, radius, Anim.fadeAlpha(Theme.now().field(), fade));
                graphics.disableScissor();
            }
        }
    }

    private void paintSelection(GuiGraphicsExtractor graphics, float fade) {
        int selectedIndex = this.actions.indexOf(this.selected);
        if (selectedIndex >= 0) {
            Draw.scissor(graphics, this.left - 4, this.listTop(), this.left + this.listWidth + 4, this.listBottom());
            int targetY = this.listTop() + selectedIndex * 14 - this.list.scroll() - 1;
            this.selectionY = Float.isNaN(this.selectionY) ? targetY : this.anim.of("selection", targetY, 0.05);
            int bandY = Math.round(this.selectionY);
            Draw.rounded(
                graphics, this.left - 3, bandY, this.left + this.listWidth + 3, bandY + 14, theme().radius(), Anim.fadeAlpha(Theme.now().accentSoft(), fade)
            );
            Draw.rounded(graphics, this.left - 3, bandY + 2, this.left - 1, bandY + 14 - 2, 1, Anim.fadeAlpha(theme().buttonActive, fade));
            graphics.disableScissor();
        }
    }

    private int nameRoom() {
        return this.list.rowWidth() - 4 - 16;
    }

    private Component actionTooltip(String action) {
        String name = Names.verb(action);
        return TextFit.line(name, this.nameRoom(), this.font::width).cut() ? Component.literal(name) : null;
    }

    private void paintAction(GuiGraphicsExtractor graphics, String action, int x, int y, int width, int height, boolean hovered) {
        int rowLeft = x + 4;
        if (hovered && !action.equals(this.selected)) {
            float lit = this.anim.of("row" + action, true);
            if (!theme().stripesRows()) {
                Draw.rounded(graphics, x + 1, y - 1, x + width - 1, y + 14 - 1, theme().radius(), Anim.fadeAlpha(theme().rowHover, lit));
            }
        } else {
            this.anim.of("row" + action, false);
        }

        int swatch = Anim.mix(Theme.now().frame(), ActionColours.of(action, true), this.anim.of("swatchFade" + action, 1.0F));
        if (Icons.pack() == Theme.CLASSIC) {
            graphics.fill(x + 1, y + 1, x + 3, y + 14 - 3, swatch);
            Icons.drawAction(graphics, action, Icons.preview(action), rowLeft, y, swatch, 12);
        } else {
            if (theme().iconChip()) {
                Draw.rounded(graphics, rowLeft, y + 1, rowLeft + 10, y + 11, 1, Theme.now().chip());
            }

            Icons.drawAction(graphics, action, Icons.preview(action), rowLeft + 1, y + 2, swatch, 8);
        }

        String name = TextFit.line(Names.verb(action), this.nameRoom(), this.font::width).text();
        graphics.text(this.font, Component.literal(name), rowLeft + 16, y + 1, Anim.fadeAlpha(theme().text, this.fade), Theme.now().shadow());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        Telemetry.guard("ColourScreen.render", () -> this.extractGuarded(graphics, mouseX, mouseY, partialTick));
    }

    private void extractGuarded(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.fade = Anim.fadeIn(this.openedAt, 180L);
        this.placeMixer();
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        this.anim.advance();
        this.advanceMixerMarkers();
        Component tooltip = this.paintTitle(graphics, this.fade, mouseX, mouseY);
        boolean pointerInView = this.inMixerView(mouseY);
        int viewMouseY = pointerInView ? mouseY : -1;
        Draw.scissor(graphics, this.mixerX - 6, this.layout.viewTop(), this.mixerX + 214 + 6, this.layout.viewBottom());

        for (ColourScreen.Placed placed : this.mixerWidgets) {
            placed.widget().extractRenderState(graphics, mouseX, viewMouseY, partialTick);
        }

        Component caption = this.paintCaption(
            graphics, Lang.str("cpg.colours.pick", Names.verb(this.selected)), this.mixerX, this.fieldY - 14, this.fade, mouseX, viewMouseY
        );
        tooltip = caption != null ? caption : tooltip;
        this.renderField(graphics);
        this.renderHue(graphics);
        caption = this.renderPresets(graphics, mouseX, viewMouseY);
        tooltip = caption != null ? caption : tooltip;
        caption = this.renderIconRow(graphics, this.fade, mouseX, viewMouseY);
        tooltip = caption != null ? caption : tooltip;
        graphics.fill(this.mixerX + 190, this.hexY, this.mixerX + 214, this.hexY + 18, Theme.now().frame());
        graphics.fill(this.mixerX + 191, this.hexY + 1, this.mixerX + 213, this.hexY + 17, 0xFF000000 | this.shownRgb());
        graphics.disableScissor();
        this.placeMixerBar();
        this.mixerBar.paint(graphics, this.mixerScroll, mouseX, mouseY);
        if (tooltip != null) {
            Draw.tooltipNow(graphics, this.font, this.font.split(tooltip, 220), mouseX, mouseY);
        }

        Atlas.coverOnTop(graphics);
    }

    private void placeMixerBar() {
        this.mixerBar.place(this.mixerX + 214 + 4, this.layout.viewTop(), this.layout.viewBottom(), this.layout.mixerHeight(), this.layout.maxMixerScroll());
    }

    private Component paintTitle(GuiGraphicsExtractor graphics, float fade, int mouseX, int mouseY) {
        int colour = Anim.fadeAlpha(theme().text, fade);
        String full = this.getTitle().getString();
        int room = this.layout.total();
        TextFit.Line title;
        int textWidth;
        int top;
        int lineHeight;
        if (theme().stripesRows()) {
            title = TextFit.line(full, room, this.font::width);
            Draw.centered(graphics, this.font, Component.literal(title.text()), this.width / 2, 16, colour);
            textWidth = this.font.width(title.text());
            top = 16;
            lineHeight = 9;
        } else {
            float scale = Draw.fixedTitleScale();
            top = theme().textured() ? 12 : 10;
            title = TextFit.line(full, (int)(room / scale), this.font::width);
            textWidth = Draw.scaledWidth(this.font, title.text(), scale);
            Draw.scaledText(graphics, this.font, title.text(), this.width / 2.0F - textWidth / 2.0F, top, colour, scale);
            lineHeight = Draw.scaledHeight(this.font, scale);
        }

        int textLeft = this.width / 2 - textWidth / 2;
        boolean over = mouseX >= textLeft && mouseX < textLeft + textWidth && mouseY >= top && mouseY < top + lineHeight;
        return title.cut() && over ? this.getTitle() : null;
    }

    private Component paintCaption(GuiGraphicsExtractor graphics, String text, int x, int y, float fade, int mouseX, int mouseY) {
        int colour = Anim.fadeAlpha(theme().muted, fade);
        int room = 214;
        boolean hovered = mouseX >= x && mouseX < x + room && mouseY >= y && mouseY < y + 10;
        if (theme().stripesRows()) {
            TextFit.Line line = TextFit.line(text, room, this.font::width);
            graphics.text(this.font, Component.literal(line.text()), x, y, colour, Theme.now().shadow());
            return line.cut() && hovered ? Component.literal(text) : null;
        } else {
            float scale = theme().minorScale();
            TextFit.Line line = TextFit.line(text, (int)(room / scale), this.font::width);
            Draw.scaledText(graphics, this.font, line.text(), x, y + 1, colour, scale);
            return line.cut() && hovered ? Component.literal(text) : null;
        }
    }

    private Component renderIconRow(GuiGraphicsExtractor graphics, float fade, int mouseX, int mouseY) {
        Component tooltip = this.paintCaption(graphics, Lang.str("cpg.colours.icon"), this.mixerX, this.iconY - 10, fade, mouseX, mouseY);
        int radius = theme().radius();
        if (theme().iconChip()) {
            Draw.rounded(graphics, this.mixerX, this.iconY, this.mixerX + 20, this.iconY + 20, radius, Anim.fadeAlpha(Theme.now().chip(), fade));
        }

        if (Icons.pack() == Theme.CLASSIC) {
            graphics.fill(this.mixerX, this.iconY + 2, this.mixerX + 2, this.iconY + 20 - 2, Anim.fadeAlpha(0xFF000000 | this.shownRgb(), fade));
        }

        Icons.drawAction(graphics, this.selected, Icons.preview(this.selected), this.mixerX + 2, this.iconY + 2, 0xFF000000 | this.shownRgb(), 16);
        String name = this.currentIcon();
        List<String> choices = this.iconChoices();
        String label = name.isEmpty() ? Lang.str("cpg.colours.icon.builtin") : name;
        if (choices.size() == 1) {
            label = Lang.str("cpg.colours.icon.none");
        }

        int nameLeft = this.mixerX + 20 + 24;
        int nameRight = this.mixerX + 20 + 124;
        Draw.rounded(graphics, nameLeft, this.iconY, nameRight, this.iconY + 18, radius, Anim.fadeAlpha(Theme.now().field(), fade));
        TextFit.Line shown = TextFit.line(label, nameRight - nameLeft - 8, this.font::width);
        graphics.text(
            this.font,
            Component.literal(shown.text()),
            (nameLeft + nameRight) / 2 - this.font.width(shown.text()) / 2,
            this.iconY + 5,
            Anim.fadeAlpha(name.isEmpty() ? theme().muted : theme().text, fade),
            Theme.now().shadow()
        );
        if (shown.cut() && mouseX >= nameLeft && mouseX < nameRight && mouseY >= this.iconY && mouseY < this.iconY + 18) {
            tooltip = Component.literal(label);
        }

        return tooltip;
    }

    private void advanceMixerMarkers() {
        if (Float.isNaN(this.shownHue)) {
            this.shownHue = this.hue;
            this.shownSaturation = this.saturation;
            this.shownValue = this.value;
            this.anim.set("hue", this.hue);
            this.anim.set("saturation", this.saturation);
            this.anim.set("value", this.value);
        } else {
            float stored = this.anim.peek("hue", this.hue);
            if (Math.abs(this.hue - stored) > 0.5F) {
                this.anim.set("hue", stored + (this.hue > stored ? 1.0F : -1.0F));
            }

            this.shownHue = this.anim.of("hue", this.hue, 0.045);
            if (this.shownHue < 0.0F) {
                this.shownHue++;
            } else if (this.shownHue > 1.0F) {
                this.shownHue--;
            }

            this.shownSaturation = this.anim.of("saturation", this.saturation, 0.045);
            this.shownValue = this.anim.of("value", this.value, 0.045);
        }
    }

    private int shownRgb() {
        return hsvToRgb(this.shownHue, this.shownSaturation, this.shownValue);
    }

    private void renderField(GuiGraphicsExtractor graphics) {
        int step = Math.max(1, this.fieldSize / 48);

        for (int x = 0; x < this.fieldSize; x += step) {
            float s = (float)x / this.fieldSize;
            int top = 0xFF000000 | hsvToRgb(this.shownHue, s, 1.0F);
            int bottom = 0xFF000000 | hsvToRgb(this.shownHue, s, 0.0F);
            graphics.fillGradient(this.mixerX + x, this.fieldY, this.mixerX + x + step, this.fieldY + this.fieldSize, top, bottom);
        }

        int markerX = this.mixerX + Math.round(this.shownSaturation * this.fieldSize);
        int markerY = this.fieldY + Math.round((1.0F - this.shownValue) * this.fieldSize);
        graphics.fill(markerX - 4, markerY - 4, markerX + 5, markerY - 3, -1);
        graphics.fill(markerX - 4, markerY + 4, markerX + 5, markerY + 5, -1);
        graphics.fill(markerX - 4, markerY - 3, markerX - 3, markerY + 4, -1);
        graphics.fill(markerX + 4, markerY - 3, markerX + 5, markerY + 4, -1);
        graphics.fill(markerX - 3, markerY - 3, markerX + 4, markerY + 4, 0xFF000000 | this.shownRgb());
    }

    private void renderHue(GuiGraphicsExtractor graphics) {
        for (int x = 0; x < this.fieldSize; x++) {
            graphics.fill(this.mixerX + x, this.hueY, this.mixerX + x + 1, this.hueY + 12, 0xFF000000 | hsvToRgb((float)x / this.fieldSize, 1.0F, 1.0F));
        }

        int markerX = this.mixerX + Math.round(this.shownHue * this.fieldSize);
        graphics.fill(markerX - 1, this.hueY - 2, markerX + 2, this.hueY + 12 + 2, -1);
        graphics.fill(markerX, this.hueY - 1, markerX + 1, this.hueY + 12 + 1, Theme.now().frame());
    }

    private Component renderPresets(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        Component tooltip = this.paintCaption(graphics, Lang.str("cpg.colours.presets"), this.mixerX, this.presetY - 11, 1.0F, mouseX, mouseY);

        for (int i = 0; i < ActionColours.PRESETS.size(); i++) {
            int x = this.mixerX + i % 8 * 16;
            int y = this.presetY + i / 8 * 16;
            boolean hovered = mouseX >= x && mouseX < x + 14 && mouseY >= y && mouseY < y + 14;
            float lift = this.anim.of("preset" + i, hovered);
            int grow = Math.round(lift);
            graphics.fill(x - 1 - grow, y - 1 - grow, x + 14 + 1 + grow, y + 14 + 1 + grow, Anim.mix(Theme.now().frame(), -1, lift));
            int gap = Theme.now().solid() ? 1 : 0;
            if (gap > 0) {
                graphics.fill(x - grow, y - grow, x + 14 + grow, y + 14 + grow, Theme.now().panel);
            }

            graphics.fill(x - grow + gap, y - grow + gap, x + 14 + grow - gap, y + 14 + grow - gap, 0xFF000000 | ActionColours.PRESETS.get(i));
        }

        return tooltip;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (!AtlasAnim.ready((int)event.x(), (int)event.y())) {
            return true;
        }

        double x = event.x();
        double y = event.y();
        boolean inView = this.inMixerView(y);
        List<AbstractWidget> parked = new ArrayList<>();
        if (!inView) {
            for (ColourScreen.Placed placed : this.mixerWidgets) {
                if (placed.widget().active) {
                    placed.widget().active = false;
                    parked.add(placed.widget());
                }
            }
        }

        boolean handled;
        try {
            handled = super.mouseClicked(event, doubled);
        } finally {
            parked.forEach(widget -> widget.active = true);
        }

        if (handled) {
            return true;
        }

        this.placeMixerBar();
        if (this.mixerBar.handles(x, y)) {
            this.scrollMixerTo(this.mixerBar.press(x, y, this.mixerScroll));
            return true;
        }

        if (!inView) {
            return false;
        }

        if (inside(x, y, this.mixerX, this.fieldY, this.fieldSize, this.fieldSize)) {
            this.draggingField = true;
            this.pickFromField(x, y);
            return true;
        }

        if (inside(x, y, this.mixerX, this.hueY, this.fieldSize, 12)) {
            this.draggingHue = true;
            this.pickFromHue(x);
            return true;
        }

        for (int i = 0; i < ActionColours.PRESETS.size(); i++) {
            int px = this.mixerX + i % 8 * 16;
            int py = this.presetY + i / 8 * 16;
            if (inside(x, y, px, py, 14, 14)) {
                this.setRgb(ActionColours.PRESETS.get(i));
                this.store();
                this.refreshHex();
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!(mouseX >= this.left - 4)
            || !(mouseX <= this.left + this.listWidth + 4 + this.listGutter)
            || this.layout.stacked() && !(mouseY < this.layout.viewTop())) {
            if (this.inMixerView(mouseY) && mouseX >= this.mixerX - 6 && mouseX < this.mixerX + 214 + 10 && this.layout.maxMixerScroll() > 0) {
                this.scrollMixerTo(this.mixerScroll - (int)Math.signum(scrollY) * 14 * 2);
                return true;
            } else {
                return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
            }
        } else {
            if (!this.list.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) {
                this.list.withScroll(this.list.scroll() - (int)Math.signum(scrollY) * 14 * 2);
            }

            return true;
        }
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
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.mixerBar.dragging()) {
            this.scrollMixerTo(this.mixerBar.drag(event.y(), this.mixerScroll));
            return true;
        } else if (this.draggingField) {
            this.pickFromField(event.x(), event.y());
            return true;
        } else if (this.draggingHue) {
            this.pickFromHue(event.x());
            return true;
        } else {
            return super.mouseDragged(event, dragX, dragY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.draggingField = false;
        this.draggingHue = false;
        this.mixerBar.release();
        return super.mouseReleased(event);
    }

    private void pickFromField(double x, double y) {
        this.saturation = clamp((x - this.mixerX) / this.fieldSize);
        this.value = 1.0F - clamp((y - this.fieldY) / this.fieldSize);
        this.store();
        this.refreshHex();
    }

    private void pickFromHue(double x) {
        this.hue = clamp((x - this.mixerX) / this.fieldSize);
        this.store();
        this.refreshHex();
    }

    private static float clamp(double value) {
        return (float)Math.max(0.0, Math.min(1.0, value));
    }

    private static boolean inside(double x, double y, int boxX, int boxY, int w, int h) {
        return x >= boxX && x < boxX + w && y >= boxY && y < boxY + h;
    }

    @Override
    public void onClose() {
        Config.get().save();
        Mc.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Placed(AbstractWidget widget, int offset) {
    }
}
