package journeymap.api.v2.client;

import journeymap.api.v2.common.waypoint.Waypoint;

public interface IClientAPI {
    void addWaypoint(String modId, Waypoint waypoint);
}
