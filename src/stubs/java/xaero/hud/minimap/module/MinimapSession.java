package xaero.hud.minimap.module;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import xaero.hud.minimap.world.container.MinimapWorldRootContainer;

public interface MinimapSession {
    WorldManager getWorldManager();
    DimensionHelper getDimensionHelper();

    interface WorldManager {
        MinimapWorldRootContainer getAutoRootContainer();
    }

    interface DimensionHelper {
        String getDimensionDirectoryName(ResourceKey<Level> dimension);
    }
}
