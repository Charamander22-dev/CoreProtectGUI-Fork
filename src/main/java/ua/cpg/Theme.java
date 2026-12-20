package ua.cpg;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public enum Theme {
    CLASSIC(
        -1,
        -6250336,
        -9120128,
        -2062971,
        -670398,
        -7358232,
        -1072689132,
        1090519039,
        587202559,
        872415231,
        0,
        1157627903,
        -1437953831,
        -1073741824,
        true,
        false,
        2,
        0
    ),
    MODERN(
        -854792, -8616810, -11870592, -298619, -278748, -10443270, -434891236, 0, 773726506, 536870911, 0, 452984831, -10262799, -536212721, false, true, 3, 6
    ),
    ATLAS(-12899814, -8756664, -12621014, -7460324, -7710208, -7706040, -1452114, 0, 0, 609893922, 0, 644565546, -7460324, -420882514, false, true, 3, 6),
    HIGH_CONTRAST(-1, -2565928, -10027162, -34182, -8118, -10036737, -16777216, 0, 0, -13750738, -10855846, -15066598, -11264, -268435456, false, true, 3, 4);

    public final int text;
    public final int muted;
    public final int added;
    public final int removed;
    public final int rich;
    public final int coords;
    public final int panel;
    public final int headerFill;
    public final int rowAlt;
    public final int rowHover;
    public final int rowSeparator;
    public final int button;
    public final int buttonActive;
    public final int overlay;
    public final boolean chrome;
    public final int accentWidth;
    public final int accentInset;
    private final boolean stripes;
    private static String lastName;
    private static Theme lastTheme;

    Theme(
        int text,
        int muted,
        int added,
        int removed,
        int rich,
        int coords,
        int panel,
        int headerFill,
        int rowAlt,
        int rowHover,
        int rowSeparator,
        int button,
        int buttonActive,
        int overlay,
        boolean stripes,
        boolean chrome,
        int accentWidth,
        int accentInset
    ) {
        this.text = text;
        this.muted = muted;
        this.added = added;
        this.removed = removed;
        this.rich = rich;
        this.coords = coords;
        this.panel = panel;
        this.headerFill = headerFill;
        this.rowAlt = rowAlt;
        this.rowHover = rowHover;
        this.rowSeparator = rowSeparator;
        this.button = button;
        this.buttonActive = buttonActive;
        this.overlay = overlay;
        this.stripes = stripes;
        this.chrome = chrome;
        this.accentWidth = accentWidth;
        this.accentInset = accentInset;
    }

    public boolean stripesRows() {
        return this.stripes;
    }

    public int radius() {
        return switch (this) {
            case CLASSIC -> 0;
            case MODERN -> 3;
            case ATLAS -> 0;
            case HIGH_CONTRAST -> 0;
        };
    }

    public int rowGap() {
        return this != MODERN && this != HIGH_CONTRAST ? 0 : 2;
    }

    public int rowInset() {
        return switch (this) {
            case CLASSIC -> 0;
            case ATLAS -> 2;
            default -> 5;
        };
    }

    public float minorScale() {
        if (this != MODERN) {
            return 1.0F;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return 0.75F;
        }

        int gui = Math.max(1, minecraft.getWindow().getGuiScale());
        int px = Math.round(gui * 0.75F);
        return px >= gui ? 1.0F : (float)px / gui;
    }

    public int rowPadding() {
        return switch (this) {
            case CLASSIC -> 0;
            case ATLAS -> 4;
            default -> 6;
        };
    }

    public int accentSolid() {
        return 0xFF000000 | this.buttonActive & 16777215;
    }

    public boolean light() {
        return this == ATLAS;
    }

    public boolean textured() {
        return this == ATLAS;
    }

    public float titleScale() {
        return this.textured() ? 2.0F : 1.45F;
    }

    public boolean solid() {
        return this == HIGH_CONTRAST;
    }

    private int overlayRgb() {
        return this.light() ? 5914146 : 16777215;
    }

    private int tint(int alpha) {
        return (alpha & 0xFF) << 24 | this.overlayRgb();
    }

    public int highlight() {
        return this.solid() ? -8355712 : this.tint(31);
    }

    public int rule() {
        return this.solid() ? -10855846 : this.tint(20);
    }

    public int divider() {
        return this.solid() ? -7697782 : this.tint(34);
    }

    public int cellEdge() {
        return this.solid() ? -10855846 : this.tint(30);
    }

    public int hoverSoft() {
        return this.solid() ? -14277082 : this.tint(30);
    }

    public int hover() {
        return this.solid() ? -13421773 : this.tint(48);
    }

    public int pressed() {
        return this.solid() ? -11711155 : this.tint(112);
    }

    public int disabledFill() {
        return this.solid() ? -15461356 : this.tint(20);
    }

    public int disabledText() {
        return this.solid() ? -7697782 : this.muted;
    }

    public int hairline() {
        return this.solid() ? -7697782 : this.tint(24);
    }

    public int track() {
        return this.solid() ? -11711155 : this.tint(64);
    }

    public int scrollTrack() {
        if (this.solid()) {
            return -13421773;
        } else {
            return this.stripes ? this.tint(48) : this.tint(24);
        }
    }

    public int scrollThumb() {
        if (this.solid()) {
            return -4210753;
        } else {
            return this.stripes ? this.tint(160) : this.tint(102);
        }
    }

    public int well() {
        if (this.solid()) {
            return -16119286;
        } else {
            return this.light() ? 509230626 : 805306368;
        }
    }

    public int scrim() {
        return this.solid() ? -536870912 : -1342177280;
    }

    public int shade() {
        return -1879048192;
    }

    public int surfaceRaised() {
        if (this.stripes) {
            return -267382764;
        } else if (this.solid()) {
            return -16777216;
        } else {
            return this.light() ? -100663296 | this.panel & 16777215 : -199615194;
        }
    }

    public int fieldStrong() {
        if (this.solid()) {
            return -16777216;
        } else {
            return this.light() ? this.panel : -434562012;
        }
    }

    public int frame() {
        if (this.solid()) {
            return -1;
        } else {
            return this.light() ? this.edge() : -16777216;
        }
    }

    public int accentSoft() {
        return this.solid() ? -11714560 : 1006632960 | this.buttonActive & 16777215;
    }

    public int onAccent() {
        return this.solid() ? -16777216 : -1;
    }

    public int focusRing() {
        if (this.solid()) {
            return -11264;
        } else {
            return this.light() ? this.accentSolid() : -1;
        }
    }

    public int warning() {
        return this.ink(-1531075);
    }

    public int danger() {
        return this.ink(-1548963);
    }

    public int dangerSoft() {
        return this.solid() ? -11724262 : 1073741824 | this.danger() & 16777215;
    }

    public int freshRgb() {
        return 4886745;
    }

    public int textLit() {
        if (this.solid()) {
            return -11264;
        } else {
            return this.light() ? -15463418 : -1;
        }
    }

    public int edge() {
        if (this.solid()) {
            return -1;
        } else {
            return this.light() ? -799392222 : 1879048192;
        }
    }

    public int field() {
        if (this.solid()) {
            return -14737633;
        } else if (this.light()) {
            return 777666082;
        } else {
            return this.stripesRows() ? 1074795032 : 352321535;
        }
    }

    public int hint() {
        return this.solid() ? -6250336 : this.muted;
    }

    public int chip() {
        if (this.solid()) {
            return -14737633;
        } else {
            return this.light() ? -532993510 : 1711276032;
        }
    }

    public boolean shadow() {
        return !this.light() && !this.solid();
    }

    public int ink(int colour) {
        if (this.solid()) {
            return colour & 0xFF000000 | Anim.mix(colour, -1, 0.35F) & 16777215;
        } else {
            return !this.light() ? colour : colour & 0xFF000000 | Anim.mix(colour, -14018034, 0.5F) & 16777215;
        }
    }

    public int iconInk(int colour) {
        return !this.light() ? this.ink(colour) : colour & 0xFF000000 | Anim.mix(colour, -14018034, 0.6F) & 16777215;
    }

    public boolean iconChip() {
        return this == MODERN || this == HIGH_CONTRAST;
    }

    public static Theme now() {
        String name = Config.get().guiTheme;
        if (name == lastName && lastTheme != null) {
            return lastTheme;
        }

        Theme theme;
        if (name == null) {
            theme = CLASSIC;
        } else {
            String upper = name.toUpperCase(Locale.ROOT);

            try {
                theme = upper.equals("PARCHMENT") ? ATLAS : valueOf(upper);
            } catch (IllegalArgumentException e) {
                theme = CLASSIC;
            }
        }

        lastName = name;
        lastTheme = theme;
        return theme;
    }

    public Component label() {
        return Lang.tr("cpg.theme." + this.name().toLowerCase(Locale.ROOT));
    }
}
