package ua.cpg;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Pattern;

public final class History {
    private final Map<String, List<StoredEntry>> byBlock = new LinkedHashMap<>();
    private final Map<String, Map<String, StoredEntry>> keysByBlock = new HashMap<>();
    private int upgraded;
    private static final Pattern USERNAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public Map<String, List<StoredEntry>> byBlock() {
        return this.byBlock;
    }

    public void load(Map<String, List<StoredEntry>> stored) {
        this.byBlock.clear();
        this.keysByBlock.clear();
        stored.forEach((block, rows) -> {
            this.byBlock.put(block, new ArrayList<>((Collection<? extends StoredEntry>)rows));
            Map<String, StoredEntry> keys = new HashMap<>(rows.size() * 2);
            rows.forEach(row -> keys.put(row.key(), row));
            this.keysByBlock.put(block, keys);
        });
    }

    public List<StoredEntry> at(String blockKey) {
        return this.byBlock.getOrDefault(blockKey, List.of());
    }

    public List<StoredEntry> nearBlock(String blockKey, int x, int y, int z) {
        List<StoredEntry> direct = this.at(blockKey);
        if (!direct.isEmpty()) {
            return direct;
        }

        String suffix = ":" + x + ":" + y + ":" + z;

        for (Entry<String, List<StoredEntry>> bucket : this.byBlock.entrySet()) {
            if (bucket.getKey().endsWith(suffix)) {
                return bucket.getValue();
            }
        }

        return List.of();
    }

    public int size() {
        return this.byBlock.values().stream().mapToInt(List::size).sum();
    }

    public int blocks() {
        return this.byBlock.size();
    }

    public int merge(List<StoredEntry> incoming) {
        int added = 0;
        this.upgraded = 0;
        Set<String> touched = new HashSet<>();

        for (StoredEntry entry : incoming) {
            String block = entry.blockKey();
            Map<String, StoredEntry> keys = this.keysByBlock.computeIfAbsent(block, ignored -> new HashMap<>());
            StoredEntry held = keys.putIfAbsent(entry.key(), entry);
            if (held != null) {
                int grouped = held.grouped() == 0 ? entry.grouped() : held.grouped();
                long age = held.ageInstant() == 0L ? entry.ageInstant() : held.ageInstant();
                if (grouped != held.grouped() || age != held.ageInstant()) {
                    StoredEntry better = new StoredEntry(
                        held.at(),
                        held.actor(),
                        held.verb(),
                        held.count(),
                        held.itemId(),
                        held.added(),
                        held.world(),
                        held.x(),
                        held.y(),
                        held.z(),
                        grouped,
                        age
                    );
                    List<StoredEntry> rows = this.byBlock.get(block);
                    rows.set(rows.indexOf(held), better);
                    keys.put(entry.key(), better);
                    this.upgraded++;
                }
            } else {
                this.byBlock.computeIfAbsent(block, ignored -> new ArrayList<>()).add(entry);
                touched.add(block);
                added++;
            }
        }

        for (String block : touched) {
            this.byBlock.get(block).sort(Comparator.comparing(StoredEntry::at).reversed());
        }

        return added;
    }

    public int upgraded() {
        return this.upgraded;
    }

    static boolean looksLikePlayer(String actor) {
        return actor != null && !actor.isBlank() && !actor.startsWith("#") ? USERNAME.matcher(actor).matches() && !Names.isKnown(actor) : false;
    }

    public List<String> knownActors() {
        Map<String, String> latestSeenAt = new HashMap<>();

        for (List<StoredEntry> rows : this.byBlock.values()) {
            for (StoredEntry row : rows) {
                String actor = row.actor();
                if (looksLikePlayer(actor)) {
                    latestSeenAt.merge(actor, row.at(), (a, b) -> (String)(a.compareTo(b) >= 0 ? a : b));
                }
            }
        }

        return latestSeenAt.entrySet().stream().sorted(Entry.<String, String>comparingByValue().reversed()).map(Entry::getKey).toList();
    }

    public int prune(int maxEntries) {
        int total = this.size();
        if (total <= maxEntries) {
            return 0;
        }

        List<StoredEntry> all = new ArrayList<>();
        this.byBlock.values().forEach(all::addAll);
        all.sort(Comparator.comparing(StoredEntry::at));
        Set<String> doomed = new HashSet<>();

        for (int i = 0; i < total - maxEntries; i++) {
            doomed.add(all.get(i).blockKey() + "#" + all.get(i).key());
        }

        int removed = 0;

        for (Entry<String, List<StoredEntry>> bucket : this.byBlock.entrySet()) {
            int before = bucket.getValue().size();
            bucket.getValue().removeIf(entry -> {
                if (!doomed.contains(bucket.getKey() + "#" + entry.key())) {
                    return false;
                }

                this.keysByBlock.get(bucket.getKey()).remove(entry.key());
                return true;
            });
            removed += before - bucket.getValue().size();
        }

        this.byBlock.entrySet().removeIf(bucketx -> {
            if (!((List)bucketx.getValue()).isEmpty()) {
                return false;
            }

            this.keysByBlock.remove(bucketx.getKey());
            return true;
        });
        return removed;
    }
}
