package ua.cpg;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

final class Rebuild {
    private final Map<String, Object> widgets = new HashMap<>();
    private String focused;

    void begin() {
        this.widgets.clear();
    }

    <W> W keep(String name, W widget) {
        this.widgets.put(name, widget);
        return widget;
    }

    void focusChanged(Object widget) {
        if (widget != null) {
            this.focused = null;

            for (Entry<String, Object> e : this.widgets.entrySet()) {
                if (e.getValue() == widget) {
                    this.focused = e.getKey();
                    return;
                }
            }
        }
    }

    boolean focusIs(String name) {
        return name.equals(this.focused);
    }

    void focusNext(String name) {
        this.focused = name;
    }

    Object target(String fallback, boolean keyboard) {
        Object again = keyboard && this.focused != null ? this.widgets.get(this.focused) : null;
        return again != null ? again : this.widgets.get(fallback);
    }

    static ThemedEditBox searchBox(ThemedEditBox kept, Font font, int x, int y, int width, int height, String value, Consumer<String> responder) {
        if (kept != null) {
            kept.setPosition(x, y);
            kept.setWidth(width);
            kept.setCursorPosition(kept.getCursorPosition());
            return kept;
        }

        ThemedEditBox box = new ThemedEditBox(font, x, y, width, height, Lang.tr("cpg.commands.search"));
        box.setMaxLength(64);
        box.setHint(Component.literal(Lang.str("cpg.commands.search.hint")));
        Theme t = Theme.now();
        boolean themed = !t.stripesRows();
        box.setBordered(!themed);
        if (themed) {
            box.setTextColor(t.text);
            box.centreText();
        }

        box.setValue(value);
        box.setResponder(responder);
        return box;
    }

    static void caret(EditBox from, EditBox to) {
        if (from != null && Objects.equals(from.getValue(), to.getValue())) {
            int cursor = from.getCursorPosition();
            int anchor = anchor(from.getValue(), cursor, from.getHighlighted());
            to.setCursorPosition(cursor);
            to.setHighlightPos(anchor);
        }
    }

    static int anchor(String value, int cursor, String highlighted) {
        int length = highlighted == null ? 0 : highlighted.length();
        if (length == 0) {
            return cursor;
        } else if (cursor - length >= 0 && value.startsWith(highlighted, cursor - length)) {
            return cursor - length;
        } else {
            return cursor + length <= value.length() && value.startsWith(highlighted, cursor) ? cursor + length : cursor;
        }
    }

    static void cursor(RowList<?> list, int cursor) {
        for (int i = cursor; i >= 0 && list.cursor() < 0; i--) {
            list.withCursor(i);
        }
    }

    static void cursorOnFocus(Object focused) {
        if (focused instanceof RowList<?> list && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            list.withCursorOnFirst();
        }
    }
}
