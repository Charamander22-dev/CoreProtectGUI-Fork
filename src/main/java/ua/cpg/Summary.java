package ua.cpg;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class Summary {
    private Summary() {
    }

    static String keyOf(LogEntry entry, Summary.GroupBy by) {
        return switch (by) {
            case PLAYER -> entry.cleanActor();
            case ITEM -> entry.isSign() ? "" : String.valueOf(entry.rawId());
            case ACTION -> entry.verb();
        };
    }

    public static List<Summary.Group> build(List<Row> rows, Summary.GroupBy by) {
        Map<String, Summary.Tally> tallies = new LinkedHashMap<>();

        for (Row row : rows) {
            LogEntry entry = row.entry();
            String key = keyOf(entry, by);
            Summary.Tally tally = tallies.computeIfAbsent(key, ignored -> new Summary.Tally());
            if (tally.label == null) {
                switch (by) {
                    case PLAYER:
                        tally.label = entry.isCreature() ? Names.display(entry.cleanActor()) : Component.literal(entry.cleanActor());
                        tally.head = entry.cleanActor();
                        tally.container = entry.isContainer();
                        break;
                    case ITEM:
                        tally.label = row.displayName();
                        tally.icon = row.icon();
                        break;
                    case ACTION:
                        tally.label = Component.literal(Names.verb(entry.verb()));
                }
            }

            tally.actions = tally.actions + entry.grouped();
            if (entry.added()) {
                tally.added = tally.added + entry.count() * entry.grouped();
            } else {
                tally.removed = tally.removed + entry.count() * entry.grouped();
            }
        }

        List<Summary.Group> groups = new ArrayList<>(tallies.size());

        for (Entry<String, Summary.Tally> item : tallies.entrySet()) {
            Summary.Tally tally = item.getValue();
            groups.add(new Summary.Group(item.getKey(), tally.label, tally.icon, tally.head, tally.container, tally.actions, tally.added, tally.removed));
        }

        return groups;
    }

    public static void sort(List<Summary.Group> groups, Summary.Sort key, boolean descending) {
        Comparator<Summary.Group> comparator = switch (key) {
            case KEY -> Comparator.comparing(group -> group.label().getString(), String.CASE_INSENSITIVE_ORDER);
            case ACTIONS -> Comparator.comparingInt(Summary.Group::actions);
            case ADDED -> Comparator.comparingInt(Summary.Group::added);
            case REMOVED -> Comparator.comparingInt(Summary.Group::removed);
            case NET -> Comparator.comparingInt(Summary.Group::net);
        };
        groups.sort(descending ? comparator.reversed() : comparator);
    }

    public record Group(String key, Component label, ItemStack icon, String head, boolean container, int actions, int added, int removed) {
        public int net() {
            return this.added - this.removed;
        }
    }

    public enum GroupBy {
        PLAYER("by_player"),
        ITEM("by_item"),
        ACTION("by_action");

        private final String key;

        GroupBy(String key) {
            this.key = key;
        }

        public String columnLabel() {
            return Lang.str("cpg.group." + this.key);
        }
    }

    public enum Sort {
        KEY("group"),
        ACTIONS("actions"),
        ADDED("added"),
        REMOVED("removed"),
        NET("net");

        private final String key;

        Sort(String key) {
            this.key = key;
        }

        public String label() {
            return Lang.str("cpg.column." + this.key);
        }
    }

    private static final class Tally {
        Component label;
        ItemStack icon = ItemStack.EMPTY;
        String head;
        boolean container;
        int actions;
        int added;
        int removed;
    }
}
