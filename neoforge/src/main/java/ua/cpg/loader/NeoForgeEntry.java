package ua.cpg.loader;

import net.minecraft.client.gui.screens.ChatScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GameShuttingDownEvent;
import ua.cpg.ChatDockOverlay;
import ua.cpg.Config;
import ua.cpg.ConfigScreen;
import ua.cpg.CoreProtectGui;

@Mod(value = "coreprotectgui", dist = Dist.CLIENT)
public final class NeoForgeEntry {
    private static ChatDockOverlay activeDock;

    public NeoForgeEntry(IEventBus modBus, ModContainer container) {
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> CoreProtectGui.registerKeys(event::register));
        container.registerExtensionPoint(IConfigScreenFactory.class, (mc, parent) -> new ConfigScreen(parent));

        NeoForge.EVENT_BUS.addListener(ClientChatReceivedEvent.System.class, event -> {
            boolean keep = CoreProtectGui.onGameMessage(event.getMessage(), event.isOverlay());
            if (!keep) {
                event.setCanceled(true);
            }
        });

        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> CoreProtectGui.tick());
        NeoForge.EVENT_BUS.addListener(GameShuttingDownEvent.class, event -> CoreProtectGui.beforeExit());

        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, event -> {
            if (event.getScreen() instanceof ChatScreen && Config.get().showChatDock) {
                activeDock = new ChatDockOverlay(event.getScreen(), event.getScreen().width, event.getScreen().height);
                event.addListener(activeDock);
            } else {
                activeDock = null;
            }
        });

        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseScrolled.Pre.class, event -> {
            if (event.getScreen() instanceof ChatScreen && activeDock != null) {
                if (activeDock.mouseScrolled(event.getMouseX(), event.getMouseY(), event.getScrollDeltaX(), event.getScrollDeltaY())) {
                    event.setCanceled(true);
                }
            }
        });
    }
}
