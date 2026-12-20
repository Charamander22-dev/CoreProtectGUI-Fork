package ua.cpg.loader;

import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import ua.cpg.ChatDockOverlay;
import ua.cpg.Config;
import ua.cpg.ConfigScreen;
import ua.cpg.CoreProtectGui;

@Mod("coreprotectgui")
public final class ForgeEntry {
    private static ChatDockOverlay activeDock;

    public ForgeEntry(FMLJavaModLoadingContext context) {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
        RegisterKeyMappingsEvent.BUS.addListener(event -> CoreProtectGui.registerKeys(event::register));
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ConfigScreen(parent)));

        ClientChatReceivedEvent.BUS.addListener(event -> !CoreProtectGui.onGameMessage(event.getMessage(), false));

        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> CoreProtectGui.tick());
        GameShuttingDownEvent.BUS.addListener(event -> CoreProtectGui.beforeExit());

        ScreenEvent.Init.Post.BUS.addListener(event -> {
            if (event.getScreen() instanceof ChatScreen && Config.get().showChatDock) {
                activeDock = new ChatDockOverlay(event.getScreen(), event.getScreen().width, event.getScreen().height);
                event.addListener(activeDock);
            } else {
                activeDock = null;
            }
        });

        ScreenEvent.MouseScrolled.Pre.BUS.addListener(event ->
            event.getScreen() instanceof ChatScreen && activeDock != null
                && activeDock.mouseScrolled(event.getMouseX(), event.getMouseY(), event.getDeltaX(), event.getDeltaY())
        );
    }
}
