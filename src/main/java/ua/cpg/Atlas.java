package ua.cpg;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class Atlas {
    public static final int COVER = 8;
    public static final int COVER_TOP = 7;
    public static final int COVER_BOTTOM = 9;
    public static final int SPINE = 4;
    public static final int SLIVER = 22;
    public static final int PAGE_PAD = 10;
    public static final int RIBBON_OUT = 24;
    public static final int RIBBON_HEIGHT = 24;
    public static final int RIBBON_STEP = 26;
    public static final int RIBBON_BUTTON = 28;
    public static final int[] RIBBON_DYES = new int[]{-5098456, -3631572, -11632588, -8763760, -13727094, -12820312};
    private static final Identifier COVER_SPRITE = sprite("cover");
    private static final Identifier PAGE_LEFT = sprite("page_left");
    private static final Identifier PAGE_RIGHT = sprite("page_right");
    private static final Identifier PAGE_SINGLE = sprite("page_single");
    private static final Identifier SPINE_SPRITE = sprite("spine");
    private static final Identifier TAB = sprite("tab");
    private static final Identifier TAB_LEFT = sprite("tab_left");
    private static final Identifier HEADBAND = sprite("headband");
    private static final Identifier COMPASS = sprite("compass");
    private static final Identifier QUILL = sprite("quill");
    private static final Identifier EMBLEM = sprite("emblem");
    private static final int EMBLEM_W = 232;
    private static final int EMBLEM_H = 170;
    private static final int PAPER_VARIANTS = 6;
    private static final Identifier[] PAPER_DETAILS = new Identifier[6];
    private static final Identifier PAPER_DETAIL;
    private static final int PAPER_DETAIL_SIZE = 256;
    private static final int PAPER_DETAIL_HEIGHT = 512;
    private static final Identifier SEAL;
    private static final Identifier ORNAMENT;
    private static final Identifier RULE;
    private static final Identifier SCROLL_THUMB;
    private static final Identifier FIELD;
    private static final Identifier FIELD_FOCUS;
    private static final int LABEL_VARIANTS = 8;
    private static final Identifier[] BUTTON_FOCUSES;
    private static final Identifier[] BUTTON_PRESSEDS;
    private static final Identifier[] BUTTON_DISABLEDS;
    private static final Identifier[] FIELDS;
    private static final Identifier[] FIELD_FOCUSES;
    public static final int INK = -12899814;
    public static final int INK_SOFT = -8757178;
    public static final int CREAM = -924736;
    public static final int DISABLED = -6519196;
    public static final int COMPASS_SIZE = 45;
    private static int[] lastPage;
    private static Object lastPageWindow;
    private static final int DIALOG_HEADER = 42;
    private static int[] lastPanel;
    private static float lastPanelSwing;
    public static final int DONE_ROOM = 22;
    public static final int PAGE_FOOT = 8;
    public static final int PANEL_EDGE = 5;
    public static final int PANEL_TOP_EDGE = 3;
    private static final Atlas.Slice LEAF_COVER;
    private static final Atlas.Slice LEAF_PAGE_LEFT;
    private static final Atlas.Slice LEAF_PAGE_RIGHT;
    private static final Atlas.Slice[] LEAF_DETAILS;
    public static final int RUBRIC = -7460324;
    public static final int RIBBON_COMPACT_BUTTON = 18;
    public static final int RIBBON_COMPACT_HEIGHT = 18;
    public static final int RIBBON_COMPACT_STEP = 20;

    private Atlas() {
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath("coreprotectgui", "atlas/" + name);
    }

    static int paperFor(int page) {
        return Math.floorMod(AtlasAnim.seed(Mc.screen()) + page * 7, 6);
    }

    private static Identifier[] variants(String name) {
        Identifier[] ids = new Identifier[8];

        for (int i = 0; i < 8; i++) {
            ids[i] = sprite(i == 0 ? name : name + "_" + i);
        }

        return ids;
    }

    public static int newWear() {
        return ThreadLocalRandom.current().nextInt(8);
    }

    private static int wear(int x, int y) {
        int h = x * 73856093 ^ y * 19349663 ^ AtlasAnim.seed(Mc.screen()) * 83492791;
        return Math.floorMod(h ^ h >>> 13, 8);
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier id, int x, int y, int w, int h) {
        if (w > 0 && h > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h);
        }
    }

    private static void blit(GuiGraphicsExtractor graphics, Identifier id, int x, int y, int w, int h, int colour) {
        if (w > 0 && h > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, id, x, y, w, h, colour);
        }
    }

    public static int spreadWidth(int contentWidth) {
        return 2 * (contentWidth + 20) + 4 + 16;
    }

    public static int singleWidth(int contentWidth) {
        return contentWidth + 20 + 16 + 22 + 4;
    }

    public static int spreadContent(int outerWidth) {
        return (outerWidth - 4 - 16) / 2 - 20;
    }

    public static Atlas.Book spread(int centreX, int top, int bottom, int contentWidth) {
        int width = spreadWidth(contentWidth);
        int left = centreX - width / 2;
        return new Atlas.Book(left, top, left + width, bottom, left + 8 + contentWidth + 20);
    }

    public static Atlas.Book single(int centreX, int top, int bottom, int contentWidth) {
        int width = singleWidth(contentWidth);
        int left = centreX - width / 2;
        return new Atlas.Book(left, top, left + width, bottom, -1);
    }

    public static void book(GuiGraphicsExtractor graphics, Atlas.Book book, float swing) {
        book(graphics, book, swing, 0, 0);
    }

    public static void book(GuiGraphicsExtractor graphics, Atlas.Book book, float swing, int leftScroll, int rightScroll) {
        if (swing >= 1.0F) {
            book(graphics, book, leftScroll, rightScroll);
        } else {
            int spine = spineCentre(book);
            blit(graphics, COVER_SPRITE, spine - 6, book.top(), book.right() - spine + 6, book.bottom() - book.top());
            int top = book.pageTop();
            int height = book.pageBottom() - top;
            int pageLeft = book.spread() ? book.rightPageLeft() : book.leftPageLeft();
            int pageRight = book.spread() ? book.rightPageRight() : book.leftPageRight();
            blit(graphics, PAGE_RIGHT, pageLeft, top, pageRight - pageLeft, height);
            paperDetail(graphics, pageLeft, top, pageRight, book.pageBottom(), 97, 53, 1);
            blit(graphics, SPINE_SPRITE, pageLeft - 4, top + 1, 4, height - 2);
        }
    }

    public static int spineCentre(Atlas.Book book) {
        return book.spread() ? book.spineX() + 2 : book.leftPageLeft() - 2;
    }

    public static void book(GuiGraphicsExtractor graphics, Atlas.Book book) {
        book(graphics, book, 0, 0);
    }

    public static void book(GuiGraphicsExtractor graphics, Atlas.Book book, int leftScroll, int rightScroll) {
        blit(graphics, COVER_SPRITE, book.left(), book.top(), book.right() - book.left(), book.bottom() - book.top());
        int top = book.pageTop();
        int height = book.pageBottom() - top;
        if (book.spread()) {
            blit(graphics, PAGE_LEFT, book.leftPageLeft(), top, book.leftPageRight() - book.leftPageLeft(), height);
            blit(graphics, PAGE_RIGHT, book.rightPageLeft(), top, book.rightPageRight() - book.rightPageLeft(), height);
            blit(graphics, SPINE_SPRITE, book.spineX(), top + 1, 4, height - 2);
            int knot = book.spineX() + 2 - 6;
            blit(graphics, HEADBAND, knot, book.top() + 1, 12, 6);
            blit(graphics, HEADBAND, knot, book.bottom() - 7, 12, 6);
            paperDetail(graphics, book.leftPageLeft(), top, book.leftPageRight(), book.pageBottom(), 0, leftScroll, 0);
            paperDetail(graphics, book.rightPageLeft(), top, book.rightPageRight(), book.pageBottom(), 97, 53 + rightScroll, 1);
        } else {
            openOnRight(graphics, book.left() + 8, top, book.leftPageRight(), height, book.top(), book.bottom());
        }
    }

    private static void openOnRight(GuiGraphicsExtractor graphics, int x, int top, int right, int height, int coverTop, int coverBottom) {
        blit(graphics, PAGE_LEFT, x, top, 22, height);
        int spine = x + 22;
        blit(graphics, PAGE_RIGHT, spine + 4, top, right - spine - 4, height);
        paperDetail(graphics, spine + 4, top, right, top + height, 151, 29, 1);
        blit(graphics, SPINE_SPRITE, spine, top + 1, 4, height - 2);
        int knot = spine + 2 - 6;
        blit(graphics, HEADBAND, knot, coverTop + 1, 12, 6);
        blit(graphics, HEADBAND, knot, coverBottom - 7, 12, 6);
    }

    private static void paperDetail(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int offsetX, int offsetY) {
        paperDetail(graphics, left, top, right, bottom, offsetX, offsetY, 0);
    }

    static void paperDetail(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom, int offsetX, int offsetY, int page) {
        int x1 = left + 3;
        int y1 = top + 3;
        int x2 = right - 3;
        int y2 = bottom - 6;
        if (x2 > x1 && y2 > y1) {
            int ox = Math.floorMod(offsetX, 256);
            int oy = Math.floorMod(offsetY, 512);
            Draw.scissor(graphics, x1, y1, x2, y2);
            blit(graphics, PAPER_DETAILS[paperFor(page)], x1 - ox, y1 - oy, x2 - x1 + ox, y2 - y1 + oy);
            graphics.disableScissor();
        }
    }

    public static void sheet(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        blit(graphics, PAGE_RIGHT, left, top, right - left, bottom - top);
        paperDetail(graphics, left, top, right, bottom, 211, 71, 2);
        graphics.outline(left, top, right - left, bottom - top, -8757178);
    }

    public static void compass(GuiGraphicsExtractor graphics, int centreX, int centreY) {
        blit(graphics, COMPASS, centreX - 22, centreY - 22, 45, 45);
    }

    public static void panel(GuiGraphicsExtractor graphics, int left, int top, int right, int bottom) {
        bottom -= 22;
        int pageTop = top + 3;
        int pageHeight = bottom - top - 3 - 5 - 1;
        int bookLeft = left - 22 - 4;
        Object window = Mc.screen();
        AtlasAnim.book(window);
        float swing = AtlasAnim.swing(window);
        lastPanel = bookLeft >= 0 && swing < 1.0F ? new int[]{bookLeft + 5 + 22 + 2, top, right, bottom} : null;
        lastPanelSwing = swing;
        if (lastPanel != null) {
            int spine = lastPanel[0];
            blit(graphics, COVER_SPRITE, spine - 6, top, right - spine + 6, bottom - top);
            blit(graphics, PAGE_RIGHT, spine + 2, pageTop, right - 5 - spine - 2, pageHeight);
            paperDetail(graphics, spine + 2, pageTop, right - 5, pageTop + pageHeight, 151, 29, 1);
            lastPage = new int[]{spine + 2, pageTop, right - 5, pageTop + pageHeight, 1};
            lastPageWindow = window;
        } else if (bookLeft >= 0) {
            blit(graphics, COVER_SPRITE, bookLeft, top, right - bookLeft, bottom - top);
            openOnRight(graphics, bookLeft + 5, pageTop, right - 5, pageHeight, top, bottom);
            lastPage = new int[]{bookLeft + 5 + 22 + 4, pageTop, right - 5, pageTop + pageHeight, 1};
            lastPageWindow = window;
        } else {
            blit(graphics, COVER_SPRITE, left, top, right - left, bottom - top);
            blit(graphics, PAGE_SINGLE, left + 5, pageTop, right - left - 10, pageHeight);
            lastPage = new int[]{left + 5, pageTop, right - 5, pageTop + pageHeight, 0};
            lastPageWindow = window;
        }
    }

    private static void writeInPage(GuiGraphicsExtractor graphics) {
        int[] page = lastPage;
        Object window = lastPageWindow;
        lastPage = null;
        if (page != null && window != null && AtlasAnim.on()) {
            int x1 = page[0];
            int y1 = page[1];
            int x2 = page[2];
            int y2 = page[3];
            int from = y1 + 42;
            if (y2 - from >= 8) {
                long duration = 500L + (y2 - from) * 2L;
                float t = AtlasAnim.steady(window, 380L, duration, Config.get().atlasAnimDialogs);
                AtlasAnim.revealWindow = window;
                AtlasAnim.revealAt = System.currentTimeMillis();
                if (t >= 1.0F) {
                    AtlasAnim.revealY = Integer.MAX_VALUE;
                } else {
                    int reveal = from + Math.round((y2 - from) * t);
                    AtlasAnim.revealY = reveal;
                    Draw.scissor(graphics, x1, reveal, x2, y2);
                    if (page[4] == 1) {
                        blit(graphics, PAGE_RIGHT, x1, y1, x2 - x1, y2 - y1);
                        paperDetail(graphics, x1, y1, x2, y2, 151, 29, 1);
                    } else {
                        blit(graphics, PAGE_SINGLE, x1, y1, x2 - x1, y2 - y1);
                    }

                    graphics.disableScissor();
                    if (t > 0.0F) {
                        graphics.fill(x1 + 4, reveal, x2 - 4, reveal + 1, 1077619226);
                        int span = Math.max(1, x2 - x1 - 24);
                        int along = Math.round(t * span * 9.0F) % (2 * span);
                        int qx = x1 + 12 + (along < span ? along : 2 * span - along);
                        quill(graphics, qx, reveal + 1);
                    }
                }
            }
        }
    }

    public static void coverOnTop(GuiGraphicsExtractor graphics) {
        if (!Theme.now().textured()) {
            lastPage = null;
        } else {
            writeInPage(graphics);
            if (lastPanel != null) {
                int spine = lastPanel[0];
                int fullWidth = lastPanel[2] - spine;
                if (lastPanelSwing <= 0.0F) {
                    shutCover(graphics, spine, lastPanel[1], lastPanel[2], lastPanel[3]);
                } else {
                    float alpha = Math.min(1.0F, (1.0F - lastPanelSwing) * 3.0F);
                    leaf(graphics, spine, lastPanel[1], lastPanel[3], fullWidth, lastPanelSwing * Math.PI, true, alpha);
                }

                lastPanel = null;
            }
        }
    }

    private static void shutCover(GuiGraphicsExtractor graphics, int spine, int top, int right, int bottom) {
        blit(graphics, COVER_SPRITE, spine - 6, top, right - spine + 6, bottom - top);
        int w = right - spine;
        int h = bottom - top;
        if (w >= 248 && h >= 186) {
            blit(graphics, EMBLEM, spine + (w - 232) / 2, top + (h - 170) / 2, 232, 170);
        }
    }

    public static void divider(GuiGraphicsExtractor graphics, int left, int right, int y) {
        divider(graphics, left, right, y, 1.0F);
    }

    public static void divider(GuiGraphicsExtractor graphics, int left, int right, int y, float progress) {
        if (!(progress <= 0.0F)) {
            int centre = (left + right) / 2;
            blit(graphics, ORNAMENT, centre - 5, y - 2, 11, 5);
            int reach = Math.round((centre - 7 - left) * progress);
            graphics.fill(centre - 7 - reach, y, centre - 7, y + 1, -8757178);
            reach = Math.round((right - centre - 7) * progress);
            graphics.fill(centre + 7, y, centre + 7 + reach, y + 1, -8757178);
        }
    }

    public static void rule(GuiGraphicsExtractor graphics, int left, int right, int y) {
        blit(graphics, RULE, left, y, right - left, 1);
    }

    public static void heading(GuiGraphicsExtractor graphics, Font font, String text, int left, int right, int y) {
        heading(graphics, font, text, left, right, y, 1.0F);
    }

    public static void heading(GuiGraphicsExtractor graphics, Font font, String text, int left, int right, int y, float progress) {
        if (!(progress <= 0.0F)) {
            int width = font.width(text);
            int centre = (left + right) / 2;
            int textLeft = centre - width / 2;
            float word = Math.min(1.0F, progress / 0.6F);
            writeStart(graphics, textLeft, y, width, 9, word);
            graphics.text(font, text, textLeft, y, -12899814, false);
            writeEnd(graphics, textLeft, y, width, 9, word);
            float rules = Math.max(0.0F, (progress - 0.45F) / 0.55F);
            int lineY = y + 9 / 2 - 1;
            if (rules > 0.0F && textLeft - 6 > left) {
                int reach = Math.round((textLeft - 5 - left) * rules);
                graphics.fill(textLeft - 5 - reach, lineY, textLeft - 5, lineY + 1, -8757178);
                reach = Math.round((right - textLeft - width - 4) * rules);
                graphics.fill(textLeft + width + 4, lineY, textLeft + width + 4 + reach, lineY + 1, -8757178);
            }
        }
    }

    public static void writeStart(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float progress) {
        if (progress < 1.0F) {
            Draw.scissor(graphics, x - 1, y - 2, x + Math.round(width * progress), y + height + 2);
        }
    }

    public static void writeEnd(GuiGraphicsExtractor graphics, int x, int y, int width, int height, float progress) {
        if (progress < 1.0F) {
            graphics.disableScissor();
            if (progress > 0.0F) {
                quill(graphics, x + Math.round(width * progress), y + height);
            }
        }
    }

    public static void quill(GuiGraphicsExtractor graphics, int nibX, int nibY) {
        blit(graphics, QUILL, nibX, nibY - 10, 9, 10);
    }

    private static Atlas.Slice leafDetail() {
        return LEAF_DETAILS[paperFor(1)];
    }

    public static void leaf(GuiGraphicsExtractor graphics, int spine, int top, int bottom, int fullWidth, double angle, boolean cover, float alpha) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        int width = (int)Math.round(fullWidth * Math.abs(c));
        if (width >= 1 && !(alpha <= 0.0F)) {
            boolean front = c >= 0.0;
            int height = bottom - top;
            int solid = tint(alpha);
            int flatWidth = cover ? fullWidth + 6 : fullWidth;
            Atlas.Slice detail = leafDetail();
            int step = Math.max(1, (width + 95) / 96);
            int i = 0;

            while (i < width) {
                int sw = strip(i, width, step);
                float u = (i + sw / 2.0F) / width;
                int lift = (int)Math.round(s * height * 0.06 * u);
                int y = top - lift;
                int h = height + lift + lift / 2;
                int x = front ? spine + i : spine - i - sw;
                int along = Math.min(fullWidth - 1, (int)(u * fullWidth));
                int col = front ? (cover ? 6 + along : along) : flatWidth - 1 - along;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, 0.0F);
                graphics.pose().scale(sw, 1.0F);
                if (cover) {
                    LEAF_COVER.column(graphics, col, flatWidth, 0, y, h, solid);
                    if (front && fullWidth >= 248 && height >= 186) {
                        int ec = along - (fullWidth - 232) / 2;
                        if (ec >= 0 && ec < 232) {
                            int ey = y + (h - 170) / 2;
                            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, EMBLEM, 232, 170, ec, 0, 0, ey, 1, 170, solid);
                        }
                    }

                    if (!front) {
                        int pageCol = col - 8;
                        int pageWidth = flatWidth - 6 - 8;
                        if (pageCol >= 0 && pageCol < pageWidth) {
                            int py = y + 7;
                            int ph = h - 7 - 9;
                            LEAF_PAGE_LEFT.column(graphics, pageCol, pageWidth, 0, py, ph, solid);
                            if (pageCol >= 3 && pageCol < pageWidth - 3) {
                                detail.column(graphics, pageCol, pageWidth, 0, py + 3, ph - 9, solid);
                            }
                        }
                    }
                } else {
                    (front ? LEAF_PAGE_RIGHT : LEAF_PAGE_LEFT).column(graphics, col, flatWidth, 0, y, h, solid);
                    if (col >= 3 && col < flatWidth - 3) {
                        detail.column(graphics, col + (front ? 97 : 0), flatWidth + 97, 0, y + 3, h - 9, solid);
                    }
                }

                graphics.pose().popMatrix();
                i += sw;
            }

            i = 0;

            while (i < width) {
                int sw = strip(i, width, step);
                float u = (i + sw / 2.0F) / width;
                int lift = (int)Math.round(s * height * 0.06 * u);
                int x = front ? spine + i : spine - i - sw;
                float shade = (float)(0.42 * s) + 0.22F * Math.max(0.0F, 1.0F - u * 4.0F);
                int a = Math.round(Math.min(0.6F, shade) * 255.0F * alpha);
                if (a > 0) {
                    graphics.fill(x, top - lift, x + sw, bottom + lift / 2, a << 24 | 3810324);
                }

                i += sw;
            }

            i = front ? spine + width - 1 : spine - width;
            int edgeLift = (int)Math.round(s * height * 0.06);
            if (s > 0.15 && width > 2) {
                graphics.fill(i, top - edgeLift + 2, i + 1, bottom + edgeLift / 2 - 2, Math.round(70.0F * (float)s * alpha) << 24 | 15983806);
            }

            int shadow = (int)Math.round(18.0 * s);
            int base = front ? spine + width : spine - width;

            for (int ix = 0; ix < shadow; ix++) {
                float f = 1.0F - (float)ix / shadow;
                int a = Math.round(110.0F * (float)s * f * f * alpha);
                int sx = front ? base + ix : base - 1 - ix;
                graphics.fill(sx, top + ix / 3, sx + 1, bottom - ix / 3, a << 24 | 2758668);
            }
        }
    }

    private static int strip(int i, int width, int step) {
        return i >= 12 && i < width - 12 - step ? step : 1;
    }

    public static void coverLeaf(GuiGraphicsExtractor graphics, Atlas.Book book, float swing) {
        if (!(swing >= 1.0F)) {
            int spine = spineCentre(book);
            int fullWidth = book.right() - spine;
            if (swing <= 0.0F) {
                shutCover(graphics, spine, book.top(), book.right(), book.bottom());
            } else {
                float alpha = book.spread() ? 1.0F : Math.min(1.0F, (1.0F - swing) * 4.0F);
                leaf(graphics, spine, book.top(), book.bottom(), fullWidth, swing * Math.PI, true, alpha);
            }
        }
    }

    public static void pageLeaf(GuiGraphicsExtractor graphics, Atlas.Book book, float turn) {
        if (!(turn <= 0.0F) && !(turn >= 1.0F)) {
            int spine = spineCentre(book);
            int pageRight = book.spread() ? book.rightPageRight() : book.leftPageRight();
            float alpha = turn < 0.8F ? 1.0F : (1.0F - turn) / 0.2F;
            if (!book.spread() && turn > 0.5F) {
                alpha = Math.min(alpha, (1.0F - turn) * 2.0F);
            }

            leaf(graphics, spine, book.pageTop(), book.pageBottom(), pageRight - spine, turn * Math.PI, false, alpha);
        }
    }

    public static void button(
        GuiGraphicsExtractor graphics, Atlas.Button style, int x, int y, int w, int h, boolean active, boolean hovered, boolean pressed, boolean focused
    ) {
        button(graphics, style, x, y, w, h, active, hovered, pressed, focused, 1.0F);
    }

    public static void button(
        GuiGraphicsExtractor graphics,
        Atlas.Button style,
        int x,
        int y,
        int w,
        int h,
        boolean active,
        boolean hovered,
        boolean pressed,
        boolean focused,
        float alpha
    ) {
        button(graphics, style, x, y, w, h, active, hovered, pressed, focused, alpha, wear(x, y));
    }

    public static void button(
        GuiGraphicsExtractor graphics,
        Atlas.Button style,
        int x,
        int y,
        int w,
        int h,
        boolean active,
        boolean hovered,
        boolean pressed,
        boolean focused,
        float alpha,
        int wear
    ) {
        int v = Math.floorMod(wear, 8);
        Identifier id;
        if (!active) {
            id = BUTTON_DISABLEDS[v];
        } else if (pressed && style == Atlas.Button.PLAIN) {
            id = BUTTON_PRESSEDS[v];
        } else if (hovered) {
            id = style.hovers[v];
        } else if (focused && style == Atlas.Button.PLAIN) {
            id = BUTTON_FOCUSES[v];
        } else {
            id = style.normals[v];
        }

        blit(graphics, id, x, y, w, h, tint(alpha));
        if (style != Atlas.Button.PRIMARY && (style != Atlas.Button.DANGER || !hovered)) {
            handled(graphics, x, y, w, h, alpha, wear);
        }

        if (focused && active && style != Atlas.Button.PLAIN && alpha >= 1.0F) {
            graphics.outline(x - 1, y - 1, w + 2, h + 2, -12899814);
        }
    }

    public static int labelColour(Atlas.Button style, boolean active, boolean hovered) {
        if (!active) {
            return -6519196;
        }

        return switch (style) {
            case PLAIN -> -12899814;
            case PRIMARY -> -924736;
            case DANGER -> hovered ? -924736 : -7460324;
        };
    }

    public static void field(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean focused) {
        field(graphics, x, y, w, h, focused, wear(x, y));
    }

    public static void field(GuiGraphicsExtractor graphics, int x, int y, int w, int h, boolean focused, int wear) {
        float p = AtlasAnim.settle(x, y);
        if (!(p <= 0.0F)) {
            int v = Math.floorMod(wear, 8);
            blit(graphics, focused ? FIELD_FOCUSES[v] : FIELDS[v], x, y + settleDrop(p), w, h, tint(p));
            handled(graphics, x, y + settleDrop(p), w, h, p, wear);
        }
    }

    private static void handled(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float alpha, int wear) {
        if (w > 6 && h > 6 && !(alpha <= 0.0F)) {
            int ox = Math.floorMod(wear * 37 + w * 3, 256);
            int oy = Math.floorMod(wear * 91 + h * 7, 256);
            Draw.scissor(graphics, x + 2, y + 2, x + w - 2, y + h - 2);
            blit(graphics, PAPER_DETAIL, x + 2 - ox, y + 2 - oy, w - 4 + ox, h - 4 + oy, tint(alpha));
            graphics.disableScissor();
        }
    }

    static int tint(float alpha) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24 | 16777215;
    }

    static int settleDrop(float progress) {
        return -Math.round((1.0F - progress) * 4.0F);
    }

    public static void ribbon(GuiGraphicsExtractor graphics, int edge, int y, int dye, int pulled, boolean left, int visible, int height) {
        int width = visible + pulled + 1;
        if (width > 1) {
            if (left) {
                blit(graphics, TAB_LEFT, edge - width + 1, y, width, height, dye);
            } else {
                blit(graphics, TAB, edge - 1, y, width, height, dye);
            }
        }
    }

    public static void seal(GuiGraphicsExtractor graphics, int x, int y) {
        blit(graphics, SEAL, x, y, 12, 12);
    }

    public static void scrollbar(GuiGraphicsExtractor graphics, int x, int top, int bottom, int thumbTop, int thumbHeight) {
        for (int y = top; y < bottom; y += 3) {
            graphics.fill(x + 2, y, x + 3, y + 1, -8757178);
        }

        blit(graphics, SCROLL_THUMB, x, thumbTop, 6, Math.max(6, thumbHeight));
    }

    static {
        for (int i = 0; i < 6; i++) {
            PAPER_DETAILS[i] = sprite(i == 0 ? "paper_detail" : "paper_detail_" + i);
        }

        PAPER_DETAIL = PAPER_DETAILS[0];
        SEAL = sprite("seal");
        ORNAMENT = sprite("ornament");
        RULE = sprite("rule");
        SCROLL_THUMB = sprite("scroll_thumb");
        FIELD = sprite("field");
        FIELD_FOCUS = sprite("field_focus");
        BUTTON_FOCUSES = variants("button_focus");
        BUTTON_PRESSEDS = variants("button_pressed");
        BUTTON_DISABLEDS = variants("button_disabled");
        FIELDS = variants("field");
        FIELD_FOCUSES = variants("field_focus");
        lastPanelSwing = 1.0F;
        LEAF_COVER = new Atlas.Slice(sprite("leaf_cover"), 128, 128, 12, 12, 12, 12, false);
        LEAF_PAGE_LEFT = new Atlas.Slice(sprite("leaf_page_left"), 192, 192, 8, 14, 6, 8, false);
        LEAF_PAGE_RIGHT = new Atlas.Slice(sprite("leaf_page_right"), 192, 192, 14, 8, 6, 8, false);
        LEAF_DETAILS = new Atlas.Slice[6];

        for (int i = 0; i < 6; i++) {
            LEAF_DETAILS[i] = new Atlas.Slice(sprite(i == 0 ? "leaf_paper_detail" : "leaf_paper_detail_" + i), 256, 512, 0, 0, 0, 0, true);
        }
    }

    public record Book(int left, int top, int right, int bottom, int spineX) {
        public boolean spread() {
            return this.spineX >= 0;
        }

        public int leftPageLeft() {
            return this.spread() ? this.left + 8 : this.left + 8 + 22 + 4;
        }

        public int leftPageRight() {
            return this.spread() ? this.spineX : this.right - 8;
        }

        public int rightPageLeft() {
            return this.spineX + 4;
        }

        public int rightPageRight() {
            return this.right - 8;
        }

        public int pageTop() {
            return this.top + 7;
        }

        public int pageBottom() {
            return this.bottom - 9;
        }

        public int leftContentLeft() {
            return this.leftPageLeft() + 10;
        }

        public int leftContentRight() {
            return this.leftPageRight() - 10;
        }

        public int rightContentLeft() {
            return this.rightPageLeft() + 10;
        }

        public int rightContentRight() {
            return this.rightPageRight() - 10;
        }

        public int contentTop() {
            return this.pageTop() + 10 - 2;
        }

        public int contentBottom() {
            return this.pageBottom() - 10 + 2;
        }
    }

    public enum Button {
        PLAIN("button", "button_hover"),
        PRIMARY("button_primary", "button_primary_hover"),
        DANGER("button_danger", "button_danger_hover");

        private final Identifier normal;
        private final Identifier hover;
        private final Identifier[] normals;
        private final Identifier[] hovers;

        Button(String normal, String hover) {
            this.normal = Atlas.sprite(normal);
            this.hover = Atlas.sprite(hover);
            this.normals = Atlas.variants(normal);
            this.hovers = Atlas.variants(hover);
        }
    }

    private record Slice(Identifier id, int w, int h, int left, int right, int top, int bottom, boolean tiled) {
        int u(int c, int width) {
            if (this.tiled) {
                return Math.floorMod(c, this.w);
            }

            if (c < this.left) {
                return c;
            }

            if (c >= width - this.right) {
                return this.w - (width - c);
            }

            int middle = this.w - this.left - this.right;
            return this.left + Math.floorMod(c - this.left, middle);
        }

        void column(GuiGraphicsExtractor graphics, int c, int width, int x, int y, int height, int colour) {
            if (c >= 0 && c < width && height > 0) {
                int u = this.u(c, width);
                if (this.tiled) {
                    for (int dy = 0; dy < height; dy += this.h) {
                        int hh = Math.min(this.h, height - dy);
                        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.id, this.w, this.h, u, 0, x, y + dy, 1, hh, colour);
                    }
                } else {
                    int t = Math.min(this.top, height / 2);
                    int b = Math.min(this.bottom, height - t);
                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.id, this.w, this.h, u, 0, x, y, 1, t, colour);
                    int middle = this.h - this.top - this.bottom;

                    for (int dy = t; dy < height - b; dy += middle) {
                        int hh = Math.min(middle, height - b - dy);
                        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.id, this.w, this.h, u, this.top, x, y + dy, 1, hh, colour);
                    }

                    graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.id, this.w, this.h, u, this.h - b, x, y + height - b, 1, b, colour);
                }
            }
        }
    }
}
