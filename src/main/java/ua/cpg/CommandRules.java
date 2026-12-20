package ua.cpg;

import java.util.List;
import java.util.Locale;

public final class CommandRules {
    public static final long PURGE_MINIMUM_SECONDS = 2592000L;
    private static final List<String> NO_ITEM_FILTER = List.of("chat", "command", "session", "username", "sign");

    private CommandRules() {
    }

    public static String problemKey(String verb, Templates.Saved filters) {
        String action = bare(filters.action);
        boolean global = isGlobal(filters.radius);
        boolean hasReach = isNumericRadius(filters.radius) || isWorldEdit(filters.radius);
        boolean hasUsers = !filters.users.isEmpty();
        boolean hasBlocks = !filters.include.isEmpty();
        if ("purge".equals(verb)) {
            if (!UaTime.isValidDuration(filters.time)) {
                return "cpg.commands.needs.time";
            }

            int dash = filters.time.indexOf(45);
            long age = dash > 0
                ? Math.min(UaTime.toSeconds(filters.time.substring(0, dash)), UaTime.toSeconds(filters.time.substring(dash + 1)))
                : UaTime.toSeconds(filters.time);
            return age < 2592000L ? "cpg.commands.needs.purge_age" : null;
        } else {
            if (!UaTime.isValidDuration(filters.time)) {
                return "cpg.commands.needs.time";
            }

            if (!action.isEmpty() && NO_ITEM_FILTER.contains(action)) {
                if (hasBlocks || !filters.exclude.isEmpty()) {
                    return "cpg.commands.needs.no_items";
                }

                if ("username".equals(action) && (hasReach || global)) {
                    return "cpg.commands.needs.no_radius";
                }
            }

            if ("inventory".equals(action) && !hasUsers) {
                return "cpg.commands.needs.user_for_inventory";
            }

            boolean undoing = "rollback".equals(verb) || "restore".equals(verb);
            if (undoing) {
                if ("container".equals(action) && !hasUsers) {
                    return "cpg.commands.needs.user_for_container";
                } else if (!hasUsers && !hasReach) {
                    return global ? "cpg.commands.needs.user_global_undo" : "cpg.commands.needs.target";
                } else {
                    return null;
                }
            } else {
                if (!hasUsers && !hasBlocks) {
                    if (global) {
                        return "cpg.commands.needs.user_or_block";
                    }

                    if (!hasReach) {
                        return "cpg.commands.needs.target";
                    }
                }

                return null;
            }
        }
    }

    public static boolean isComplete(String verb, Templates.Saved filters) {
        return problemKey(verb, filters) == null;
    }

    private static String bare(String action) {
        String value = action == null ? "" : action.strip().toLowerCase(Locale.ROOT);
        return !value.startsWith("+") && !value.startsWith("-") ? value : value.substring(1);
    }

    public static boolean isGlobal(String radius) {
        String value = radius == null ? "" : radius.strip().toLowerCase(Locale.ROOT);
        return value.equals("#global") || value.startsWith("#") && !value.equals("#worldedit");
    }

    public static boolean isWorldEdit(String radius) {
        return radius != null && radius.strip().equalsIgnoreCase("#worldedit");
    }

    public static boolean isNumericRadius(String radius) {
        if (radius != null && !radius.isBlank()) {
            String value = radius.strip().toLowerCase(Locale.ROOT);
            if (value.matches("\\d{1,9}x\\d{1,9}x\\d{1,9}")) {
                return true;
            }

            try {
                return Integer.parseInt(value) > 0;
            } catch (NumberFormatException e) {
                return false;
            }
        } else {
            return false;
        }
    }
}
