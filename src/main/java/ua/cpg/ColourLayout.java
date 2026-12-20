package ua.cpg;

record ColourLayout(
    boolean stacked, int left, int total, int listWidth, int listHeight, int resetY, int resetWidth, int mixerX, int viewTop, int viewBottom, int fieldSize
) {
    static final int TOP = 40;
    static final int ROW_HEIGHT = 14;
    static final int LIST_WIDTH = 150;
    static final int COLUMN_GAP = 18;
    static final int MIXER_WIDTH = 214;
    static final int BAR_ROOM = 10;
    static final int STACK_BELOW = 402;
    static final int WIDEST = 440;
    static final int BUTTON_HEIGHT = 18;
    static final int DONE_FROM_BOTTOM = 28;
    static final int DONE_HEIGHT = 20;
    static final int FIELD_MIN = 48;
    static final int FIELD_MAX = 96;
    static final int MIXER_FIXED = 172;
    static final int MIN_STACKED_ROWS = 3;

    static ColourLayout of(int width, int height, int actionCount) {
        int viewBottom = footerTop(height) - 4;
        int total = Math.max(0, Math.min(width - 20, 440));
        int left = (width - total) / 2;
        if (total >= 402) {
            int listBottom = Math.max(54, height - 58);
            int viewTop = 42;
            return new ColourLayout(false, left, total, 150, listBottom - 40, height - 52, 150, left + 150 + 18, viewTop, viewBottom, field(height - 216));
        } else {
            int rows = Math.max(1, actionCount);
            int spare = viewBottom - 40 - 18 - 16 - 268;
            int listRows = Math.max(Math.min(3, rows), Math.min(rows, spare / 14));
            int listHeight = listRows * 14;
            int resetY = 40 + listHeight + 6;
            int viewTop = resetY + 18 + 10;
            int mixerX = left + Math.max(0, (total - 214 - 10) / 2);
            return new ColourLayout(
                true,
                left,
                total,
                total,
                listHeight,
                resetY,
                Math.min(150, total),
                mixerX,
                viewTop,
                Math.max(viewTop, viewBottom),
                field(viewBottom - viewTop - 172)
            );
        }
    }

    static int footerTop(int height) {
        return height - 28;
    }

    private static int field(int room) {
        return Math.max(48, Math.min(96, room));
    }

    int listTop() {
        return 40;
    }

    int listBottom() {
        return 40 + this.listHeight;
    }

    int fieldOffset() {
        return 14;
    }

    int hueOffset() {
        return this.fieldOffset() + this.fieldSize + 6;
    }

    int presetOffset() {
        return this.hueOffset() + 24;
    }

    int hexOffset() {
        return this.presetOffset() + 36;
    }

    int iconOffset() {
        return this.hexOffset() + 30;
    }

    int mixerHeight() {
        return 172 + this.fieldSize;
    }

    int maxMixerScroll() {
        return Math.max(0, this.mixerHeight() - (this.viewBottom - this.viewTop));
    }
}
