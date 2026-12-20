package ua.cpg;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;

final class RadiusPreview {
    private static final int MAX_REACH = 100;
    private static final int DURATION_TICKS = 100;
    private static final double SPACING = 1.5;
    private static final int MAX_PER_EDGE = 96;
    private static int radius;
    private static int ticksLeft;

    private RadiusPreview() {
    }

    static boolean withinReach(int blocks) {
        return blocks > 0 && blocks <= MAX_REACH;
    }

    static int maxReach() {
        return MAX_REACH;
    }

    static boolean showing() {
        return ticksLeft > 0;
    }

    static void show(int blocks) {
        if (!withinReach(blocks)) {
            ticksLeft = 0;
        } else {
            radius = blocks;
            ticksLeft = DURATION_TICKS;
        }
    }

    static void stop() {
        ticksLeft = 0;
    }

    static void tick() {
        if (ticksLeft > 0) {
            ticksLeft--;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (minecraft.level != null && player != null) {
                double centreX = Math.floor(player.getX()) + 0.5;
                double centreZ = Math.floor(player.getZ()) + 0.5;
                double y = player.getY() + 0.1;
                int steps = Math.min(MAX_PER_EDGE, Math.max(2, (int)(radius * 2 / SPACING)));

                for (int i = 0; i <= steps; i++) {
                    double along = -radius + radius * 2.0 * i / steps;
                    mark(minecraft, centreX + along, y, centreZ - radius);
                    mark(minecraft, centreX + along, y, centreZ + radius);
                    mark(minecraft, centreX - radius, y, centreZ + along);
                    mark(minecraft, centreX + radius, y, centreZ + along);
                }
            } else {
                ticksLeft = 0;
            }
        }
    }

    private static void mark(Minecraft minecraft, double x, double y, double z) {
        minecraft.level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.0, 0.0);
    }
}
