package ua.cpg;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class Layout {
    public static final int DEFAULT_WIDTH = 470;
    public static final int WIDEST = 900;
    public static final int NARROWEST = 260;
    public static final int GAP = 4;
    public static final int MARGIN = 4;
    private static final int NONE = Integer.MAX_VALUE;
    private static final int ACTION_MAX = 140;
    private static final int WORLD_MAX = 120;
    private static final int MODE_MAX = 110;
    private static final int PERIOD_MAX = 100;
    private static final int[] FILTER_PREFERRED = new int[]{76, 96, 84, 72, 20, 44, 20};
    private static final int[] FILTER_PREFERRED_NO_WORLD = new int[]{76, 96, 84, 20, 44, 20};
    private static final int[] FILTER_MINIMUM_NO_WORLD = new int[]{44, 52, 56, 20, 32, 20};
    private static final boolean[] FILTER_GROWS_NO_WORLD = new boolean[]{true, true, true, false, false, false};
    private static final int[] FILTER_MAXIMUM_NO_WORLD = new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, 140, 20, 44, 20};
    private static final int[] FILTER_MINIMUM = new int[]{44, 52, 56, 48, 20, 32, 20};
    private static final boolean[] FILTER_GROWS = new boolean[]{true, true, true, true, false, false, false};
    private static final int[] FILTER_MAXIMUM = new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, 140, 120, 20, 44, 20};
    private static final int[] DATA_PREFERRED = new int[]{88, 88, 64, 28, 20, 84, 36, 20};
    private static final int[] DATA_MINIMUM = new int[]{52, 52, 64, 28, 20, 84, 36, 20};
    private static final boolean[] DATA_GROWS = new boolean[]{true, true, true, false, false, true, false, false};
    private static final int[] DATA_MAXIMUM = new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, 100, 28, 20, 110, 36, 20};
    private static final int[] TIME_PREFERRED = new int[]{88, 88, 64, 28, 20};
    private static final int[] TIME_MINIMUM = new int[]{52, 52, 64, 28, 20};
    private static final boolean[] TIME_GROWS = new boolean[]{true, true, true, false, false};
    private static final int[] TIME_MAXIMUM = new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, 100, 28, 20};
    public static final int STACK_ROW = 20;
    public static final int STACK_HEADING = 14;

    private Layout() {
    }

    public static Layout.Controls of(int left, int contentWidth) {
        int start = left + 4;
        int available = contentWidth - 8;
        boolean roomForWorld = fits(available, FILTER_MINIMUM);
        Layout.Slot[] filters = roomForWorld
            ? pack(start, available, FILTER_PREFERRED, FILTER_MINIMUM, FILTER_GROWS, FILTER_MAXIMUM)
            : pack(start, available, FILTER_PREFERRED_NO_WORLD, FILTER_MINIMUM_NO_WORLD, FILTER_GROWS_NO_WORLD, FILTER_MAXIMUM_NO_WORLD);
        Layout.Slot fActor = filters[0];
        Layout.Slot fItem = filters[1];
        Layout.Slot fAction = filters[2];
        Layout.Slot fWorld = roomForWorld ? filters[3] : null;
        Layout.Slot fComparison = filters[roomForWorld ? 4 : 3];
        Layout.Slot fCount = filters[roomForWorld ? 5 : 4];
        Layout.Slot fReset = filters[roomForWorld ? 6 : 5];
        if (fits(available, DATA_MINIMUM)) {
            Layout.Slot[] data = pack(start, available, DATA_PREFERRED, DATA_MINIMUM, DATA_GROWS, DATA_MAXIMUM);
            return new Layout.Controls(
                fActor, fItem, fAction, fWorld, fComparison, fCount, fReset, data[0], data[1], data[2], data[3], data[4], data[5], data[6], data[7], false
            );
        } else {
            Layout.Slot[] time = pack(start, available, TIME_PREFERRED, TIME_MINIMUM, TIME_GROWS, TIME_MAXIMUM);
            int right = left + contentWidth - 4;
            Layout.Slot export = new Layout.Slot(right - 20, 20);
            Layout.Slot format = new Layout.Slot(export.x() - 4 - 36, 36);
            Layout.Slot mode = new Layout.Slot(format.x() - 4 - 84, 84);
            return new Layout.Controls(
                fActor, fItem, fAction, fWorld, fComparison, fCount, fReset, time[0], time[1], time[2], time[3], time[4], mode, format, export, true
            );
        }
    }

    public static Layout.Stacked stacked(int left, int width, int top) {
        return stacked(left, width, top, 14);
    }

    public static Layout.Stacked column(int left, int width, int top) {
        return stacked(left, width, top, 0);
    }

    private static Layout.Stacked stacked(int left, int width, int top, int heading) {
        int y = top;
        int filtersHeading = y;
        y += heading;
        Layout.Slot actor = new Layout.Slot(left, width);
        int actorY = y;
        y += 20;
        Layout.Slot item = new Layout.Slot(left, width);
        int itemY = y;
        y += 20;
        Layout.Slot[] pair = pack(left, width, new int[]{84, 72}, new int[]{56, 48}, new boolean[]{true, true});
        int actionY = y;
        y += 20;
        Layout.Slot[] count = pack(left, width, new int[]{20, 44, 20}, new int[]{20, 32, 20}, new boolean[]{false, true, false});
        int countY = y;
        y += 20;
        int periodHeading = y;
        y += heading;
        Layout.Slot[] range = pack(left, width, new int[]{88, 88}, new int[]{52, 52}, new boolean[]{true, true});
        int fromY = y;
        y += 20;
        Layout.Slot[] period = pack(left, width, new int[]{64, 28, 20}, new int[]{64, 28, 20}, new boolean[]{true, false, false});
        int periodY = y;
        y += 20;
        int viewHeading = y;
        y += heading;
        Layout.Slot[] view = pack(left, width, new int[]{84, 36, 20}, new int[]{84, 36, 20}, new boolean[]{true, false, false});
        int viewY = y;
        Layout.Controls controls = new Layout.Controls(
            actor, item, pair[0], pair[1], count[0], count[1], count[2], range[0], range[1], period[0], period[1], period[2], view[0], view[1], view[2], false
        );
        return new Layout.Stacked(controls, actorY, itemY, actionY, countY, fromY, periodY, viewY, filtersHeading, periodHeading, viewHeading);
    }

    private static boolean fits(int available, int[] minimum) {
        return sum(minimum) + 4 * (minimum.length - 1) <= available;
    }

    private static Layout.Slot[] pack(int start, int available, int[] preferred, int[] minimum, boolean[] grows) {
        int[] unbounded = new int[preferred.length];
        Arrays.fill(unbounded, Integer.MAX_VALUE);
        return pack(start, available, preferred, minimum, grows, unbounded);
    }

    private static Layout.Slot[] pack(int start, int available, int[] preferred, int[] minimum, boolean[] grows, int[] maximum) {
        int[] width = (int[])preferred.clone();
        int slack = available - (sum(preferred) + 4 * (preferred.length - 1));
        if (slack > 0) {
            int given = 0;

            while (given < slack) {
                int before = given;

                for (int i = 0; i < width.length && given < slack; i++) {
                    if (grows[i] && width[i] < maximum[i]) {
                        width[i]++;
                        given++;
                    }
                }

                if (given == before) {
                    break;
                }
            }
        } else if (slack < 0) {
            int taken = 0;

            while (taken < -slack) {
                int before = taken;

                for (int i = 0; i < width.length && taken < -slack; i++) {
                    if (width[i] > minimum[i]) {
                        width[i]--;
                        taken++;
                    }
                }

                if (taken == before) {
                    break;
                }
            }
        }

        Layout.Slot[] slots = new Layout.Slot[width.length];
        int x = start;

        for (int i = 0; i < width.length; i++) {
            slots[i] = new Layout.Slot(x, width[i]);
            x += width[i] + 4;
        }

        return slots;
    }

    private static int sum(int[] values) {
        int total = 0;

        for (int value : values) {
            total += value;
        }

        return total;
    }

    public record Controls(
        Layout.Slot actor,
        Layout.Slot item,
        Layout.Slot action,
        Layout.Slot world,
        Layout.Slot comparison,
        Layout.Slot count,
        Layout.Slot reset,
        Layout.Slot from,
        Layout.Slot to,
        Layout.Slot period,
        Layout.Slot pages,
        Layout.Slot load,
        Layout.Slot mode,
        Layout.Slot format,
        Layout.Slot export,
        boolean wrapped
    ) {
        public List<Layout.Slot> filterRow() {
            List<Layout.Slot> row = new ArrayList<>(List.of(this.actor, this.item, this.action, this.comparison, this.count, this.reset));
            if (this.world != null) {
                row.add(3, this.world);
            }

            return List.copyOf(row);
        }

        public List<Layout.Slot> timeRow() {
            List<Layout.Slot> row = List.of(this.from, this.to, this.period, this.pages, this.load);
            return this.wrapped ? row : concat(row, this.viewRow());
        }

        public List<Layout.Slot> viewRow() {
            return List.of(this.mode, this.format, this.export);
        }

        public List<List<Layout.Slot>> rows() {
            return this.wrapped
                ? List.of(this.filterRow(), List.of(this.from, this.to, this.period, this.pages, this.load), this.viewRow())
                : List.of(this.filterRow(), this.timeRow());
        }

        private static List<Layout.Slot> concat(List<Layout.Slot> first, List<Layout.Slot> second) {
            List<Layout.Slot> all = new ArrayList<>(first);
            all.addAll(second);
            return List.copyOf(all);
        }
    }

    public record Slot(int x, int width) {
        public int right() {
            return this.x + this.width;
        }

        public boolean overlaps(Layout.Slot other) {
            return this.x < other.right() && other.x < this.right();
        }
    }

    public record Stacked(
        Layout.Controls controls,
        int actorY,
        int itemY,
        int actionY,
        int countY,
        int fromY,
        int periodY,
        int viewY,
        int filtersHeadingY,
        int periodHeadingY,
        int viewHeadingY
    ) {
        public List<List<Layout.Slot>> rows() {
            Layout.Controls c = this.controls;
            return List.of(
                List.of(c.actor()),
                List.of(c.item()),
                List.of(c.action(), c.world()),
                List.of(c.comparison(), c.count(), c.reset()),
                List.of(c.from(), c.to()),
                List.of(c.period(), c.pages(), c.load()),
                List.of(c.mode(), c.format(), c.export())
            );
        }

        public List<Integer> rowYs() {
            return List.of(this.actorY, this.itemY, this.actionY, this.countY, this.fromY, this.periodY, this.viewY);
        }
    }
}
