package ua.cpg;

import java.util.Map;

final class IconPacks {
    static final String[] BADGE_PLUS = new String[]{"  #  ", "  #  ", "#####", "  #  ", "  #  "};
    static final String[] BADGE_MINUS = new String[]{"     ", "     ", "#####", "     ", "     "};
    static final String[] BADGE_DOWN = new String[]{"  #  ", "  #  ", "#####", " ### ", "  #  "};
    static final String[] BADGE_UP = new String[]{"  #  ", " ### ", "#####", "  #  ", "  #  "};
    static final String[] BADGE_DROP = new String[]{"  #  ", "# # #", " ### ", "  #  ", "#####"};
    static final String[] BADGE_PICK_UP = new String[]{"  #  ", " ### ", "# # #", "  #  ", "  #  "};
    static final String[] BADGE_CURSOR = new String[]{"#    ", "##   ", "###  ", "#### ", "  ## "};
    static final String[] BADGE_OPEN = new String[]{"###  ", "  ## ", "#####", "#   #", "#####"};
    static final String[] BADGE_ENTER = new String[]{" #  #", "  # #", "#####", "  # #", " #  #"};
    static final String[] BADGE_EXIT = new String[]{"# #  ", "#  # ", "#####", "#  # ", "# #  "};
    static final String[] ATLAS_PLACED = new String[]{"  ######", " #    ##", "###### #", "#    # #", "#    # #", "#    # #", "#    ## ", "######  "};
    static final String[] ATLAS_BROKE = new String[]{"  ####  ", "     ## ", "    # # ", "   #   #", "  #    #", " #      ", "#       ", "        "};
    static final String[] ATLAS_ADDED = new String[]{"########", "#      #", "#  ##  #", "# #### #", "# #### #", "#  ##  #", "#      #", "########"};
    static final String[] ATLAS_REMOVED = new String[]{"########", "#      #", "#      #", "# #### #", "#      #", "#      #", "#      #", "########"};
    static final String[] ATLAS_DROPPED = new String[]{"   #    ", "   #    ", "   #    ", "   #    ", " # # #  ", "  ###   ", "   #    ", "########"};
    static final String[] ATLAS_PICKED_UP = new String[]{" #####  ", "#     # ", "#  #  # ", "  ###   ", " # # #  ", "   #    ", "   #    ", "########"};
    static final String[] ATLAS_DEPOSITED = new String[]{"   #    ", " # # #  ", "  ###   ", "   #    ", "####### ", "#  #  # ", "#     # ", "####### "};
    static final String[] ATLAS_WITHDREW = new String[]{"   #    ", "  ###   ", " # # #  ", "   #    ", "####### ", "#  #  # ", "#     # ", "####### "};
    static final String[] ATLAS_CLICKED = new String[]{"#       ", "##      ", "# #     ", "#  #    ", "#   #   ", "# ###   ", "## #    ", "    #   "};
    static final String[] ATLAS_USED = new String[]{"   #    ", "   #  # ", "   #    ", "  ###   ", "### ### ", "  ###   ", "   #    ", "   #    "};
    static final String[] ATLAS_OPENED = new String[]{"###     ", "   ###  ", "      ##", "########", "#      #", "#  ##  #", "#      #", "########"};
    static final String[] ATLAS_KILLED = new String[]{"   #    ", "   #    ", "####### ", "   #    ", "   #    ", "   #    ", "   #    ", "  ###   "};
    static final String[] ATLAS_SPAWNED = new String[]{"   ##   ", "  #  #  ", " #    # ", "##  #  #", "# ## # #", "#     ##", " #    # ", "  ####  "};
    static final String[] ATLAS_SHEARED = new String[]{"#     # ", " #   #  ", "  # #   ", "   #    ", "  # #   ", " ## ##  ", "#  #  # ", " ## ##  "};
    static final String[] ATLAS_LEASHED = new String[]{"#       ", "#  ###  ", "# #   # ", "###   # ", "# #   # ", "#  ###  ", "#       ", "#       "};
    static final String[] ATLAS_UNLEASHED = new String[]{"#       ", "#     # ", "# # #  #", "##  #  #", "# # #  #", "#     # ", "#       ", "#       "};
    static final String[] ATLAS_THREW = new String[]{"        ", "     ## ", "# # #  #", "    #  #", "    #  #", "     ## ", "        ", "        "};
    static final String[] ATLAS_SHOT = new String[]{"  #     ", " #  #   ", "#   #   ", "#   # # ", "########", "#   # # ", " #  #   ", "  #     "};
    static final String[] ATLAS_LOGGED_IN = new String[]{"    ####", "    #  #", "  # #  #", "#####  #", "  # #  #", "    #  #", "    #  #", "    ####"};
    static final String[] ATLAS_LOGGED_OUT = new String[]{"####    ", "#  #    ", "#  #  # ", "#  #####", "#  #  # ", "#  #    ", "#  #    ", "####    "};
    static final String[] ATLAS_FILLED = new String[]{"  ####  ", " #    # ", "########", "########", " ###### ", " ###### ", "  ####  ", "        "};
    static final String[] ATLAS_EMPTIED = new String[]{"  ####  ", " #    # ", "########", "#      #", " #    # ", "  ####  ", "        ", "  #  #  "};
    static final String[] ATLAS_SIGN = new String[]{"########", "#      #", "# #### #", "#      #", "########", "   #    ", "   #    ", "  ###   "};
    static final String[] ATLAS_CHAT = new String[]{" ###### ", "#      #", "# # #  #", "#      #", " ###### ", "  #     ", " #      ", "        "};
    static final String[] ATLAS_COMMAND = new String[]{"        ", " #      ", "  #     ", "   #    ", "  #     ", " #      ", "    ####", "        "};
    static final String[] ATLAS_BALANCED = new String[]{"        ", "        ", "########", "        ", "        ", "########", "        ", "        "};
    static final Map<String, String[]> ATLAS_BY_VERB = Map.ofEntries(
        Map.entry("placed", ATLAS_PLACED),
        Map.entry("broke", ATLAS_BROKE),
        Map.entry("added", ATLAS_ADDED),
        Map.entry("removed", ATLAS_REMOVED),
        Map.entry("dropped", ATLAS_DROPPED),
        Map.entry("picked up", ATLAS_PICKED_UP),
        Map.entry("deposited", ATLAS_DEPOSITED),
        Map.entry("withdrew", ATLAS_WITHDREW),
        Map.entry("clicked", ATLAS_CLICKED),
        Map.entry("used", ATLAS_USED),
        Map.entry("opened", ATLAS_OPENED),
        Map.entry("killed", ATLAS_KILLED),
        Map.entry("spawned", ATLAS_SPAWNED),
        Map.entry("sheared", ATLAS_SHEARED),
        Map.entry("leashed", ATLAS_LEASHED),
        Map.entry("unleashed", ATLAS_UNLEASHED),
        Map.entry("threw", ATLAS_THREW),
        Map.entry("shot", ATLAS_SHOT),
        Map.entry("logged in", ATLAS_LOGGED_IN),
        Map.entry("logged out", ATLAS_LOGGED_OUT),
        Map.entry("filled", ATLAS_FILLED),
        Map.entry("emptied", ATLAS_EMPTIED),
        Map.entry("sign", ATLAS_SIGN),
        Map.entry("chat", ATLAS_CHAT),
        Map.entry("command", ATLAS_COMMAND),
        Map.entry("balanced", ATLAS_BALANCED)
    );
    static final String[] HIGH_CONTRAST_PLACED = new String[]{"  ######", " ##### #", "      ##", "###### #", "###### #", "###### #", "######  ", "######  "};
    static final String[] HIGH_CONTRAST_BROKE = new String[]{" #####  ", " ###### ", "    ####", "   ## ##", "  ##  ##", " ##     ", "##      ", "#       "};
    static final String[] HIGH_CONTRAST_ADDED = new String[]{"   ##   ", "   ##   ", "   ##   ", "########", "########", "   ##   ", "   ##   ", "   ##   "};
    static final String[] HIGH_CONTRAST_REMOVED = new String[]{"        ", "        ", "        ", "########", "########", "        ", "        ", "        "};
    static final String[] HIGH_CONTRAST_DROPPED = new String[]{"   ##   ", "   ##   ", "   ##   ", "########", " ###### ", "  ####  ", "   ##   ", "########"};
    static final String[] HIGH_CONTRAST_PICKED_UP = new String[]{
        " ###### ", "##    ##", "#  ##  #", "  ####  ", " ###### ", "   ##   ", "        ", "########"
    };
    static final String[] HIGH_CONTRAST_DEPOSITED = new String[]{
        "   ##   ", "   ##   ", " ###### ", "  ####  ", "   ##   ", "##    ##", "##    ##", "########"
    };
    static final String[] HIGH_CONTRAST_WITHDREW = new String[]{"   ##   ", "  ####  ", " ###### ", "   ##   ", "   ##   ", "## ## ##", "##    ##", "########"};
    static final String[] HIGH_CONTRAST_CLICKED = new String[]{"##      ", "###     ", "####    ", "#####   ", "######  ", "####    ", "## ##   ", "    ##  "};
    static final String[] HIGH_CONTRAST_USED = new String[]{"   #    ", "   #  # ", "  ###   ", "####### ", "  ###   ", "   #    ", "   #    ", "        "};
    static final String[] HIGH_CONTRAST_OPENED = new String[]{"####    ", "  ####  ", "     ###", "########", "########", "###  ###", "########", "########"};
    static final String[] HIGH_CONTRAST_KILLED = new String[]{"   ##   ", "   ##   ", "   ##   ", "   ##   ", "   ##   ", "########", "   ##   ", "  ####  "};
    static final String[] HIGH_CONTRAST_SPAWNED = new String[]{"   ##   ", "  ####  ", " ###### ", " ##  ## ", "### ####", "########", "########", " ###### "};
    static final String[] HIGH_CONTRAST_SHEARED = new String[]{"##    ##", "###  ###", " ###### ", "  ####  ", " ###### ", "##### ##", "##  ## #", "###  ###"};
    static final String[] HIGH_CONTRAST_LEASHED = new String[]{"##      ", "##  ### ", "##  # ##", "####### ", "##  # ##", "##  ### ", "##      ", "##      "};
    static final String[] HIGH_CONTRAST_UNLEASHED = new String[]{
        "##      ", "##    # ", "## # # #", "### #  #", "## # # #", "##    # ", "##      ", "##      "
    };
    static final String[] HIGH_CONTRAST_THREW = new String[]{"    ### ", "   #####", "## #####", "   #####", "## #####", "   #####", "    ### ", "        "};
    static final String[] HIGH_CONTRAST_SHOT = new String[]{"###     ", "  ##  # ", "   ## ##", "########", "   ## ##", "  ##  # ", "###     ", "        "};
    static final String[] HIGH_CONTRAST_LOGGED_IN = new String[]{
        "   #####", " # ##  #", " ####  #", "#####  #", " ####  #", " # ##  #", "   ##  #", "   #####"
    };
    static final String[] HIGH_CONTRAST_LOGGED_OUT = new String[]{
        "#####   ", "#  ## # ", "#  #### ", "#  #####", "#  #### ", "#  ## # ", "#  ##   ", "#####   "
    };
    static final String[] HIGH_CONTRAST_FILLED = new String[]{" #    # ", "########", "########", "########", "########", " ###### ", " ###### ", "  ####  "};
    static final String[] HIGH_CONTRAST_EMPTIED = new String[]{" #    # ", "########", "##    ##", "##    ##", "##    ##", " ##  ## ", " ###### ", "  ####  "};
    static final String[] HIGH_CONTRAST_SIGN = new String[]{"########", "########", "##    ##", "########", "########", "   ##   ", "   ##   ", "   ##   "};
    static final String[] HIGH_CONTRAST_CHAT = new String[]{" ###### ", "########", "##    ##", "########", " ###### ", " ##     ", " #      ", "        "};
    static final String[] HIGH_CONTRAST_COMMAND = new String[]{"##      ", "###     ", " ###    ", "  ###   ", " ###    ", "###     ", "##  ####", "    ####"};
    static final String[] HIGH_CONTRAST_BALANCED = new String[]{"        ", "        ", "########", "########", "        ", "########", "########", "        "};
    static final Map<String, String[]> HIGH_CONTRAST_BY_VERB = Map.ofEntries(
        Map.entry("placed", HIGH_CONTRAST_PLACED),
        Map.entry("broke", HIGH_CONTRAST_BROKE),
        Map.entry("added", HIGH_CONTRAST_ADDED),
        Map.entry("removed", HIGH_CONTRAST_REMOVED),
        Map.entry("dropped", HIGH_CONTRAST_DROPPED),
        Map.entry("picked up", HIGH_CONTRAST_PICKED_UP),
        Map.entry("deposited", HIGH_CONTRAST_DEPOSITED),
        Map.entry("withdrew", HIGH_CONTRAST_WITHDREW),
        Map.entry("clicked", HIGH_CONTRAST_CLICKED),
        Map.entry("used", HIGH_CONTRAST_USED),
        Map.entry("opened", HIGH_CONTRAST_OPENED),
        Map.entry("killed", HIGH_CONTRAST_KILLED),
        Map.entry("spawned", HIGH_CONTRAST_SPAWNED),
        Map.entry("sheared", HIGH_CONTRAST_SHEARED),
        Map.entry("leashed", HIGH_CONTRAST_LEASHED),
        Map.entry("unleashed", HIGH_CONTRAST_UNLEASHED),
        Map.entry("threw", HIGH_CONTRAST_THREW),
        Map.entry("shot", HIGH_CONTRAST_SHOT),
        Map.entry("logged in", HIGH_CONTRAST_LOGGED_IN),
        Map.entry("logged out", HIGH_CONTRAST_LOGGED_OUT),
        Map.entry("filled", HIGH_CONTRAST_FILLED),
        Map.entry("emptied", HIGH_CONTRAST_EMPTIED),
        Map.entry("sign", HIGH_CONTRAST_SIGN),
        Map.entry("chat", HIGH_CONTRAST_CHAT),
        Map.entry("command", HIGH_CONTRAST_COMMAND),
        Map.entry("balanced", HIGH_CONTRAST_BALANCED)
    );
    static final Map<String, String[]> MODERN_BY_VERB = HIGH_CONTRAST_BY_VERB;
    static final IconPacks.ClassicItem CLASSIC_FALLBACK = new IconPacks.ClassicItem("book", null);
    static final Map<String, IconPacks.ClassicItem> CLASSIC_BY_VERB = Map.ofEntries(
        Map.entry("placed", new IconPacks.ClassicItem("grass_block", null)),
        Map.entry("broke", new IconPacks.ClassicItem("iron_pickaxe", null)),
        Map.entry("added", new IconPacks.ClassicItem("chest", BADGE_PLUS)),
        Map.entry("removed", new IconPacks.ClassicItem("chest", BADGE_MINUS)),
        Map.entry("deposited", new IconPacks.ClassicItem("chest", BADGE_DOWN)),
        Map.entry("withdrew", new IconPacks.ClassicItem("chest", BADGE_UP)),
        Map.entry("dropped", new IconPacks.ClassicItem("diamond", BADGE_DROP)),
        Map.entry("picked up", new IconPacks.ClassicItem("diamond", BADGE_PICK_UP)),
        Map.entry("clicked", new IconPacks.ClassicItem("lever", BADGE_CURSOR)),
        Map.entry("used", IconPacks.ClassicItem.glyph(HIGH_CONTRAST_USED)),
        Map.entry("opened", new IconPacks.ClassicItem("chest", BADGE_OPEN)),
        Map.entry("killed", new IconPacks.ClassicItem("iron_sword", null)),
        Map.entry("spawned", new IconPacks.ClassicItem("pig_spawn_egg", null)),
        Map.entry("sheared", new IconPacks.ClassicItem("shears", null)),
        Map.entry("leashed", new IconPacks.ClassicItem("lead", BADGE_PLUS)),
        Map.entry("unleashed", new IconPacks.ClassicItem("lead", BADGE_MINUS)),
        Map.entry("threw", new IconPacks.ClassicItem("snowball", null)),
        Map.entry("shot", new IconPacks.ClassicItem("bow", null)),
        Map.entry("logged in", new IconPacks.ClassicItem("oak_door", BADGE_ENTER)),
        Map.entry("logged out", new IconPacks.ClassicItem("oak_door", BADGE_EXIT)),
        Map.entry("filled", new IconPacks.ClassicItem("water_bucket", null)),
        Map.entry("emptied", new IconPacks.ClassicItem("bucket", null)),
        Map.entry("sign", new IconPacks.ClassicItem("oak_sign", null)),
        Map.entry("chat", new IconPacks.ClassicItem("paper", null)),
        Map.entry("command", new IconPacks.ClassicItem("command_block", null)),
        Map.entry("balanced", new IconPacks.ClassicItem("comparator", null)),
        Map.entry("session", new IconPacks.ClassicItem("clock", null)),
        Map.entry("username", new IconPacks.ClassicItem("name_tag", null))
    );

    private IconPacks() {
    }

    record ClassicItem(String id, String[] badge, String[] glyph) {
        ClassicItem(String id, String[] badge) {
            this(id, badge, null);
        }

        static IconPacks.ClassicItem glyph(String[] glyph) {
            return new IconPacks.ClassicItem(null, null, glyph);
        }
    }
}
