package xaero.hud.minimap.world.container;

import net.minecraft.resources.Identifier;
import xaero.common.minimap.waypoints.Waypoint;

public interface MinimapWorldContainer {
    ThirdPartyWaypointManager getThirdPartyWaypointManager();

    interface ThirdPartyWaypointManager {
        WaypointSet get(Identifier id);
    }

    interface WaypointSet {
        void add(String key, Waypoint waypoint);
    }
}
