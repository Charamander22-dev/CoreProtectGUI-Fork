package ua.cpg;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Highlights {
    private static final float HUE_GREEN = 0.33333334F;
    private static final float FADE_TAIL = 0.25F;
    private static final int BOX_ALPHA = 70;
    private static final int GHOST_ALPHA = 130;
    private static final float GHOST_SCALE = 1.008F;
    private static final List<Direction> FACES = faces();
    private static List<Highlights.Marker> markers = List.of();
    private static boolean enabled;
    private static long shownAt;
    private static long lifetimeMillis;
    private static WeakReference<Level> shownIn = new WeakReference<>(null);
    private static boolean hooked;
    private static boolean allElsewhere;

    private Highlights() {
    }

    private static List<Direction> faces() {
        Direction[] all = Arrays.copyOf(Direction.values(), Direction.values().length + 1);
        return Collections.unmodifiableList(Arrays.asList(all));
    }

    public static void hooked() {
        hooked = true;
    }

    public static boolean supported() {
        return hooked;
    }

    public static float remaining() {
        if (enabled && lifetimeMillis > 0L) {
            long elapsed = System.currentTimeMillis() - shownAt;
            return Math.max(0.0F, 1.0F - (float)elapsed / (float)lifetimeMillis);
        } else {
            return 0.0F;
        }
    }

    public static int secondsLeft() {
        return Math.round(remaining() * (float)lifetimeMillis / 1000.0F);
    }

    private static boolean live() {
        if (enabled && Minecraft.getInstance().level != shownIn.get()) {
            clear();
        }

        return enabled && !markers.isEmpty() && Config.get().highlightBlocks;
    }

    private static float strength(float left) {
        return left >= 0.25F ? 1.0F : 0.24F + left / 0.25F * 0.76F;
    }

    private static int tintOf(Highlights.Marker marker, float left) {
        return Config.get().highlightFadeColour ? ActionColours.hsvToRgb(left * 0.33333334F, 0.85F, 1.0F) : marker.colour() & 16777215;
    }

    public static void drawGizmos() {
        HighlightStyle style = HighlightStyle.now();
        if (live() && style.isGizmo()) {
            float left = remaining();
            if (left <= 0.0F) {
                clear();
            } else {
                float strength = strength(left);
                boolean throughWalls = Config.get().highlightThroughWalls && !Highlights.Iris.shaderPackInUse();
                int strokeAlpha = Math.round(255.0F * strength);
                int fillAlpha = Math.round(70.0F * strength);

                for (Highlights.Marker marker : markers) {
                    int tint = tintOf(marker, left);
                    GizmoStyle gizmo = style == HighlightStyle.GHOST_BOX
                        ? GizmoStyle.strokeAndFill(strokeAlpha << 24 | tint, 1.0F, fillAlpha << 24 | tint)
                        : GizmoStyle.stroke(strokeAlpha << 24 | tint);
                    GizmoProperties properties = Gizmos.cuboid(marker.pos(), gizmo);
                    if (throughWalls) {
                        properties.setAlwaysOnTop();
                    }
                }
            }
        }
    }

    public static void drawGhostBlocks(Vec3 camera, PoseStack poseStack, SubmitNodeCollector collector) {
        if (live() && HighlightStyle.now().drawsBlock()) {
            float left = remaining();
            if (left <= 0.0F) {
                clear();
            } else {
                Minecraft client = Minecraft.getInstance();
                if (client.getModelManager() != null) {
                    BlockStateModelSet models = client.getModelManager().getBlockStateModelSet();
                    RenderType renderType = RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS);
                    int alpha = Math.round(130.0F * strength(left));

                    for (Highlights.Marker marker : markers) {
                        if (marker.state() != null) {
                            BlockStateModel model = models.get(marker.state());
                            if (model != null) {
                                List<BlockStateModelPart> parts = new ArrayList<>();
                                model.collectParts(RandomSource.create(marker.pos().asLong()), parts);
                                if (!parts.isEmpty()) {
                                    int tint = tintOf(marker, left);
                                    int colour = ARGB.color(alpha, blend(255, ARGB.red(tint)), blend(255, ARGB.green(tint)), blend(255, ARGB.blue(tint)));
                                    poseStack.pushPose();
                                    poseStack.translate(
                                        marker.pos().getX() - camera.x + 0.5, marker.pos().getY() - camera.y + 0.5, marker.pos().getZ() - camera.z + 0.5
                                    );
                                    poseStack.scale(1.008F, 1.008F, 1.008F);
                                    poseStack.translate(-0.5, -0.5, -0.5);
                                    collector.submitCustomGeometry(poseStack, renderType, (pose, consumer) -> {
                                        QuadInstance instance = new QuadInstance();
                                        instance.setLightCoords(15728880);
                                        instance.setOverlayCoords(OverlayTexture.NO_OVERLAY);
                                        instance.setColor(colour);

                                        for (BlockStateModelPart part : parts) {
                                            for (Direction face : FACES) {
                                                for (BakedQuad quad : part.getQuads(face)) {
                                                    consumer.putBakedQuad(pose, quad, instance);
                                                }
                                            }
                                        }
                                    });
                                    poseStack.popPose();
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static int blend(int white, int tinted) {
        return tinted + (white - tinted) * 3 / 5;
    }

    public static boolean isEnabled() {
        return enabled && remaining() > 0.0F;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
        if (!value) {
            markers = List.of();
        }
    }

    public static void clear() {
        markers = List.of();
        enabled = false;
    }

    public static void show(List<Row> rows) {
        Telemetry.count("highlight");
        long cutoff = Config.get().highlightHours * 3600L;
        List<Highlights.Marker> built = new ArrayList<>();
        Level level = Minecraft.getInstance().level;
        String here = level == null ? null : level.dimension().identifier().toString();
        int elsewhere = 0;

        for (Row row : rows) {
            if (row.hasLocation() && row.secondsAgo() <= cutoff) {
                if (Names.elsewhere(row.location().world(), here)) {
                    elsewhere++;
                } else {
                    built.add(
                        new Highlights.Marker(
                            new BlockPos(row.location().x(), row.location().y(), row.location().z()), ActionColours.of(row.entry()), blockStateOf(row)
                        )
                    );
                }
            }
        }

        markers = List.copyOf(built);
        allElsewhere = built.isEmpty() && elsewhere > 0;
        shownIn = new WeakReference<>(level);
        enabled = !built.isEmpty();
        shownAt = System.currentTimeMillis();
        lifetimeMillis = Config.get().highlightSeconds * 1000L;
    }

    private static BlockState blockStateOf(Row row) {
        try {
            ItemStack stack = row.icon();
            if (stack.isEmpty()) {
                return null;
            }

            Block block = Block.byItem(stack.getItem());
            return block == Blocks.AIR ? null : block.defaultBlockState();
        } catch (RuntimeException e) {
            return null;
        }
    }

    public static boolean allElsewhere() {
        return allElsewhere;
    }

    public static int count() {
        return markers.size();
    }

    private static final class Iris {
        private static final Object API;
        private static final Method IN_USE;

        static boolean shaderPackInUse() {
            if (IN_USE == null) {
                return false;
            }

            try {
                return (Boolean)IN_USE.invoke(API);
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

    private record Marker(BlockPos pos, int colour, BlockState state) {
    }
}
