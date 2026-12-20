package ua.cpg;

import java.util.ArrayList;
import java.util.List;

final class FormLayout {
    static final int LABEL_HEIGHT = 10;
    static final int GAP = 6;
    static final int LINE_HEIGHT = 11;
    static final int EXTRA_HEIGHT = 18;
    static final int PREVIEW_LINES = 2;
    static final int MIN_VALUE = 40;
    static final int FOOTER_SPLIT = 16;

    private FormLayout() {
    }

    static List<Layout.Slot> footer(int left, int width, int count) {
        if (count <= 0) {
            return List.of();
        }

        int gaps = count > 1 ? 16 + 4 * (count - 2) : 0;
        int each = Math.min(200, (width - gaps) / count);
        List<Layout.Slot> slots = new ArrayList<>();
        slots.add(new Layout.Slot(left, each));
        int x = left + width - (count - 1) * each - 4 * Math.max(0, count - 2);

        for (int i = 1; i < count; i++) {
            slots.add(new Layout.Slot(x, each));
            x += each + 4;
        }

        return List.copyOf(slots);
    }

    static FormLayout.RowText row(String label, String value, int room, int iconsWidth, int gap, TextFit.Measure measure) {
        int labelWidth = measure.width(label);
        int valueWidth = measure.width(value);
        if (labelWidth + gap + iconsWidth + valueWidth <= room) {
            return new FormLayout.RowText(label, value, false);
        }

        int valueFloor = Math.min(valueWidth, 40);
        TextFit.Line shownLabel = TextFit.line(label, Math.max(0, room - gap - iconsWidth - valueFloor), measure);
        int valueRoom = room - measure.width(shownLabel.text()) - gap - iconsWidth;
        TextFit.Line shownValue = TextFit.line(value, Math.max(0, valueRoom), measure);
        return new FormLayout.RowText(shownLabel.text(), shownValue.text(), shownLabel.cut() || shownValue.cut());
    }

    static int rowsBottom(int rowsTop, int bodyBottom, int below, int rowHeight) {
        return Math.max(rowsTop + rowHeight, bodyBottom - below - 6);
    }

    record RowText(String label, String value, boolean cut) {
    }
}
