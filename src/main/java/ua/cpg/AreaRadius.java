package ua.cpg;

import java.util.LinkedHashMap;
import java.util.Map;

public final class AreaRadius {
    public static final int DEFAULT_SERVER_MAX_RADIUS = 100;

    private AreaRadius() {
    }

    public static AreaRadius.Area cover(int x1, int y1, int z1, int x2, int y2, int z2, int worldMinY, int worldMaxY) {
        int minY = Math.max(Math.min(y1, y2), worldMinY);
        int maxY = Math.min(Math.max(y1, y2), worldMaxY);
        if (minY > maxY) {
            minY = maxY = Math.max(worldMinY, Math.min(Math.min(y1, y2), worldMaxY));
        }

        long boxVolume = times(span(x1, x2) * span(z1, z2), span(minY, maxY));
        int rx = half(x1, x2);
        int rz = half(z1, z2);
        int cx = Math.min(x1, x2) + rx;
        int cz = Math.min(z1, z2) + rz;
        int ry = half(minY, maxY);
        if (ry > 100) {
            int r = Math.max(1, Math.max(rx, rz));
            long side = 2L * r + 1L;
            return new AreaRadius.Area(cx, minY + ry, cz, r, 0, r, true, boxVolume, times(side * side, span(worldMinY, worldMaxY)));
        } else {
            long covered = times((2L * rx + 1L) * (2L * rz + 1L), 2L * ry + 1L);
            return new AreaRadius.Area(cx, minY + ry, cz, rx, ry, rz, false, boxVolume, covered);
        }
    }

    private static long times(long a, long b) {
        long high = Math.multiplyHigh(a, b);
        return high == 0L && a * b >= 0L ? a * b : Long.MAX_VALUE;
    }

    private static long span(int a, int b) {
        return Math.abs((long)a - b) + 1L;
    }

    private static int half(int a, int b) {
        return (int)((Math.abs((long)a - b) + 1L) / 2L);
    }

    public record Area(int cx, int cy, int cz, int rx, int ry, int rz, boolean anyHeight, long boxVolume, long coveredVolume) {
        public long extraVolume() {
            return this.coveredVolume - this.boxVolume;
        }

        public int largestRadius() {
            return this.anyHeight ? Math.max(this.rx, this.rz) : Math.max(this.rx, Math.max(this.ry, this.rz));
        }

        public boolean exceedsDefaultServerLimit() {
            return this.largestRadius() > 100;
        }

        public String radius() {
            return this.anyHeight ? Integer.toString(this.rx) : this.rx + "x" + this.ry + "x" + this.rz;
        }

        public String centre() {
            return this.cx + "," + this.cy + "," + this.cz;
        }

        public String fragment() {
            return "c:" + this.centre() + " r:" + this.radius();
        }

        public AdminCommand.Result command(String verb, Templates.Saved filters) {
            Templates.Saved withArea = this.withRadius(filters);
            Map<String, String> params = new LinkedHashMap<>();
            Templates.params(verb, withArea).forEach((key, value) -> {
                if (key.equals("r")) {
                    params.put("c", this.centre());
                }

                params.put(key, value);
            });
            return AdminCommand.build(verb, params, Templates.hashtags(verb, withArea));
        }

        public String problemKey(String verb, Templates.Saved filters) {
            return CommandRules.problemKey(verb, this.withRadius(filters));
        }

        private Templates.Saved withRadius(Templates.Saved filters) {
            Templates.Saved copy = filters.copy();
            copy.radius = this.radius();
            return copy;
        }
    }
}
