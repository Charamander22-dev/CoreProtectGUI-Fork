package ua.cpg;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class Grammar {
    private static final String TARGET = "[A-Za-z0-9_.:#]+";
    private static final List<String> VERB_FINAL = List.of(
        "{0}が{1}を{設置した|破壊した}",
        "{0}が{2}個の{1}を{追加した|取り出した}",
        "{0}が{2}個の{1}を{拾った|落とした}",
        "{0}が{1}を{クリックした|殺害した}",
        "{0}が{2}個の{1}を{投げた|撃った}",
        "{0}が{2}個の{1}を{預け入れた|引き出した}",
        "{0}이(가) {1}을(를) {설치|파괴}함",
        "{0}이(가) {2}에서 {1}을(를) {추가|제거}함",
        "{0}이(가) {2}에서 {1}을(를) {획득|드롭}함",
        "\"{0}이(가) {1}을(를) {클릭함|죽임}",
        "{0}이(가) {2}에서 {1}을(를) {던짐|발사함}",
        "{0}の{ログイン|ログアウト}がログに記録されます",
        "{0}이(가) {로그인|로그아웃}함"
    );

    private Grammar() {
    }

    public static List<Grammar.Body> bodies() {
        List<Grammar.Body> bodies = new ArrayList<>();

        for (String template : VERB_FINAL) {
            boolean counted = template.contains("{2}");
            boolean targeted = template.contains("{1}");
            bodies.add(new Grammar.Body(compile(template, false), counted, targeted));
            if (counted) {
                bodies.add(new Grammar.Body(compile(template, true), true, true));
            }
        }

        return bodies;
    }

    static String compile(String template, boolean asWritten) {
        boolean counted = template.contains("{2}");
        StringBuilder out = new StringBuilder();
        StringBuilder literal = new StringBuilder();
        int i = 0;

        while (i < template.length()) {
            char c = template.charAt(i);
            if (c != '{') {
                literal.append(c);
                i++;
            } else {
                int close = template.indexOf(125, i);
                if (close < 0) {
                    literal.append(c);
                    i++;
                } else {
                    String token = template.substring(i + 1, close);
                    i = close + 1;
                    flush(out, literal);
                    out.append(group(token, counted, asWritten));
                }
            }
        }

        flush(out, literal);
        return out.toString();
    }

    private static void flush(StringBuilder out, StringBuilder literal) {
        if (literal.length() > 0) {
            out.append(Pattern.quote(literal.toString()));
            literal.setLength(0);
        }
    }

    private static String group(String token, boolean counted, boolean asWritten) {
        if (token.contains("|")) {
            List<String> quoted = new ArrayList<>();

            for (String option : token.split("\\|")) {
                quoted.add(Pattern.quote(option));
            }

            return "(?<verb>" + String.join("|", quoted) + ")";
        } else {
            switch (token) {
                case "0":
                    return "(?<actor>.+?)";
                case "1":
                    return counted && !asWritten ? count() : target();
                case "2":
                    return counted && !asWritten ? target() : count();
                default:
                    return Pattern.quote("{" + token + "}");
            }
        }
    }

    private static String count() {
        return "x(?<count>\\d+)";
    }

    private static String target() {
        return "(?<target>[A-Za-z0-9_.:#]+)";
    }

    public record Body(String regex, boolean counted, boolean targeted) {
    }
}
