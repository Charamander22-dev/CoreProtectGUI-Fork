package ua.cpg;

import java.util.Locale;

public enum HighlightStyle {
    OUTLINE,
    GHOST_BOX,
    GHOST_BLOCK,
    GHOST_OUTLINE;

    public boolean drawsBlock() {
        return this == GHOST_BLOCK || this == GHOST_OUTLINE;
    }

    public boolean isGizmo() {
        return this != GHOST_BLOCK;
    }

    public static HighlightStyle now() {
        String name = Config.get().highlightStyle;
        if (name == null) {
            return OUTLINE;
        }

        try {
            return valueOf(name.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OUTLINE;
        }
    }

    public String label() {
        return Lang.str("cpg.highlight.style." + this.name().toLowerCase(Locale.ROOT));
    }
}
