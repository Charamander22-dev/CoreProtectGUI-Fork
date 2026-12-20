package ua.cpg;

import java.util.ArrayList;
import java.util.List;

public record DialogLayout(
    int left,
    int contentWidth,
    int panelTop,
    int panelBottom,
    String title,
    List<String> subtitle,
    boolean headerCut,
    int titleY,
    int subtitleY,
    int dividerY,
    int bodyTop,
    int bodyBottom,
    int footerY,
    List<String> notice,
    int noticeY
) {
    public static final int SCREEN_MARGIN = 10;
    public static final int PANEL_PADDING = 10;
    public static final int PANEL_TOP = 2;
    public static final float TITLE_SCALE = 1.45F;
    public static final int SUBTITLE_LINES = 2;
    public static final int CLOSE_SIZE = 18;
    public static final int CLOSE_MARGIN = 6;
    public static final int FOOTER_HEIGHT = 20;
    public static final int FOOTER_MARGIN = 6;
    public static final int FOOTER_BUTTON_MAX = 200;
    public static final int GAP = 4;
    private static final int TITLE_TOP = 10;
    private static final int HEADER_GAP = 6;
    private static final int DIVIDER_GAP = 4;
    private static final int NOTICE_GAP = 4;
    private static final int BODY_GAP = 10;
    private static final int FOOTER_GAP = 6;

    public static DialogLayout of(
        int screenWidth, int screenHeight, int maxWidth, String title, String subtitle, TextFit.Measure measure, int lineHeight, float subtitleScale
    ) {
        return of(screenWidth, screenHeight, maxWidth, title, subtitle, null, measure, lineHeight, subtitleScale);
    }

    public static DialogLayout of(
        int screenWidth,
        int screenHeight,
        int maxWidth,
        String title,
        String subtitle,
        String notice,
        TextFit.Measure measure,
        int lineHeight,
        float subtitleScale
    ) {
        int contentWidth = Math.max(0, Math.min(screenWidth - 20, maxWidth));
        int left = (screenWidth - contentWidth) / 2;
        int panelTop = 2;
        int panelBottom = screenHeight - 2;
        int titleRoom = Math.max(0, contentWidth - 48);
        TextFit.Line titleLine = TextFit.line(title == null ? "" : title, (int)(titleRoom / 1.45F), measure);
        List<String> subtitleLines = List.of();
        boolean subtitleCut = false;
        if (subtitle != null && !subtitle.isEmpty()) {
            TextFit.Lines wrapped = TextFit.wrap(subtitle, (int)(contentWidth / subtitleScale), 2, measure);
            subtitleLines = wrapped.lines();
            subtitleCut = wrapped.cut();
        }

        int titleY = panelTop + 10;
        int titleHeight = Math.round(lineHeight * 1.45F);
        int subtitleY = titleY + titleHeight + 6;
        int subtitleLineHeight = Math.round(lineHeight * subtitleScale) + 1;
        int headerEnd = subtitleLines.isEmpty() ? titleY + titleHeight : subtitleY + subtitleLines.size() * subtitleLineHeight - 1;
        List<String> noticeLines = List.of();
        boolean noticeCut = false;
        int noticeY = headerEnd + 4;
        if (notice != null && !notice.isEmpty()) {
            TextFit.Lines wrapped = TextFit.wrap(notice, (int)(contentWidth / subtitleScale), 2, measure);
            noticeLines = wrapped.lines();
            noticeCut = wrapped.cut();
            headerEnd = noticeY + noticeLines.size() * subtitleLineHeight - 1;
        }

        int dividerY = headerEnd + 4;
        int bodyTop = dividerY + 10;
        int footerY = screenHeight - 6 - 20;
        int bodyBottom = Math.max(bodyTop, footerY - 6);
        return new DialogLayout(
            left,
            contentWidth,
            panelTop,
            panelBottom,
            titleLine.text(),
            subtitleLines,
            titleLine.cut() || subtitleCut || noticeCut,
            titleY,
            subtitleY,
            dividerY,
            bodyTop,
            bodyBottom,
            footerY,
            noticeLines,
            noticeY
        );
    }

    public DialogLayout fitBody(int bodyHeight) {
        int spare = this.bodyBottom - this.bodyTop - bodyHeight;
        if (bodyHeight >= 0 && spare > 0) {
            int down = spare / 2;
            int up = spare - down;
            return new DialogLayout(
                this.left,
                this.contentWidth,
                this.panelTop + down,
                this.panelBottom - up,
                this.title,
                this.subtitle,
                this.headerCut,
                this.titleY + down,
                this.subtitleY + down,
                this.dividerY + down,
                this.bodyTop + down,
                this.bodyBottom - up,
                this.footerY - up,
                this.notice,
                this.noticeY + down
            );
        } else {
            return this;
        }
    }

    public DialogLayout liftBody(int px) {
        return new DialogLayout(
            this.left,
            this.contentWidth,
            this.panelTop,
            this.panelBottom,
            this.title,
            this.subtitle,
            this.headerCut,
            this.titleY,
            this.subtitleY,
            this.dividerY,
            this.bodyTop,
            Math.max(this.bodyTop, this.bodyBottom - px),
            this.footerY,
            this.notice,
            this.noticeY
        );
    }

    public int right() {
        return this.left + this.contentWidth;
    }

    public int panelLeft() {
        return this.left - 10;
    }

    public int panelRight() {
        return this.right() + 10;
    }

    public int closeX() {
        return this.right() - 18 - 6;
    }

    public List<Layout.Slot> footer(int count) {
        if (count <= 0) {
            return List.of();
        }

        int each = Math.min(200, (this.contentWidth - 4 * (count - 1)) / count);
        int total = each * count + 4 * (count - 1);
        int x = this.left + (this.contentWidth - total) / 2;
        ArrayList<Layout.Slot> slots = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            slots.add(new Layout.Slot(x, each));
            x += each + 4;
        }

        return List.copyOf(slots);
    }
}
