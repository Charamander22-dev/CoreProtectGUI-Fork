package ua.cpg;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

final class ActionStyles {
    static final int NEUTRAL = -7358232;
    private static Map<String, ActionStyles.Style> styles;

    private ActionStyles() {
    }

    static ActionStyles.Style of(String action) {
        if (styles == null) {
            Map<String, ActionStyles.Style> map = new LinkedHashMap<>();
            map.put("block", new ActionStyles.Style(Icons.direction(0), "balanced", -7358232));
            map.put("+block", new ActionStyles.Style(Icons.preview("placed"), "placed", ActionColours.of("placed", true)));
            map.put("-block", new ActionStyles.Style(Icons.preview("broke"), "broke", ActionColours.of("broke", false)));
            map.put("chat", new ActionStyles.Style(Icons.preview("sign"), "chat", -8399164));
            map.put("click", new ActionStyles.Style(Icons.preview("clicked"), "clicked", ActionColours.of("clicked", true)));
            map.put("command", new ActionStyles.Style(Icons.HISTORY, "command", ActionColours.of("used", true)));
            map.put("container", new ActionStyles.Style(Icons.preview("opened"), "opened", -7358232));
            map.put("+container", new ActionStyles.Style(Icons.IN, "deposited", ActionColours.of("deposited", true)));
            map.put("-container", new ActionStyles.Style(Icons.OUT, "withdrew", ActionColours.of("withdrew", false)));
            map.put("inventory", new ActionStyles.Style(Icons.preview("opened"), "opened", -7358232));
            map.put("+inventory", new ActionStyles.Style(Icons.IN, "picked up", ActionColours.of("picked up", true)));
            map.put("-inventory", new ActionStyles.Style(Icons.OUT, "dropped", ActionColours.of("dropped", false)));
            map.put("item", new ActionStyles.Style(Icons.direction(0), "balanced", -7358232));
            map.put("+item", new ActionStyles.Style(Icons.IN, "added", ActionColours.of("added", true)));
            map.put("-item", new ActionStyles.Style(Icons.OUT, "removed", ActionColours.of("removed", false)));
            map.put("kill", new ActionStyles.Style(Icons.preview("killed"), "killed", ActionColours.of("killed", false)));
            map.put("spawn", new ActionStyles.Style(Icons.preview("placed"), "spawned", ActionColours.of("spawned", true)));
            map.put("session", new ActionStyles.Style(Icons.HISTORY, "session", -7358232));
            map.put("+session", new ActionStyles.Style(Icons.IN, "logged in", ActionColours.of("logged in", true)));
            map.put("-session", new ActionStyles.Style(Icons.OUT, "logged out", ActionColours.of("logged out", false)));
            map.put("sign", new ActionStyles.Style(Icons.preview("sign"), "sign", -1523364));
            map.put("username", new ActionStyles.Style(Icons.SETTINGS, "username", -7358232));
            styles = map;
        }

        return styles.get(action);
    }

    static String descriptionKey(String action) {
        return "cpg.commands.action.desc." + action.replace("+", "plus_").replace("-", "minus_").toLowerCase(Locale.ROOT);
    }

    record Style(String[] icon, String verb, int colour) {
    }
}
