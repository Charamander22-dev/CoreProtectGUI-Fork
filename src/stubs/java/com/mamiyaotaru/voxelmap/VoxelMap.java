package com.mamiyaotaru.voxelmap;

import com.mamiyaotaru.voxelmap.util.DimensionContainer;
import net.minecraft.world.level.Level;

public interface VoxelMap {
    WaypointManager getWaypointManager();
    DimensionManager getDimensionManager();

    interface DimensionManager {
        DimensionContainer getDimensionContainerByWorld(Level level);
    }
}
