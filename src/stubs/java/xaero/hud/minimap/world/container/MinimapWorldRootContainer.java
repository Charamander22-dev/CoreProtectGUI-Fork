package xaero.hud.minimap.world.container;

public interface MinimapWorldRootContainer extends MinimapWorldContainer {
    PathLike getPath();
    MinimapWorldContainer addSubContainer(Object path);

    interface PathLike {
        Object resolve(String part);
    }
}
