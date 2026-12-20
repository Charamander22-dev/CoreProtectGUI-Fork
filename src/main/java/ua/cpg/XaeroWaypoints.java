package ua.cpg;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.module.MinimapSession;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.world.container.MinimapWorldContainer;
import xaero.hud.minimap.world.container.MinimapWorldRootContainer;

final class XaeroWaypoints {
    private static final Identifier ORIGIN = Identifier.fromNamespaceAndPath("coreprotectgui", "log");

    private XaeroWaypoints() {
    }

    static boolean create(Row row) {
        Minecraft minecraft = Minecraft.getInstance();
        MinimapSession session = (MinimapSession)BuiltInHudModules.MINIMAP.getCurrentSession();
        if (minecraft.level != null && session != null) {
            MinimapWorldRootContainer root = session.getWorldManager().getAutoRootContainer();
            MinimapWorldContainer dimension = root.addSubContainer(
                root.getPath().resolve(session.getDimensionHelper().getDimensionDirectoryName(minecraft.level.dimension()))
            );
            CoProtParser.Location at = row.location();
            WaypointColor[] colours = WaypointColor.values();
            int[] palette = new int[colours.length];

            for (int i = 0; i < colours.length; i++) {
                palette[i] = colours[i].getHex();
            }

            WaypointColor colour = colours[Waypoints.nearest(ActionColours.of(row.entry()), palette)];
            Waypoint waypoint = new Waypoint(at.x(), at.y(), at.z(), Waypoints.name(row), Waypoints.initials(row.entry().cleanActor()), colour);
            dimension.getThirdPartyWaypointManager().get(ORIGIN).add(at.x() + "," + at.y() + "," + at.z(), waypoint);
            return true;
        } else {
            return false;
        }
    }
}
