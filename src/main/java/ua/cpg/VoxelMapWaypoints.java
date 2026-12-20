package ua.cpg;

import com.mamiyaotaru.voxelmap.VoxelConstants;
import com.mamiyaotaru.voxelmap.VoxelMap;
import com.mamiyaotaru.voxelmap.WaypointManager;
import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import com.mamiyaotaru.voxelmap.util.Waypoint;
import java.util.TreeSet;
import net.minecraft.client.Minecraft;

final class VoxelMapWaypoints {
    private VoxelMapWaypoints() {
    }

    static boolean create(Row row) {
        Minecraft minecraft = Minecraft.getInstance();
        VoxelMap voxelMap = VoxelConstants.getVoxelMapInstance();
        if (minecraft.level != null && voxelMap != null) {
            WaypointManager manager = voxelMap.getWaypointManager();
            TreeSet<DimensionContainer> dimensions = new TreeSet<>();
            dimensions.add(voxelMap.getDimensionManager().getDimensionContainerByWorld(minecraft.level));
            CoProtParser.Location at = row.location();
            int rgb = ActionColours.of(row.entry());
            manager.addWaypoint(
                new Waypoint(
                    Waypoints.name(row),
                    at.x(),
                    at.z(),
                    at.y(),
                    true,
                    (rgb >> 16 & 0xFF) / 255.0F,
                    (rgb >> 8 & 0xFF) / 255.0F,
                    (rgb & 0xFF) / 255.0F,
                    "",
                    manager.getCurrentSubworldDescriptor(false),
                    dimensions
                )
            );
            return true;
        } else {
            return false;
        }
    }
}
