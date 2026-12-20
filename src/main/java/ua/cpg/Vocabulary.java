package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Pattern;

public final class Vocabulary {
    private static final Map<String, String> VERBS = new LinkedHashMap<>();
    private static final List<String> CLASHES = new ArrayList<>();
    private static final Map<String, String[]> BY_COUNT = new LinkedHashMap<>();
    private static final Map<String, Character> TIME_UNITS = new LinkedHashMap<>();
    public static final List<String> AGO = List.of("ago", "тому", "назад", "vor", "Hace", "depuis", "temu", "evvel", "элек", "trước kia", "前", "전", "kozəna");
    public static final List<String> PAGE = List.of("Page", "Сторінка", "Страница", "Seite", "Página", "Strona", "Sayfa", "Бит", "Trang", "第", "페이지");
    public static final List<String> PAGE_AFTER = List.of("ページ目", "ページ");

    private Vocabulary() {
    }

    private static void add(String canonical, String... spellings) {
        VERBS.put(canonical, canonical);

        for (String spelling : spellings) {
            String key = spelling.toLowerCase(Locale.ROOT);
            String previous = VERBS.put(key, canonical);
            if (previous != null && !previous.equals(canonical)) {
                CLASHES.add(key + " -> " + previous + " and " + canonical);
            }
        }
    }

    static List<String> clashes() {
        return List.copyOf(CLASHES);
    }

    static List<String> allSpellings() {
        List<String> all = new ArrayList<>(VERBS.keySet());
        all.sort((a, b) -> Integer.compare(b.length(), a.length()));
        return all;
    }

    static List<String> spellingsOf(String canonical) {
        List<String> found = new ArrayList<>();
        VERBS.forEach((spelling, verb) -> {
            if (verb.equals(canonical)) {
                found.add(spelling);
            }
        });
        return found;
    }

    private static void ambiguous(String spelling, String bare, String counted) {
        BY_COUNT.put(spelling.toLowerCase(Locale.ROOT), new String[]{bare, counted});
        VERBS.put(spelling.toLowerCase(Locale.ROOT), counted);
    }

    public static List<String> canonicalVerbs() {
        List<String> verbs = new ArrayList<>();

        for (Entry<String, String> entry : VERBS.entrySet()) {
            if (entry.getKey().equals(entry.getValue()) && !verbs.contains(entry.getValue())) {
                verbs.add(entry.getValue());
            }
        }

        return verbs;
    }

    private static void unit(String spelling, char canonical) {
        TIME_UNITS.put(spelling.toLowerCase(Locale.ROOT), canonical);
    }

    public static String timeUnitPattern() {
        List<String> spellings = new ArrayList<>(TIME_UNITS.keySet());
        spellings.sort((a, b) -> Integer.compare(b.length(), a.length()));
        return String.join("|", spellings.stream().map(Vocabulary::quote).toList());
    }

    public static char timeUnit(String matched) {
        Character known = TIME_UNITS.get(matched.toLowerCase(Locale.ROOT).strip());
        return known == null ? '?' : known;
    }

    private static List<String> withExtras(List<String> builtIn, List<String> extra) {
        if (extra != null && !extra.isEmpty()) {
            List<String> all = new ArrayList<>(builtIn);

            for (String word : extra) {
                if (word != null && !word.isBlank() && !all.contains(word.strip())) {
                    all.add(word.strip());
                }
            }

            return all;
        } else {
            return builtIn;
        }
    }

    public static String verbPattern() {
        List<String> spellings = new ArrayList<>(VERBS.keySet());
        spellings.addAll(BY_COUNT.keySet());
        spellings.addAll(Config.get().extraVerbs.keySet());
        spellings.sort((a, b) -> Integer.compare(b.length(), a.length()));
        return String.join("|", spellings.stream().map(Vocabulary::quote).toList());
    }

    public static String agoPattern() {
        return String.join("|", withExtras(AGO, Config.get().extraAgoWords).stream().map(Vocabulary::quote).toList());
    }

    public static String pagePattern() {
        return String.join("|", withExtras(PAGE, Config.get().extraPageWords).stream().map(Vocabulary::quote).toList());
    }

    public static String pageAfterPattern() {
        List<String> words = new ArrayList<>(PAGE_AFTER);
        words.sort((a, b) -> Integer.compare(b.length(), a.length()));
        return String.join("|", words.stream().map(Vocabulary::quote).toList());
    }

    public static String canonical(String matched) {
        return canonical(matched, true);
    }

    public static String canonical(String matched, boolean counted) {
        String key = matched.toLowerCase(Locale.ROOT);
        String custom = Config.get().extraVerbs.get(key);
        if (custom != null) {
            return custom;
        }

        String[] senses = BY_COUNT.get(key);
        if (senses != null) {
            return counted ? senses[1] : senses[0];
        }

        String canonical = VERBS.get(key);
        return canonical == null ? matched : canonical;
    }

    private static String quote(String text) {
        return Pattern.quote(text);
    }

    static {
        add("placed", "розміщено", "установил", "platziert", "colocó", "placé", "postawił", "yerleştirilmiş", "урнаштырылган", "đặt", "放置", "放置了", "設置した", "설치");
        add("broke", "зламано", "сломал", "rompió", "cassé", "zniszczył", "kırıldı", "ватык", "đã phá vỡ", "破坏", "破坏了", "破壞", "破壊した", "파괴");
        add("added", "додано", "добавил", "hinzugefügt", "agregó", "ajouté", "dodał", "eklendi", "өстәлде", "đã thêm", "放入", "放入了", "存入", "追加した", "추가");
        add("removed", "видалено", "забрал", "removió", "supprimé", "usunął", "kaldırıldı", "алып ташланды", "đã loại bỏ", "取出", "取出了", "取り出した", "제거");
        ambiguous("entfernt", "broke", "removed");
        add("picked up", "взяв", "подобрал", "aufgehoben", "recogió", "ramassé", "podniósł", "aldı", "алды", "nhặt lên", "拾起", "拾起了", "撿起", "拾った", "획득");
        add("dropped", "скинув", "выбросил", "weggeworfen", "soltó", "lâché", "upuścił", "bıraktı", "ташлады", "đánh rơi", "丢弃", "丢弃了", "拋棄", "落とした", "드롭");
        add("deposited", "здано на зберігання", "поместил", "hinterlegt", "depositó", "déposé", "zdeponował", "yatırıldı", "салынган", "ký gửi", "預け入れた");
        add("withdrew", "вилучено", "abgehoben", "retiró", "retiré", "wyciągnął", "geri çekildi", "алынган", "rút tiền", "引き出した");
        add("threw", "кинув", "бросил", "geworfen", "tiró", "jeté", "rzucił", "fırlattı", "ыргытты", "ném", "扔出", "扔出了", "扔", "投げた", "던짐");
        add("shot", "постріл", "выпустил", "geschossen", "disparó", "tiré", "strzelił", "vuruş", "атты", "bắn", "发射", "发射了", "射", "撃った", "발사함");
        add(
            "clicked",
            "натиснув",
            "взаимодействовал с",
            "angeklickt",
            "clickeó",
            "cliqué",
            "kliknął",
            "tıklandı",
            "басылды",
            "đã nhấp vào",
            "点击",
            "点击了",
            "點擊",
            "クリックした",
            "클릭함"
        );
        add("killed", "убитий", "убил", "getötet", "mató", "tué", "zabił", "öldürüldü", "үтерелде", "giết", "击杀", "击杀了", "殺死", "殺害した", "죽임");
        add(
            "logged in",
            "зареєстрований",
            "зареєстрований в",
            "вошёл",
            "вошел",
            "eingeloggt",
            "ha entrado",
            "connecté entrée",
            "się zalogował",
            "günlüğe kaydedildi içeri",
            "теркәлгән керү",
            "ghi nhật ký vào",
            "已登录",
            "已登入",
            "ログイン",
            "로그인"
        );
        add(
            "logged out",
            "вышел",
            "зареєстрований з",
            "ausgeloggt",
            "ha salido",
            "connecté sortie",
            "się wylogował",
            "günlüğe kaydedildi dışarı",
            "теркәлгән чыгу",
            "ghi nhật ký ra",
            "已离开",
            "已登出",
            "ログアウト",
            "로그아웃"
        );
        add(
            "logged in as",
            "вошёл как",
            "ви увійшли як",
            "eingeloggt als",
            "entró como",
            "connecté en tant que",
            "zalogowany jako",
            "olarak giriş yaptı",
            "буларак керде",
            "đăng nhập với tư cách",
            "已登录为",
            "已改變使用者名稱為",
            "としてログインしました",
            "으로 로그인함"
        );
        add("sheared");
        add("leashed");
        add("unleashed");
        add("spawned");
        add("used");
        add("opened");
        add("filled");
        add("emptied");
        unit("/s", 's');
        unit("/m", 'm');
        unit("/h", 'h');
        unit("/d", 'd');
        unit("/w", 'w');
        unit("/y", 'y');
        unit("秒", 's');
        unit("分钟", 'm');
        unit("小时", 'h');
        unit("天", 'd');
        unit("周", 'w');
        unit("年", 'y');
        unit("/sa", '?');
    }
}
