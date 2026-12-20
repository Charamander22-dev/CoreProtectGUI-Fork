package ua.cpg;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class RateLimit {
    static final long MINUTE = 60000L;
    static final long HOUR = 3600000L;
    static final long DAY = 86400000L;
    static final int ERRORS_PER_HOUR = 5;
    static final int BUGS_PER_HOUR = 3;
    static final long BUG_GAP = 60000L;

    private RateLimit() {
    }

    static boolean takeStats(RateLimit.State state, long now) {
        if (now - state.statsAt < 86400000L && state.statsAt <= now) {
            return false;
        }

        state.statsAt = now;
        return true;
    }

    static boolean takeError(RateLimit.State state, String hash, long now) {
        state.errorsAt.removeIf(at -> now - at >= 3600000L || at > now);
        state.errorHashes.values().removeIf(at -> now - at >= 86400000L || at > now);
        if (!state.errorHashes.containsKey(hash) && state.errorsAt.size() < 5) {
            state.errorsAt.add(now);
            state.errorHashes.put(hash, now);
            return true;
        } else {
            return false;
        }
    }

    static long bugWait(RateLimit.State state, long now) {
        state.bugsAt.removeIf(at -> now - at >= 3600000L || at > now);
        long wait = 0L;
        if (!state.bugsAt.isEmpty()) {
            wait = Math.max(wait, state.bugsAt.getLast() + 60000L - now);
        }

        if (state.bugsAt.size() >= 3) {
            wait = Math.max(wait, state.bugsAt.getFirst() + 3600000L - now);
        }

        return Math.max(0L, wait);
    }

    static void bugSent(RateLimit.State state, long now) {
        state.bugsAt.add(now);
    }

    static final class State {
        public long statsAt;
        public List<Long> errorsAt = new ArrayList<>();
        public Map<String, Long> errorHashes = new LinkedHashMap<>();
        public List<Long> bugsAt = new ArrayList<>();

        RateLimit.State sanitised() {
            if (this.errorsAt == null) {
                this.errorsAt = new ArrayList<>();
            }

            if (this.errorHashes == null) {
                this.errorHashes = new LinkedHashMap<>();
            }

            if (this.bugsAt == null) {
                this.bugsAt = new ArrayList<>();
            }

            return this;
        }
    }
}
