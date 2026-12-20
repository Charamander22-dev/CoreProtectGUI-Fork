package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class AdvancedScreen extends DialogScreen {
    private static final int ROW_HEIGHT = 42;
    private static final int HEADING_HEIGHT = 20;
    private static final int BOX_HEIGHT = 18;
    private static final int MAX_WIDTH = 460;
    private static final int WELL_INSET = 5;
    private static final int MAX_SUGGESTIONS = 6;
    private static final int SUGGESTION_HEIGHT = 12;
    private static final List<String> AGO_WORDINGS = List.of(
        "vor", "hace", "il y a", "temu", "geleden", "fa", "atrás", "há", "önce", "před", "sitten", "siden", "sedan", "前"
    );
    private static final List<String> PAGE_WORDINGS = List.of(
        "Page", "Seite", "Página", "Strona", "Pagina", "Sayfa", "Stránka", "Sida", "Side", "Sivu", "Oldal", "ページ", "页"
    );
    private static final List<String> PREFIX_WORDINGS = List.of("CoreProtect - ", "[CoreProtect] ", "[CO] ", "CoreProtect » ", "[Log] ");
    private static final List<String> KEYWORD_WORDINGS = List.of("coreprotect", "co", "lookup");
    private final List<AdvancedScreen.Item> items = new ArrayList<>();
    private int left;
    private int contentWidth;
    private int listTop;
    private int scroll;
    private float scrollDisplay;
    private long scrollFrameNanos = -1L;
    private final Scrollbar bar = new Scrollbar();
    private final long openedAt = System.currentTimeMillis();
    private final Anim.Tracker anim = new Anim.Tracker();
    private int nextOffset;
    private AdvancedScreen.Field suggesting;
    private List<String> suggestions = List.of();
    private int suggestionIndex;
    private int focusedChild = -1;
    private int pendingFocus = -1;
    private int focusedCursor = -1;
    private GuiEventListener lastFocused;
    private boolean resetArmed;
    private int heldKey = -1;
    private static final int BOX_PADDING = 3;

    private static Theme theme() {
        return Theme.now();
    }

    public AdvancedScreen(Screen parent) {
        super(parent, Lang.str("cpg.advanced.title"), Lang.str("cpg.advanced.hint"), null, 460);
    }

    private int listTop() {
        return this.listTop;
    }

    private int listBottom() {
        return Math.max(this.listTop() + 42, this.layout.bodyBottom() - 3);
    }

    private int contentHeight() {
        return this.nextOffset;
    }

    private int maxScroll() {
        return Math.max(0, this.contentHeight() - (this.listBottom() - this.listTop()));
    }

    private void clampScroll() {
        this.scroll = Math.max(0, Math.min(this.scroll, this.maxScroll()));
    }

    private void placeBar() {
        this.bar.place(this.layout.right() - 6, this.listTop(), this.listBottom(), this.contentHeight(), this.maxScroll());
    }

    @Override
    protected int bodyHeight() {
        return 258;
    }

    @Override
    protected void initBody() {
        this.focusedCursor = this.lastFocused instanceof EditBox box ? box.getCursorPosition() : -1;
        this.items.clear();
        this.nextOffset = 0;
        this.closeSuggestions();
        this.contentWidth = this.layout.contentWidth() - 6 - 6;
        this.left = this.layout.left();
        this.listTop = this.layout.bodyTop() + 5;
        Config config = Config.get();
        this.addHeading("cpg.advanced.group.recognition");
        this.addField(
            "cpg.advanced.status_prefixes",
            () -> joinList(config.statusPrefixes),
            text -> config.statusPrefixes = splitList(text),
            PREFIX_WORDINGS,
            List.of(),
            false
        );
        this.addField(
            "cpg.advanced.header_keyword",
            () -> config.headerKeyword,
            text -> config.headerKeyword = text.isBlank() ? "coreprotect" : text.strip(),
            KEYWORD_WORDINGS,
            List.of(),
            false
        );
        this.addHeading("cpg.advanced.group.wording");
        this.addField(
            "cpg.advanced.ago_words", () -> joinList(config.extraAgoWords), text -> config.extraAgoWords = splitList(text), AGO_WORDINGS, Vocabulary.AGO, false
        );
        this.addField(
            "cpg.advanced.page_words",
            () -> joinList(config.extraPageWords),
            text -> config.extraPageWords = splitList(text),
            PAGE_WORDINGS,
            Vocabulary.PAGE,
            false
        );
        this.addField(
            "cpg.advanced.extra_verbs",
            () -> joinMap(config.extraVerbs),
            text -> config.extraVerbs = splitMap(text),
            Vocabulary.canonicalVerbs(),
            List.of(),
            true
        );
        this.clampScroll();
        this.placeBoxes();
        this.pendingFocus = Minecraft.getInstance().getLastInputType().isKeyboard() ? this.focusedChild : -1;
    }

    @Override
    protected Component headerNotice() {
        return Lang.tr("cpg.advanced.warning");
    }

    @Override
    protected List<Layout.Slot> footerSlots(int count) {
        return FormLayout.footer(this.layout.left(), this.layout.contentWidth(), count);
    }

    @Override
    protected List<DialogScreen.FooterButton> footerButtons() {
        return List.of(
            new DialogScreen.FooterButton(Lang.tr("cpg.settings.done"), this::onClose, false),
            new DialogScreen.FooterButton(this.resetLabel(), this::pressReset, false)
        );
    }

    private Component resetLabel() {
        return Lang.tr(this.resetArmed ? "cpg.advanced.reset.confirm" : "cpg.advanced.reset");
    }

    private void pressReset() {
        if (this.resetArmed) {
            this.resetArmed = false;
            this.reset();
        } else {
            this.resetArmed = true;
            this.footer(1).setMessage(this.resetLabel());
        }
    }

    private void disarmReset() {
        if (this.resetArmed) {
            this.resetArmed = false;
            this.footer(1).setMessage(this.resetLabel());
        }
    }

    private void reset() {
        Config config = Config.get();
        Config fresh = new Config();
        config.statusPrefixes = fresh.statusPrefixes;
        config.headerKeyword = fresh.headerKeyword;
        config.extraAgoWords = fresh.extraAgoWords;
        config.extraPageWords = fresh.extraPageWords;
        config.extraVerbs = fresh.extraVerbs;
        config.save();
        this.rebuildWidgets();
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        super.setFocused(focused);
        if (focused != null) {
            this.lastFocused = focused;
            this.focusedChild = this.children().indexOf(focused);

            for (AdvancedScreen.Field field : this.fields()) {
                if (field.box() == focused) {
                    this.reveal(field);
                }
            }
        }
    }

    private void reveal(AdvancedScreen.Field field) {
        int boxTop = field.offset() + 14;
        int room = this.listBottom() - this.listTop();
        if (boxTop < this.scroll) {
            this.scroll = field.offset();
        } else if (boxTop + 18 > this.scroll + room) {
            this.scroll = boxTop + 18 - room;
        }

        this.clampScroll();
        this.scrollDisplay = this.scroll;
        this.placeBoxes();
    }

    private void addHeading(String key) {
        this.items.add(new AdvancedScreen.Heading(key, this.nextOffset));
        this.nextOffset += 20;
    }

    private void addField(String key, Supplier<String> getter, Consumer<String> setter, List<String> candidates, List<String> known, boolean pairs) {
        boolean themed = !theme().stripesRows();
        int boxX = themed ? this.left + 3 : this.left;
        int boxWidth = themed ? this.contentWidth - 6 : this.contentWidth;
        ThemedEditBox box = new ThemedEditBox(this.font, boxX, 0, boxWidth, 18, Lang.tr(key));
        box.setMaxLength(512);
        box.setValue(getter.get());
        if (themed) {
            box.setBordered(false);
            box.setTextColor(theme().text);
            box.centreText();
        }

        box.setResponder(text -> {
            setter.accept(text);
            Config.get().save();
            this.refreshSuggestions();
        });
        this.addRenderableWidget(box);
        this.items.add(new AdvancedScreen.Field(key, this.nextOffset, box, candidates, known, pairs));
        this.nextOffset += 42;
    }

    private List<AdvancedScreen.Field> fields() {
        List<AdvancedScreen.Field> found = new ArrayList<>();

        for (AdvancedScreen.Item item : this.items) {
            if (item instanceof AdvancedScreen.Field field) {
                found.add(field);
            }
        }

        return found;
    }

    private void refreshSuggestions() {
        AdvancedScreen.Field focused = this.focusedField();
        if (focused == null) {
            this.closeSuggestions();
        } else {
            String text = focused.box().getValue();
            Suggestions.Token token = Suggestions.tokenAt(text, focused.box().getCursorPosition());
            String typed = token.trimmed();
            if (focused.pairs()) {
                String value = Suggestions.valuePart(typed);
                if (value == null) {
                    this.closeSuggestions();
                    return;
                }

                typed = value;
            }

            List<String> found = Suggestions.matching(focused.candidates(), typed, focused.pairs() ? "" : text, focused.known());
            if (!found.isEmpty() && (found.size() != 1 || !found.get(0).strip().equalsIgnoreCase(typed.strip()) || typed.isBlank())) {
                List<String> shown = found.size() > 6 ? List.copyOf(found.subList(0, 6)) : List.copyOf(found);
                if (this.suggesting != focused || !shown.equals(this.suggestions)) {
                    this.suggestionIndex = 0;
                }

                this.suggesting = focused;
                this.suggestions = shown;
            } else {
                this.closeSuggestions();
            }
        }
    }

    private AdvancedScreen.Field focusedField() {
        for (AdvancedScreen.Field field : this.fields()) {
            if (field.box().isFocused() && field.box().visible) {
                return field;
            }
        }

        return null;
    }

    private void closeSuggestions() {
        this.suggesting = null;
        this.suggestions = List.of();
        this.suggestionIndex = 0;
    }

    private void accept(int index) {
        if (this.suggesting != null && index >= 0 && index < this.suggestions.size()) {
            EditBox box = this.suggesting.box();
            String text = box.getValue();
            Suggestions.Token token = Suggestions.tokenAt(text, box.getCursorPosition());
            String choice = this.suggestions.get(index);
            Suggestions.Result result = this.suggesting.pairs() ? Suggestions.applyToValue(text, token, choice) : Suggestions.apply(text, token, choice);
            box.setValue(result.text());
            box.setCursorPosition(result.caret());
            box.setHighlightPos(result.caret());
            this.closeSuggestions();
        }
    }

    private int suggestionsTop() {
        if (this.suggesting == null) {
            return 0;
        }

        int below = this.suggesting.box().getY() + 18 + 1;
        return below + this.suggestionsHeight() + 9 + 4 <= this.layout.footerY() - 4 ? below : this.suggesting.box().getY() - this.suggestionsHeight() - 1;
    }

    private boolean suggestionsFlipped() {
        return this.suggesting != null && this.suggestionsTop() < this.suggesting.box().getY();
    }

    private int suggestionsHeight() {
        return this.suggestions.size() * 12 + 2;
    }

    private int hoveredSuggestion(double mouseX, double mouseY) {
        if (this.suggesting != null && !this.suggestions.isEmpty()) {
            int top = this.suggestionsTop();
            return !(mouseX < this.left)
                    && !(mouseX >= this.left + this.contentWidth)
                    && !(mouseY < top + 1)
                    && !(mouseY >= top + this.suggestionsHeight() - 1)
                ? Math.min(this.suggestions.size() - 1, (int)(mouseY - top - 1.0) / 12)
                : -1;
        } else {
            return -1;
        }
    }

    private void advanceScrollAnimation() {
        long now = System.nanoTime();
        this.scrollDisplay = this.scrollFrameNanos < 0L ? this.scroll : Anim.approach(this.scrollDisplay, this.scroll, now - this.scrollFrameNanos);
        this.scrollFrameNanos = now;
    }

    private void placeBoxes() {
        int scrollShown = Math.round(this.scrollDisplay);

        for (AdvancedScreen.Field field : this.fields()) {
            int y = this.listTop() + field.offset() - scrollShown + 14;
            boolean visible = y >= this.listTop() - 2 && y + 18 <= this.listBottom() + 2;
            EditBox box = field.box();
            box.setY(y);
            box.visible = visible;
            box.active = visible;
            if (!visible && this.suggesting == field) {
                this.closeSuggestions();
            }
        }
    }

    private static String joinList(List<String> values) {
        return values == null ? "" : String.join(", ", values);
    }

    private static List<String> splitList(String text) {
        List<String> values = new ArrayList<>();

        for (String piece : text.split(",")) {
            String value = piece.replaceAll("^\\s+|\\s+$", " ");
            if (!value.isBlank()) {
                values.add(value.strip().isEmpty() ? value : trimEdges(piece));
            }
        }

        return values;
    }

    private static String trimEdges(String piece) {
        String value = piece;

        while (value.startsWith(" ")) {
            value = value.substring(1);
        }

        return value;
    }

    private static String joinMap(Map<String, String> values) {
        if (values != null && !values.isEmpty()) {
            List<String> pairs = new ArrayList<>();
            values.forEach((from, to) -> pairs.add(from + "=" + to));
            return String.join(", ", pairs);
        } else {
            return "";
        }
    }

    private static Map<String, String> splitMap(String text) {
        Map<String, String> values = new LinkedHashMap<>();

        for (String piece : text.split(",")) {
            int equals = piece.indexOf(61);
            if (equals > 0) {
                String from = piece.substring(0, equals).strip().toLowerCase(Locale.ROOT);
                String to = piece.substring(equals + 1).strip();
                if (!from.isEmpty() && !to.isEmpty()) {
                    values.put(from, to);
                }
            }
        }

        return values;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        this.clampScroll();
        if (!theme().stripesRows() && !theme().textured()) {
            float fade = Anim.fadeIn(this.openedAt, 180L);
            Draw.rounded(
                graphics,
                this.layout.panelLeft() + 4,
                this.listTop() - 5,
                this.layout.panelRight() - 4,
                this.listBottom() + 3,
                theme().radius(),
                Anim.fadeAlpha(Theme.now().well(), fade)
            );
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (this.pendingFocus >= 0 && this.pendingFocus < this.children().size()) {
            GuiEventListener target = this.children().get(this.pendingFocus);
            this.setFocused(target);
            if (target instanceof EditBox box && this.focusedCursor >= 0) {
                box.setCursorPosition(Math.min(this.focusedCursor, box.getValue().length()));
                box.setHighlightPos(box.getCursorPosition());
            }
        }

        this.pendingFocus = -1;
        this.clampScroll();
        this.advanceScrollAnimation();
        this.anim.advance();
        this.placeBoxes();
        this.paintSlots(graphics, mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void paintSlots(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        float fade = Anim.fadeIn(this.openedAt, 180L);
        Draw.scissor(graphics, this.left - 6, this.listTop(), this.left + this.contentWidth + 6, this.listBottom());
        int scrollShown = Math.round(this.scrollDisplay);

        for (AdvancedScreen.Field field : this.fields()) {
            int y = this.listTop() + field.offset() - scrollShown;
            boolean shown = y + field.height() >= this.listTop() && y <= this.listBottom();
            float lit = this.anim.of(field.key(), shown && (this.rowHovered(y, mouseX, mouseY) || field.box().isFocused()));
            if (shown) {
                this.paintField(graphics, field, y, lit, fade);
            }
        }

        graphics.disableScissor();
    }

    private boolean rowHovered(int y, int mouseX, int mouseY) {
        return mouseX >= this.left && mouseX < this.left + this.contentWidth && mouseY >= y && mouseY < y + 42;
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        float fade = Anim.fadeIn(this.openedAt, 180L);
        Draw.scissor(graphics, this.left - 6, this.listTop(), this.left + this.contentWidth + 6, this.listBottom());
        Component hoveredTooltip = null;
        int scrollShown = Math.round(this.scrollDisplay);

        for (AdvancedScreen.Item item : this.items) {
            int y = this.listTop() + item.offset() - scrollShown;
            if (y + item.height() >= this.listTop() && y <= this.listBottom()) {
                if (item instanceof AdvancedScreen.Heading heading) {
                    this.paintGroupHeading(graphics, heading, y, fade, mouseX, mouseY);
                } else {
                    AdvancedScreen.Field field = (AdvancedScreen.Field)item;
                    boolean hovered = this.rowHovered(y, mouseX, mouseY);
                    TextFit.Line caption = TextFit.line(Lang.str(field.key()), this.contentWidth - this.captionInset(), this.font::width);
                    if (hovered) {
                        hoveredTooltip = caption.cut()
                            ? Lang.tr(field.key()).copy().append("\n").append(Lang.tr(field.key() + ".tooltip"))
                            : Lang.tr(field.key() + ".tooltip");
                    }

                    float lit = this.anim.peek(field.key(), 0.0F);
                    graphics.text(
                        this.font, caption.text(), this.left + this.captionInset(), y + 3, Anim.mix(theme().text, theme().textLit(), lit), Theme.now().shadow()
                    );
                }
            }
        }

        graphics.disableScissor();
        this.placeBar();
        this.bar.paint(graphics, scrollShown, mouseX, mouseY);
        this.renderSuggestions(graphics, mouseX, mouseY);
        if (hoveredTooltip != null && this.suggesting == null) {
            Draw.tooltipNow(graphics, this.font, hoveredTooltip, mouseX, mouseY);
        }
    }

    private int captionInset() {
        return theme().stripesRows() ? 0 : 4;
    }

    private void paintGroupHeading(GuiGraphicsExtractor graphics, AdvancedScreen.Heading heading, int y, float fade, int mouseX, int mouseY) {
        int colour = Anim.fadeAlpha(theme().muted, fade);
        boolean pointed = mouseX >= this.left && mouseX < this.left + this.contentWidth && mouseY >= y && mouseY < y + 20;
        if (theme().stripesRows()) {
            TextFit.Line fitted = TextFit.line(Lang.str(heading.key()), this.contentWidth, this.font::width);
            graphics.text(this.font, Component.literal(fitted.text()), this.left, y + 8, colour, Theme.now().shadow());
            if (fitted.cut() && pointed) {
                Draw.tooltipNow(graphics, this.font, this.font.split(Lang.tr(heading.key()), 220), mouseX, mouseY);
            }
        } else {
            float scale = theme().minorScale();
            TextFit.Line fitted = TextFit.line(Lang.str(heading.key()), (int)((this.contentWidth - this.captionInset() - 16) / scale), this.font::width);
            String label = fitted.text();
            if (fitted.cut() && pointed) {
                Draw.tooltipNow(graphics, this.font, this.font.split(Lang.tr(heading.key()), 220), mouseX, mouseY);
            }

            Draw.scaledText(graphics, this.font, label, this.left + this.captionInset(), y + 9, colour, scale);
            int ruleX = this.left + this.captionInset() + Draw.scaledWidth(this.font, label, scale) + 6;
            graphics.fill(ruleX, y + 12, this.left + this.contentWidth - 2, y + 13, Anim.fadeAlpha(Theme.now().rule(), fade));
        }
    }

    private void paintField(GuiGraphicsExtractor graphics, AdvancedScreen.Field field, int y, float lit, float fade) {
        if (!theme().stripesRows()) {
            int radius = theme().radius();
            Draw.rounded(
                graphics,
                this.left - 4,
                y,
                this.left + this.contentWidth + 4,
                y + 42 - 4,
                radius,
                Anim.fadeAlpha(Anim.mix(theme().rowAlt, theme().rowHover, lit), fade)
            );
            int boxY = field.box().getY();
            Draw.rounded(graphics, this.left, boxY, this.left + this.contentWidth, boxY + 18, radius, Anim.fadeAlpha(Theme.now().field(), fade));
            if (field.box().isFocused()) {
                graphics.fill(this.left + radius, boxY + 18 - 1, this.left + this.contentWidth - radius, boxY + 18, Anim.fadeAlpha(theme().buttonActive, fade));
            }
        }
    }

    private void renderSuggestions(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (this.suggesting != null && !this.suggestions.isEmpty()) {
            int top = this.suggestionsTop();
            int radius = theme().radius();
            int hovered = this.hoveredSuggestion(mouseX, mouseY);
            boolean classic = theme().stripesRows();
            if (classic) {
                Draw.vanillaPopup(graphics, this.left, top, this.contentWidth, this.suggestionsHeight());
            } else {
                Draw.rounded(
                    graphics, this.left - 1, top - 1, this.left + this.contentWidth + 1, top + this.suggestionsHeight() + 1, radius + 1, Theme.now().shade()
                );
                Draw.rounded(graphics, this.left, top, this.left + this.contentWidth, top + this.suggestionsHeight(), radius, theme().surfaceRaised());
            }

            for (int i = 0; i < this.suggestions.size(); i++) {
                int rowY = top + 1 + i * 12;
                boolean picked = i == this.suggestionIndex || i == hovered;
                if (picked && !classic) {
                    Draw.rounded(graphics, this.left + 1, rowY, this.left + this.contentWidth - 1, rowY + 12, radius, Theme.now().hover());
                }

                TextFit.Line shown = TextFit.line(this.suggestions.get(i), this.contentWidth - 10, this.font::width);
                graphics.text(this.font, shown.text(), this.left + 5, rowY + 2, picked ? theme().text : theme().muted, Theme.now().shadow());
                if (shown.cut() && i == hovered) {
                    Draw.tooltipNow(graphics, this.font, this.font.split(Component.literal(this.suggestions.get(i)), 220), mouseX, mouseY);
                }
            }

            String hint = Lang.str("cpg.advanced.suggest.hint");
            TextFit.Line hintShown = TextFit.line(hint, this.contentWidth - 10, this.font::width);
            int clear = classic ? 5 : 2;
            int hintY = this.suggestionsFlipped() ? top - 9 - clear : top + this.suggestionsHeight() + clear;
            graphics.text(this.font, hintShown.text(), this.left + 5, hintY, theme().muted, Theme.now().shadow());
            if (hintShown.cut() && mouseX >= this.left && mouseX < this.left + this.contentWidth && mouseY >= hintY && mouseY < hintY + 9) {
                Draw.tooltipNow(graphics, this.font, this.font.split(Component.literal(hint), 220), mouseX, mouseY);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (unwritten(event)) {
            return true;
        }

        if (ThemedButton.dropsDoubleClick(doubled, this.resetArmed)) {
            return true;
        }

        if (!this.footer(1).isMouseOver(event.x(), event.y())) {
            this.disarmReset();
        }

        this.placeBar();
        if (this.bar.handles(event.x(), event.y())) {
            this.closeSuggestions();
            this.scroll = this.bar.press(event.x(), event.y(), this.scroll);
            this.placeBoxes();
            return true;
        } else {
            int picked = this.hoveredSuggestion(event.x(), event.y());
            if (picked >= 0) {
                this.accept(picked);
                return true;
            } else {
                boolean handled = super.mouseClicked(event, doubled);
                this.refreshSuggestions();
                return handled;
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.unwritten(event)) {
            return true;
        }

        if (event.isSelection() && this.getFocused() == this.footer(1)) {
            if (event.key() == this.heldKey) {
                return true;
            }

            this.heldKey = event.key();
        } else {
            this.disarmReset();
        }

        if (this.suggesting != null && !this.suggestions.isEmpty()) {
            switch (event.key()) {
                case 41:
                    this.closeSuggestions();
                    return true;
                case 43:
                    this.accept(this.suggestionIndex);
                    return true;
                case 81:
                    this.suggestionIndex = (this.suggestionIndex + 1) % this.suggestions.size();
                    return true;
                case 82:
                    this.suggestionIndex = (this.suggestionIndex + this.suggestions.size() - 1) % this.suggestions.size();
                    return true;
                default:
                    if (event.isConfirmation()) {
                        this.accept(this.suggestionIndex);
                        return true;
                    }
            }
        }

        AdvancedScreen.Field focused = this.focusedField();
        if (focused != null && event.key() == 43) {
            List<AdvancedScreen.Field> all = this.fields();
            int next = all.indexOf(focused) + (event.hasShiftDown() ? -1 : 1);
            if (next >= 0 && next < all.size()) {
                this.setFocused(all.get(next).box());
                this.refreshSuggestions();
                return true;
            }
        }

        boolean handled = super.keyPressed(event);
        this.refreshSuggestions();
        return handled;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (this.getFocused() != this.footer(1)) {
            this.disarmReset();
        }

        boolean handled = super.charTyped(event);
        this.refreshSuggestions();
        return handled;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldKey) {
            this.heldKey = -1;
        }

        return super.keyReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= this.listTop() && mouseY < this.listBottom()) {
            this.closeSuggestions();
            this.scroll -= (int)(scrollY * 42.0 / 2.0);
            this.clampScroll();
            this.placeBoxes();
            return true;
        } else {
            return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        this.placeBar();
        if (this.bar.dragging()) {
            this.scroll = this.bar.drag(event.y(), this.scroll);
            this.placeBoxes();
            return true;
        } else {
            return super.mouseDragged(event, dragX, dragY);
        }
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.bar.release();
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        Config.get().save();
        Mc.setScreen(this.parent);
    }

    private record Field(String key, int offset, EditBox box, List<String> candidates, List<String> known, boolean pairs) implements AdvancedScreen.Item {
        @Override
        public int height() {
            return 42;
        }
    }

    private record Heading(String key, int offset) implements AdvancedScreen.Item {
        @Override
        public int height() {
            return 20;
        }
    }

    private sealed interface Item permits AdvancedScreen.Heading, AdvancedScreen.Field {
        int offset();

        int height();
    }
}
