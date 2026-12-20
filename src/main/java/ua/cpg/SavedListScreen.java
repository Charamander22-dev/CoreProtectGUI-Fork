package ua.cpg;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

abstract class SavedListScreen<T> extends DialogScreen {
    private static final int SAVE_HEIGHT = 18;
    private static final int DELETE_WIDTH = 16;
    private static final int NAME_LENGTH = 32;
    private static final int HEADER_HEIGHT = 14;
    private final int rowHeight;
    private final String noneKey;
    private final String nameKey;
    private final String deleteKey;
    private final String deleteConfirmKey;
    private final Rebuild rebuild = new Rebuild();
    private List<SavedListScreen.Entry<T>> entries = List.of();
    private RowList<SavedListScreen.Entry<T>> list;
    private ThemedEditBox nameBox;
    private String typedName = "";
    private String armedDelete;
    private int heldKey = -1;

    protected SavedListScreen(Screen parent, String titleKey, String summaryKey, int maxWidth, int rowHeight, String keyPrefix) {
        super(parent, Lang.str(titleKey), Lang.str(summaryKey), null, maxWidth);
        this.rowHeight = rowHeight;
        this.noneKey = keyPrefix + ".none";
        this.nameKey = keyPrefix + ".name";
        this.deleteKey = keyPrefix + ".delete";
        this.deleteConfirmKey = keyPrefix + ".delete.confirm";
    }

    protected abstract List<SavedListScreen.Entry<T>> entries();

    protected abstract String nameOf(T var1);

    protected abstract boolean saved(T var1);

    protected abstract void pick(T var1);

    protected abstract void delete(T var1);

    protected abstract void paintItem(GuiGraphicsExtractor var1, T var2, int var3, int var4, int var5, int var6);

    protected abstract Component narrationOf(T var1);

    protected abstract Component tooltipOf(T var1, int var2);

    protected abstract boolean canSave();

    protected abstract Component saveLabel();

    protected abstract Component saveHint();

    protected abstract int saveButtonWidth();

    protected abstract void save(String var1);

    @Override
    protected void initBody() {
        int scroll = this.list == null ? -1 : this.list.scroll();
        int cursor = this.list == null ? -1 : this.list.cursor();
        ThemedEditBox oldBox = this.nameBox;
        this.rebuild.begin();
        this.entries = this.entries();
        int listBottom = this.layout.bodyBottom();
        this.nameBox = null;
        if (this.canSave()) {
            int saveY = this.layout.bodyBottom() - 18;
            int buttonWidth = Math.min(this.saveButtonWidth(), this.layout.contentWidth() / 2);
            int boxWidth = this.layout.contentWidth() - buttonWidth - 4;
            this.nameBox = new ThemedEditBox(this.font, this.layout.left(), saveY, boxWidth, 18, Lang.tr(this.nameKey));
            this.nameBox.setMaxLength(32);
            this.nameBox.setHint(Component.literal(Lang.str(this.nameKey)));
            Theme t = Theme.now();
            boolean themed = !t.stripesRows();
            this.nameBox.setBordered(!themed);
            if (themed) {
                this.nameBox.setTextColor(t.text);
            }

            this.nameBox.withBacking();
            this.nameBox.setValue(this.typedName);
            Rebuild.caret(oldBox, this.nameBox);
            this.nameBox.setResponder(text -> this.typedName = text);
            ThemedButton save = ThemedButton.of(this.saveLabel(), b -> this.saveTyped(), this.layout.left() + boxWidth + 4, saveY, buttonWidth, 18)
                .withExplanation(this.saveHint());
            listBottom = saveY - 4;
            this.list = this.buildList(listBottom);
            this.addRenderableWidget(this.rebuild.keep("list", this.list));
            this.addRenderableWidget(this.rebuild.keep("name", this.nameBox));
            this.addRenderableWidget(this.rebuild.keep("save", save));
        } else {
            this.list = this.buildList(listBottom);
            this.addRenderableWidget(this.rebuild.keep("list", this.list));
        }

        Rebuild.cursor(this.list, cursor);
        if (scroll >= 0) {
            this.list.withScroll(scroll);
        }
    }

    private RowList<SavedListScreen.Entry<T>> buildList(int bottom) {
        return new RowList<>(
                this.layout.left(),
                this.layout.bodyTop(),
                this.layout.contentWidth(),
                Math.max(0, bottom - this.layout.bodyTop()),
                this.rowHeight,
                this.entries,
                this::narration,
                this::paintEntry,
                entry -> {
                    if (entry.item() != null) {
                        this.armedDelete = null;
                        this.pick(entry.item());
                    }
                }
            )
            .withRowHeights(this::heightOf)
            .withPickable(entry -> entry.item() != null);
    }

    @Override
    protected int bodyHeight() {
        int total = this.canSave() ? 22 : 0;

        for (SavedListScreen.Entry<T> entry : this.entries()) {
            total += this.heightOf(entry);
        }

        return total;
    }

    private int heightOf(SavedListScreen.Entry<T> entry) {
        return entry.header() != null ? 14 : this.rowHeight;
    }

    private int indexAt(double mouseX, double mouseY) {
        if (this.list != null
            && !(mouseX < this.list.getX())
            && !(mouseX >= this.list.getX() + this.list.rowWidth())
            && !(mouseY < this.list.getY())
            && !(mouseY >= this.list.getY() + this.list.getHeight())) {
            int y = (int)(mouseY - this.list.getY()) + this.list.scroll();
            int i = 0;
            int bottom = 0;

            while (i < this.entries.size()) {
                bottom += this.heightOf(this.entries.get(i));
                if (y < bottom) {
                    return i;
                }

                i++;
            }

            return -1;
        } else {
            return -1;
        }
    }

    @Override
    protected void setInitialFocus() {
        if (this.rebuild.target("list", Minecraft.getInstance().getLastInputType().isKeyboard()) instanceof GuiEventListener widget) {
            this.setInitialFocus(widget);
        }
    }

    @Override
    public void setFocused(GuiEventListener focused) {
        if (focused == null || this.children().contains(focused)) {
            super.setFocused(focused);
            this.rebuild.focusChanged(focused);
            Rebuild.cursorOnFocus(focused);
        }
    }

    private void saveTyped() {
        String name = this.typedName.strip();
        if (!name.isEmpty() && this.canSave()) {
            this.save(name);
            this.typedName = "";
            this.armedDelete = null;
            this.rebuildWidgets();
        }
    }

    private void pressDelete(T item) {
        if (!this.nameOf(item).equals(this.armedDelete)) {
            this.armedDelete = this.nameOf(item);
        } else {
            this.armedDelete = null;
            this.delete(item);
            this.rebuildWidgets();
        }
    }

    private T deleteAt(double mouseX, double mouseY) {
        T item = this.itemAt(mouseX, mouseY);
        int right = this.list.getX() + this.list.rowWidth();
        return item != null && this.saved(item) && mouseX >= right - 16 ? item : null;
    }

    private T itemAt(double mouseX, double mouseY) {
        int index = this.indexAt(mouseX, mouseY);
        return index >= 0 ? this.entries.get(index).item() : null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (unwritten(event)) {
            return true;
        } else if (ThemedButton.dropsDoubleClick(doubled, this.armedDelete != null)) {
            return true;
        } else {
            T onDelete = this.deleteAt(event.x(), event.y());
            if (onDelete != null) {
                this.pressDelete(onDelete);
                return true;
            } else {
                this.armedDelete = null;
                return super.mouseClicked(event, doubled);
            }
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.unwritten(event)) {
            return true;
        }

        if (event.key() == 76 && this.getFocused() == this.list) {
            int cursor = this.list.cursor();
            T item = cursor >= 0 && cursor < this.entries.size() ? this.entries.get(cursor).item() : null;
            if (item != null && this.saved(item)) {
                if (event.key() == this.heldKey) {
                    return true;
                }

                this.heldKey = event.key();
                this.pressDelete(item);
                return true;
            }
        }

        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == this.heldKey) {
            this.heldKey = -1;
        }

        return super.keyReleased(event);
    }

    private Component narration(SavedListScreen.Entry<T> entry) {
        if (entry.header() != null) {
            return Component.literal(entry.header());
        }

        if (entry.item() == null) {
            return Lang.tr(this.noneKey);
        }

        T item = entry.item();
        if (!this.saved(item)) {
            return this.narrationOf(item);
        }

        boolean armed = this.nameOf(item).equals(this.armedDelete);
        return this.narrationOf(item).copy().append(". ").append(Lang.tr(armed ? "cpg.saved.delete.again" : "cpg.saved.delete.key"));
    }

    private void paintEntry(GuiGraphicsExtractor graphics, SavedListScreen.Entry<T> entry, int x, int y, int width, int height, boolean hovered) {
        Theme t = Theme.now();
        if (entry.header() != null) {
            String text = TextFit.line(entry.header(), width, this.font::width).text();
            graphics.text(this.font, text, x, y + 14 - 9, t.muted, t.shadow());
        } else if (entry.item() == null) {
            String text = TextFit.line(Lang.str(this.noneKey), width - 4, this.font::width).text();
            graphics.text(this.font, text, x + 4, y + (height - 9) / 2, t.muted, t.shadow());
        } else {
            T item = entry.item();
            boolean saved = this.saved(item);
            this.paintItem(graphics, item, x, y, width - (saved ? 16 : 0), height);
            if (saved) {
                boolean armed = this.nameOf(item).equals(this.armedDelete);
                graphics.text(this.font, "×", x + width - 16 + 4, y + (height - 9) / 2, armed ? t.removed : t.muted, t.shadow());
            }
        }
    }

    @Override
    protected void extractBody(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int index = this.indexAt(mouseX, mouseY);
        if (index >= 0) {
            SavedListScreen.Entry<T> entry = this.entries.get(index);
            Component tip;
            if (entry.item() == null) {
                String text = entry.header() != null ? entry.header() : Lang.str(this.noneKey);
                int room = this.list.rowWidth() - (entry.header() != null ? 0 : 4);
                tip = this.font.width(text) > room ? Component.literal(text) : null;
            } else {
                T item = entry.item();
                int room = this.list.rowWidth() - (this.saved(item) ? 16 : 0);
                if (this.deleteAt(mouseX, mouseY) != null) {
                    tip = Lang.tr(this.nameOf(item).equals(this.armedDelete) ? this.deleteConfirmKey : this.deleteKey);
                } else {
                    tip = this.tooltipOf(item, room);
                }
            }

            if (tip != null) {
                Draw.tooltipNow(graphics, this.font, this.font.split(tip, 220), mouseX, mouseY);
            }
        }
    }

    protected record Entry<T>(String header, T item) {
        static <T> SavedListScreen.Entry<T> header(String text) {
            return new SavedListScreen.Entry<>(text, null);
        }

        static <T> SavedListScreen.Entry<T> of(T item) {
            return new SavedListScreen.Entry<>(null, item);
        }

        static <T> SavedListScreen.Entry<T> none() {
            return new SavedListScreen.Entry<>(null, null);
        }
    }
}
