package ua.cpg;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

public final class Icons {
    public static final int SIZE = 8;
    static final String[] IN = new String[]{"   ##   ", "   ##   ", "   ##   ", " ###### ", "  ####  ", "   ##   ", "        ", "########"};
    static final String[] OUT = new String[]{"########", "        ", "   ##   ", "  ####  ", " ###### ", "   ##   ", "   ##   ", "   ##   "};
    public static final int BUTTON_SIZE = 10;
    public static final String[] MORE = new String[]{"        ", "        ", "        ", "## ## ##", "## ## ##", "        ", "        ", "        "};
    public static final String[] ACTION = new String[]{"     #  ", "########", "     #  ", "        ", "        ", "  #     ", "########", "  #     "};
    public static final String[] WORLD = new String[]{"  ####  ", " # ## # ", "#  ##  #", "########", "#  ##  #", "#  ##  #", " # ## # ", "  ####  "};
    public static final String[] LOAD = new String[]{
        "    ##    ", "    ##    ", "    ##    ", " ######## ", "  ######  ", "   ####   ", "    ##    ", "#        #", "#        #", "##########"
    };
    public static final String[] REFRESH = new String[]{
        "   ####   ", "  ##  ##  ", " ##    ## ", "##      ##", "##        ", "##      ##", " ##    ## ", "  ##  ##  ", "   ####   ", "      ####"
    };
    public static final String[] EXPORT = new String[]{
        "    ##    ", "   ####   ", "  ######  ", " ######## ", "    ##    ", "    ##    ", "    ##    ", "#        #", "#        #", "##########"
    };
    public static final String[] HISTORY = new String[]{
        "   ####   ", " ##    ## ", "##  #   ##", "#   #    #", "#   ###  #", "#        #", "#        #", "##      ##", " ##    ## ", "   ####   "
    };
    public static final String[] HIGHLIGHT = new String[]{
        "###    ###", "#        #", "#        #", "          ", "    ##    ", "    ##    ", "          ", "#        #", "#        #", "###    ###"
    };
    public static final String[] PERSON = new String[]{
        "   ####   ", "  ######  ", "  ######  ", "   ####   ", "          ", "   ####   ", "  ######  ", " ######## ", " ##    ## ", " ##    ## "
    };
    public static final String[] SETTINGS = new String[]{
        "   ####   ", "#  ####  #", "##########", " ##    ## ", "##      ##", "##      ##", " ##    ## ", "##########", "#  ####  #", "   ####   "
    };
    public static final String[] HELP = new String[]{
        "   ####   ", "  ##  ##  ", "      ##  ", "     ##   ", "    ##    ", "    ##    ", "          ", "    ##    ", "    ##    ", "          "
    };
    public static final String[] MODE_LIST = new String[]{
        "          ", " ## ######", " ## ######", "          ", " ## ######", " ## ######", "          ", " ## ######", " ## ######", "          "
    };
    public static final String[] MODE_ITEM = new String[]{
        "          ", " ######## ", "#        #", "##########", "#   ##   #", "#        #", "#        #", "#        #", "##########", "          "
    };
    public static final String[] MODE_ACTION = new String[]{
        "  ##      ", "  ##      ", "######    ", "######    ", "  ##      ", "  ##      ", "          ", "    ######", "    ######", "          "
    };
    public static final String[] MODE_RAW = new String[]{
        " ######## ", " #      # ", " # #### # ", " #      # ", " # ###  # ", " #      # ", " # #### # ", " #      # ", " ######## ", "          "
    };
    private static final String[] BALANCED = new String[]{"        ", "        ", "########", "########", "        ", "########", "########", "        "};
    private static final Map<String, String[]> BY_VERB = IconPacks.MODERN_BY_VERB;
    private static final String DIRECTION = "direction:";
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private Icons() {
    }

    static String[] shapeFor(LogEntry entry) {
        String[] chosen = chosenFor(entry.verb());
        if (chosen != null) {
            return chosen;
        } else {
            String[] known = BY_VERB.get(entry.verb());
            if (known != null) {
                return known;
            } else {
                return entry.added() ? IN : OUT;
            }
        }
    }

    private static String[] chosenFor(String verb) {
        String name = Config.get().actionIcons.get(verb);
        return name == null ? null : IconLibrary.shape(name);
    }

    public static String[] direction(int net) {
        return net > 0 ? IN : (net < 0 ? OUT : BALANCED);
    }

    public static String[] forVerb(String verb, int net) {
        String[] chosen = chosenFor(verb);
        if (chosen != null) {
            return chosen;
        }

        String[] known = BY_VERB.get(verb);
        return known != null ? known : direction(net);
    }

    public static String[] preview(String verb) {
        String[] chosen = chosenFor(verb);
        if (chosen != null) {
            return chosen;
        }

        String[] known = BY_VERB.get(verb);
        return known != null ? known : IN;
    }

    public static void draw(GuiGraphicsExtractor graphics, LogEntry entry, int x, int y, int colour, int scale) {
        draw(graphics, shapeFor(entry), x, y, colour, scale);
    }

    public static String directionVerb(int net) {
        return "direction:" + (net > 0 ? "added" : (net < 0 ? "removed" : "balanced"));
    }

    public static void drawAction(GuiGraphicsExtractor graphics, String verb, String[] modern, int x, int y, int colour, int size) {
        Theme theme = Theme.now();
        boolean direction = verb != null && verb.startsWith("direction:");
        if (direction) {
            verb = verb.substring("direction:".length());
        }

        String[] chosen = verb != null && !direction ? chosenFor(verb) : null;
        Theme pack = pack();
        if (pack == Theme.CLASSIC && chosen == null) {
            drawItem(graphics, verb, x, y, colour, size);
        } else {
            String[] shape = chosen != null ? chosen : packShape(pack, verb, modern);
            int scale = Math.max(1, size / 8);
            if (theme == Theme.MODERN && pack == Theme.MODERN) {
                draw(graphics, shape, x, y, colour, scale);
            } else {
                int gx = x + (size - widthOf(shape) * scale) / 2;
                int gy = y + (size - heightOf(shape) * scale) / 2;
                if (theme.solid()) {
                    drawRinged(graphics, shape, gx, gy, theme.iconInk(colour), scale);
                } else {
                    draw(graphics, shape, gx, gy, theme.iconInk(colour), scale);
                }
            }
        }
    }

    private static void drawRinged(GuiGraphicsExtractor graphics, String[] shape, int x, int y, int colour, int scale) {
        drawRinged(graphics, shape, x, y, colour, scale, scale);
    }

    private static void drawRinged(GuiGraphicsExtractor graphics, String[] shape, int x, int y, int colour, int scale, int step) {
        int ring = colour & 0xFF000000;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    draw(graphics, shape, x + dx * step, y + dy * step, ring, scale);
                }
            }
        }

        draw(graphics, shape, x, y, colour, scale);
    }

    static Theme pack() {
        return pack(Config.get().iconSet, Theme.now());
    }

    static Theme pack(String iconSet, Theme look) {
        for (Theme theme : Theme.values()) {
            if (theme.name().equals(iconSet)) {
                return theme;
            }
        }

        return look;
    }

    static String[] packShape(Theme theme, String verb, String[] modern) {
        Map<String, String[]> pack = theme == Theme.ATLAS
            ? IconPacks.ATLAS_BY_VERB
            : (theme == Theme.HIGH_CONTRAST ? IconPacks.HIGH_CONTRAST_BY_VERB : (theme == Theme.MODERN ? IconPacks.MODERN_BY_VERB : null));
        String[] own = pack != null && verb != null ? pack.get(verb) : null;
        return own != null ? own : modern;
    }

    static IconPacks.ClassicItem classicItem(String verb) {
        IconPacks.ClassicItem item = verb == null ? null : IconPacks.CLASSIC_BY_VERB.get(verb);
        return item != null ? item : IconPacks.CLASSIC_FALLBACK;
    }

    private static void drawItem(GuiGraphicsExtractor graphics, String verb, int x, int y, int colour, int size) {
        IconPacks.ClassicItem item = classicItem(verb);
        int itemSize = size >= 16 ? 16 : Math.min(size, 12);
        int ix = x + (size - itemSize) / 2;
        int iy = y + (size - itemSize) / 2;
        if (item.glyph() != null) {
            int scale = Math.max(1, itemSize / 8);
            int off = (itemSize - 8 * scale) / 2;
            drawRinged(graphics, item.glyph(), ix + off, iy + off, 0xFF000000 | colour, scale, 1);
        } else {
            ItemStack stack = STACKS.computeIfAbsent(item.id(), Names::stack);
            if (itemSize == 16) {
                graphics.item(stack, ix, iy);
            } else {
                graphics.pose().pushMatrix();
                graphics.pose().translate(ix, iy);
                graphics.pose().scale(itemSize / 16.0F, itemSize / 16.0F);
                graphics.item(stack, 0, 0);
                graphics.pose().popMatrix();
            }

            if (item.badge() != null && itemSize >= 12) {
                drawRinged(graphics, item.badge(), ix + itemSize - 6, iy + itemSize - 6, 0xFF000000 | colour, 1);
            }
        }
    }

    public static int widthOf(String[] shape) {
        return shape.length == 0 ? 0 : shape[0].length();
    }

    public static int heightOf(String[] shape) {
        return shape.length;
    }

    public static void draw(GuiGraphicsExtractor graphics, String[] shape, int x, int y, int colour, int scale) {
        for (int row = 0; row < shape.length; row++) {
            String line = shape[row];
            int run = 0;

            for (int column = 0; column <= line.length(); column++) {
                boolean on = column < line.length() && line.charAt(column) != ' ';
                if (on) {
                    run++;
                } else if (run > 0) {
                    int startX = x + (column - run) * scale;
                    graphics.fill(startX, y + row * scale, startX + run * scale, y + (row + 1) * scale, colour);
                    run = 0;
                }
            }
        }
    }
}
