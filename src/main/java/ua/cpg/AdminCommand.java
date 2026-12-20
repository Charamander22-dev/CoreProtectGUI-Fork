package ua.cpg;

import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

public final class AdminCommand {
    public static final int PROTOCOL_LIMIT = 32767;
    public static final int DEFAULT_MAX_LENGTH = 256;
    public static final List<String> ACTIONS = List.of(
        "block",
        "+block",
        "-block",
        "chat",
        "click",
        "command",
        "container",
        "+container",
        "-container",
        "inventory",
        "+inventory",
        "-inventory",
        "item",
        "+item",
        "-item",
        "kill",
        "spawn",
        "session",
        "+session",
        "-session",
        "sign",
        "username"
    );

    private AdminCommand() {
    }

    public static int maxLength() {
        return Config.get().maxCommandLength;
    }

    public static AdminCommand.Result build(String verb, Map<String, String> params, List<String> hashtags) {
        StringBuilder command = new StringBuilder("co ").append(verb);

        for (Entry<String, String> param : params.entrySet()) {
            String value = param.getValue();
            if (value != null && !value.isBlank()) {
                if ("t".equals(param.getKey())) {
                    value = UaTime.forCommand(value);
                }

                command.append(' ').append(param.getKey()).append(':').append(value.strip());
            }
        }

        for (String hashtag : hashtags) {
            if (hashtag != null && !hashtag.isBlank()) {
                command.append(" #").append(hashtag.strip());
            }
        }

        String result = command.toString();
        return new AdminCommand.Result(result, result.length() <= maxLength());
    }

    public static AdminCommand.Result build(String verb, Map<String, String> params) {
        return build(verb, params, List.of());
    }

    public record Result(String command, boolean fits) {
    }
}
