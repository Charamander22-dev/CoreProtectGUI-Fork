package ua.cpg;

import journeymap.api.v2.common.waypoint.Waypoint;
import journeymap.api.v2.common.waypoint.WaypointFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

final class JourneyMapWaypoints {
    private static final String MOD_ID = "coreprotectgui";

    private JourneyMapWaypoints() {
    }

    static boolean create(Row row) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return false;
        }

        CoProtParser.Location at = row.location();
        BlockPos pos = new BlockPos(at.x(), at.y(), at.z());
        String name = Waypoints.name(row);
        Waypoint waypoint = WaypointFactory.createWaypoint("coreprotectgui", pos, name, minecraft.level.dimension(), false);
        waypoint.setColor(ActionColours.of(row.entry()) & 16777215);
        if (JourneyMapPlugin.api == null) {
            return false;
        }

        JourneyMapPlugin.api.addWaypoint("coreprotectgui", waypoint);
        return true;
    }
}
