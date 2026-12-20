package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.util.Waypoint;

public interface WaypointManager {
    void addWaypoint(Waypoint waypoint);
    String getCurrentSubworldDescriptor(boolean current);
}
