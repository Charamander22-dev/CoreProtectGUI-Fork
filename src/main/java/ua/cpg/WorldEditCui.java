package ua.cpg;

import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.slf4j.LoggerFactory;

public final class WorldEditCui {
    public static final String PROTOCOL = "4";
    public static final String HELLO = "v|4";
    private static final long PREVIEW_MILLIS = 3000L;
    private static final boolean OWN_CUI = Platform.isModLoaded("worldeditcui");
    private static final WorldEditCui.Selection selection = new WorldEditCui.Selection();
    private static WorldEditCui.Transport transport;
    private static boolean hooked;
    private static boolean helloSent;
    private static long previewUntil;
    private static WeakReference<Level> seenIn = new WeakReference<>(null);

    private WorldEditCui() {
    }

    public static void use(WorldEditCui.Transport lent) {
        transport = lent;
    }

    public static void hooked() {
        hooked = true;
    }

    public static void acceptRaw(String line) {
        sync();
        selection.acceptRaw(line);
    }

    public static void attachToLibrary(Consumer<Object> send, Predicate<Object> canSend) {
        try {
            Class<?> handlers = Class.forName("org.enginehub.worldeditcui.protocol.CUIPacketHandler");
            Class<?> packet = Class.forName("org.enginehub.worldeditcui.protocol.CUIPacket");
            Method multi = packet.getMethod("multi");
            Method type = packet.getMethod("eventType");
            Method args = packet.getMethod("args");
            BiConsumer<Object, Object> listener = (message, context) -> {
                try {
                    if (!(Boolean)multi.invoke(message)) {
                        sync();
                        selection.accept((String)type.invoke(message), (List<String>)args.invoke(message));
                    }
                } catch (ReflectiveOperationException | RuntimeException var6x) {
                }
            };
            handlers.getMethod("registerClientboundHandler", BiConsumer.class).invoke(handlers.getMethod("instance").invoke(null), listener);
            Object channel = packet.getField("TYPE").get(null);
            Object hello = packet.getConstructor(String.class, String[].class).newInstance("v", new String[]{"4"});
            transport = new WorldEditCui.Transport(() -> canSend.test(channel), () -> send.accept(hello));
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            LoggerFactory.getLogger("coreprotectgui").warn("[CPG] WorldEdit selection unavailable: {}", e.toString());
        }
    }

    static void request() {
        sync();
        if (!OWN_CUI && !helloSent && transport != null && transport.canSend().getAsBoolean()) {
            transport.hello().run();
            helloSent = true;
        }
    }

    static int[] bounds() {
        sync();
        return selection.bounds();
    }

    static String describe() {
        int[] b = bounds();
        if (b == null) {
            return null;
        }

        long w = b[3] - b[0] + 1L;
        long h = b[4] - b[1] + 1L;
        long d = b[5] - b[2] + 1L;
        String size = Lang.str("cpg.commands.radius.worldedit.size", String.valueOf(w), String.valueOf(h), String.valueOf(d), String.valueOf(w * h * d));
        return selection.exact() ? size : size + " " + Lang.str("cpg.commands.radius.worldedit.bounds");
    }

    static boolean previewable() {
        return (hooked || OWN_CUI) && bounds() != null;
    }

    static void preview() {
        previewUntil = previewable() ? System.currentTimeMillis() + 3000L : 0L;
    }

    static boolean previewing() {
        return System.currentTimeMillis() < previewUntil;
    }

    public static void drawGizmos() {
        Screen screen = Mc.screen();
        if (!OWN_CUI && (screen instanceof RadiusPickScreen || screen instanceof FilterCommandScreen || previewing())) {
            int[] b = bounds();
            if (b != null) {
                AABB box = new AABB(b[0], b[1], b[2], b[3] + 1, b[4] + 1, b[5] + 1).inflate(0.01);
                GizmoProperties properties = Gizmos.cuboid(box, GizmoStyle.stroke(Theme.now().accentSolid()));
                if (Config.get().highlightThroughWalls && !WorldEditCui.Iris.shaderPackInUse()) {
                    properties.setAlwaysOnTop();
                }
            }
        }
    }

    private static void sync() {
        Level level = Minecraft.getInstance().level;
        if (level != seenIn.get()) {
            selection.clear();
            helloSent = false;
            seenIn = new WeakReference<>(level);
        }
    }

    private static final class Iris {
        private static final Object API;
        private static final Method IN_USE;

        static boolean shaderPackInUse() {
            try {
                return IN_USE != null && (Boolean)IN_USE.invoke(API);
            } catch (ReflectiveOperationException | RuntimeException e) {
                return false;
            }
        }

        static {
            Object api = null;
            Method inUse = null;

            try {
                Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = type.getMethod("getInstance").invoke(null);
                inUse = type.getMethod("isShaderPackInUse");
            } catch (ReflectiveOperationException | LinkageError var3) {
            }

            API = api;
            IN_USE = inUse;
        }
    }

    static final class Selection {
        private String shape = "";
        private final Map<Integer, int[]> points = new HashMap<>();
        private final Map<Integer, int[]> flat = new HashMap<>();
        private int[] heights;
        private int[] centre;
        private int[] radii;
        private double[] cylinder;

        void acceptRaw(String line) {
            if (line != null && !line.isEmpty() && !line.startsWith("+")) {
                String[] parts = line.split("\\|", -1);
                this.accept(parts[0], Arrays.asList(parts).subList(1, parts.length));
            }
        }

        void accept(String type, List<String> args) {
            try {
                switch (type) {
                    case "s":
                        this.clear();
                        this.shape = args.get(0);
                        break;
                    case "p":
                        this.points.put(whole(args, 0), new int[]{whole(args, 1), whole(args, 2), whole(args, 3)});
                        break;
                    case "p2":
                        this.flat.put(whole(args, 0), new int[]{whole(args, 1), whole(args, 2)});
                        break;
                    case "mm":
                        this.heights = new int[]{whole(args, 0), whole(args, 1)};
                        break;
                    case "e":
                        int[] value = new int[]{whole(args, 1), whole(args, 2), whole(args, 3)};
                        if (whole(args, 0) == 0) {
                            this.centre = value;
                        } else {
                            this.radii = value;
                        }
                        break;
                    case "cyl":
                        this.cylinder = new double[]{real(args, 0), real(args, 1), real(args, 2), real(args, 3), real(args, 4)};
                }
            } catch (RuntimeException var6) {
            }
        }

        void clear() {
            this.shape = "";
            this.points.clear();
            this.flat.clear();
            this.heights = null;
            this.centre = null;
            this.radii = null;
            this.cylinder = null;
        }

        boolean exact() {
            return this.shape.equals("cuboid");
        }

        int[] bounds() {
            switch (this.shape) {
                case "cuboid":
                    return this.points.containsKey(0) && this.points.containsKey(1) ? around(this.points.values()) : null;
                case "polyhedron":
                    return this.points.isEmpty() ? null : around(this.points.values());
                case "polygon2d":
                    if (!this.flat.isEmpty() && this.heights != null) {
                        int[] b = around(this.flat.values().stream().map(p -> new int[]{p[0], 0, p[1]}).toList());
                        b[1] = Math.min(this.heights[0], this.heights[1]);
                        b[4] = Math.max(this.heights[0], this.heights[1]);
                        return b;
                    }

                    return null;
                case "ellipsoid":
                    return this.centre != null && this.radii != null
                        ? new int[]{
                            this.centre[0] - this.radii[0],
                            this.centre[1] - this.radii[1],
                            this.centre[2] - this.radii[2],
                            this.centre[0] + this.radii[0],
                            this.centre[1] + this.radii[1],
                            this.centre[2] + this.radii[2]
                        }
                        : null;
                case "cylinder":
                    return this.cylinder != null && this.heights != null
                        ? new int[]{
                            (int)Math.ceil(this.cylinder[0] - this.cylinder[3]),
                            Math.min(this.heights[0], this.heights[1]),
                            (int)Math.ceil(this.cylinder[2] - this.cylinder[4]),
                            (int)Math.floor(this.cylinder[0] + this.cylinder[3]),
                            Math.max(this.heights[0], this.heights[1]),
                            (int)Math.floor(this.cylinder[2] + this.cylinder[4])
                        }
                        : null;
                default:
                    return null;
            }
        }

        private static int[] around(Collection<int[]> corners) {
            int[] b = new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};

            for (int[] c : corners) {
                for (int axis = 0; axis < 3; axis++) {
                    b[axis] = Math.min(b[axis], c[axis]);
                    b[axis + 3] = Math.max(b[axis + 3], c[axis]);
                }
            }

            return b;
        }

        private static int whole(List<String> args, int index) {
            return Integer.parseInt(args.get(index).strip());
        }

        private static double real(List<String> args, int index) {
            return Double.parseDouble(args.get(index).strip());
        }
    }

    public record Transport(BooleanSupplier canSend, Runnable hello) {
    }
}
