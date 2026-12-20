package ua.cpg;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;

public final class PlayerInsights {
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private PlayerInsights() {
    }

    public static List<PlayerInsights.Player> build(List<Row> rows, Set<String> oreIds, CoProtParser.Header header, PlayerInsights.Thresholds thresholds) {
        Map<String, PlayerInsights.Tally> tallies = new LinkedHashMap<>();
        Map<String, Set<String>> stockedBy = new HashMap<>();

        for (Row row : rows) {
            LogEntry entry = row.entry();
            if (!entry.isContainer() && !entry.isCreature()) {
                String player = entry.cleanActor();
                PlayerInsights.Tally tally = tallies.computeIfAbsent(player, ignored -> new PlayerInsights.Tally());
                String verb = entry.verb();
                int repeats = entry.isSign() ? 1 : Math.max(1, entry.grouped());
                if ("broke".equals(verb)) {
                    tally.broken += repeats;
                    if (entry.rawId() != null && oreIds.contains(bare(entry.rawId()))) {
                        tally.oreBroken += repeats;
                    }
                } else if ("removed".equals(verb) && !entry.added()) {
                    tally.takenByContainer.merge(place(row, header), (long)Math.max(0, entry.count()) * repeats, Long::sum);
                }

                if ("added".equals(verb) || "placed".equals(verb)) {
                    stockedBy.computeIfAbsent(place(row, header), ignored -> new HashSet<>()).add(player);
                }

                Long second = epochSecond(row);
                if (second != null) {
                    tally.seconds.merge(second, (long)repeats, Long::sum);
                    tally.stampOf.putIfAbsent(second, row.exactTime().substring(0, 19));
                }
            }
        }

        List<PlayerInsights.Player> players = new ArrayList<>(tallies.size());
        tallies.forEach((name, tallyx) -> players.add(player(name, tallyx, stockedBy, thresholds)));
        return players;
    }

    private static PlayerInsights.Player player(
        String name, PlayerInsights.Tally tally, Map<String, Set<String>> stockedBy, PlayerInsights.Thresholds thresholds
    ) {
        long taken = 0L;
        long fromOthers = 0L;
        int othersContainers = 0;

        for (Entry<String, Long> container : tally.takenByContainer.entrySet()) {
            taken += container.getValue();
            Set<String> stockers = stockedBy.getOrDefault(container.getKey(), Set.of());
            if (stockers.stream().anyMatch(other -> !other.equals(name))) {
                fromOthers += container.getValue();
                othersContainers++;
            }
        }

        List<Entry<Long, Long>> times = new ArrayList<>(tally.seconds.entrySet());
        long widest = 0L;
        long inWindow = 0L;
        long bestStart = 0L;
        int first = 0;

        for (int last = 0; last < times.size(); last++) {
            inWindow += times.get(last).getValue();

            while (times.get(last).getKey() - times.get(first).getKey() >= thresholds.burstSeconds()) {
                inWindow -= times.get(first).getValue();
                first++;
            }

            if (inWindow > widest) {
                widest = inWindow;
                bestStart = times.get(first).getKey();
            }
        }

        first = (int)Math.min(2147483647L, widest);
        String burstStart = first == 0 ? null : tally.stampOf.get(bestStart);
        List<PlayerInsights.Hint> hints = new ArrayList<>();
        if (tally.broken >= thresholds.oreMinBroken() && tally.oreBroken > 0L && tally.oreBroken * 100L >= thresholds.orePercent() * tally.broken) {
            hints.add(
                new PlayerInsights.Hint(
                    PlayerInsights.Signal.ORE_SHARE, tally.oreBroken * 100L / tally.broken, tally.broken, tally.oreBroken, thresholds.orePercent()
                )
            );
        }

        if (fromOthers > 0L && fromOthers >= thresholds.takeMinItems()) {
            hints.add(new PlayerInsights.Hint(PlayerInsights.Signal.OTHERS_CONTAINER, fromOthers, othersContainers));
        }

        if (taken > 0L && taken >= thresholds.takeMinItems()) {
            hints.add(new PlayerInsights.Hint(PlayerInsights.Signal.CONTAINER_TAKE, taken, tally.takenByContainer.size()));
        }

        if (first >= thresholds.burstActions()) {
            hints.add(new PlayerInsights.Hint(PlayerInsights.Signal.BURST, first, thresholds.burstSeconds(), burstStart));
        }

        return new PlayerInsights.Player(
            name, tally.broken, tally.oreBroken, taken, tally.takenByContainer.size(), fromOthers, othersContainers, first, burstStart, List.copyOf(hints)
        );
    }

    private static String place(Row row, CoProtParser.Header header) {
        if (row.hasLocation()) {
            return row.location().x() + ":" + row.location().y() + ":" + row.location().z();
        } else {
            return header != null && header.located() ? header.x() + ":" + header.y() + ":" + header.z() : "?";
        }
    }

    private static String bare(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        return lower.substring(lower.indexOf(58) + 1);
    }

    private static Long epochSecond(Row row) {
        if (row.hasExactTime() && row.exactTime().length() >= 19) {
            try {
                return LocalDateTime.parse(row.exactTime().substring(0, 19), STAMP).toEpochSecond(ZoneOffset.UTC);
            } catch (RuntimeException e) {
                return null;
            }
        } else {
            return null;
        }
    }

    public record Hint(PlayerInsights.Signal signal, Object... args) {
        public String key() {
            return this.signal.key();
        }
    }

    public record Player(
        String name,
        long broken,
        long oreBroken,
        long takenItems,
        int containersTakenFrom,
        long takenFromOthers,
        int othersContainers,
        int burstActions,
        String burstStart,
        List<PlayerInsights.Hint> hints
    ) {
        public long orePercent() {
            return this.broken == 0L ? 0L : this.oreBroken * 100L / this.broken;
        }
    }

    public enum Signal {
        ORE_SHARE,
        OTHERS_CONTAINER,
        CONTAINER_TAKE,
        BURST;

        public String key() {
            return "cpg.insight." + this.name().toLowerCase(Locale.ROOT);
        }
    }

    private static final class Tally {
        long broken;
        long oreBroken;
        final Map<String, Long> takenByContainer = new LinkedHashMap<>();
        final TreeMap<Long, Long> seconds = new TreeMap<>();
        final Map<Long, String> stampOf = new HashMap<>();
    }

    public record Thresholds(int orePercent, int oreMinBroken, int burstActions, int burstSeconds, int takeMinItems) {
        public static PlayerInsights.Thresholds fromConfig() {
            Config config = Config.get();
            return new PlayerInsights.Thresholds(
                config.insightOrePercent, config.insightOreMinBroken, config.insightBurstActions, config.insightBurstSeconds, config.insightTakeMinItems
            );
        }
    }
}
