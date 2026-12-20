package ua.cpg.loader;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.ClientStopping;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.EndTick;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.BeforeGizmos;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.CollectSubmits;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import ua.cpg.ChatDockOverlay;
import ua.cpg.Config;
import ua.cpg.CoreProtectGui;
import ua.cpg.Highlights;
import ua.cpg.Platform;
import ua.cpg.WorldEditCui;

public final class FabricEntry implements ClientModInitializer {
    public void onInitializeClient() {
        CoreProtectGui.registerKeys(KeyMappingHelper::registerKeyMapping);
        LevelRenderEvents.BEFORE_GIZMOS.register((BeforeGizmos)context -> {
            Highlights.drawGizmos();
            WorldEditCui.drawGizmos();
        });
        LevelRenderEvents.COLLECT_SUBMITS
            .register(
                (CollectSubmits)context -> Highlights.drawGhostBlocks(
                    context.levelState().cameraRenderState.pos, context.poseStack(), context.submitNodeCollector()
                )
            );
        Highlights.hooked();
        WorldEditCui.hooked();
        if (Platform.isModLoaded("worldeditcui_protocol")) {
            WorldEditCui.attachToLibrary(payload -> ClientPlayNetworking.send((CustomPacketPayload)payload), type -> ClientPlayNetworking.canSend((Type)type));
        } else {
            PayloadTypeRegistry.clientboundPlay().register(CuiPayload.TYPE, CuiPayload.CODEC);
            PayloadTypeRegistry.serverboundPlay().register(CuiPayload.TYPE, CuiPayload.CODEC);
            ClientPlayNetworking.registerGlobalReceiver(CuiPayload.TYPE, (payload, context) -> WorldEditCui.acceptRaw(payload.text()));
            WorldEditCui.use(
                new WorldEditCui.Transport(() -> ClientPlayNetworking.canSend(CuiPayload.TYPE), () -> ClientPlayNetworking.send(new CuiPayload("v|4")))
            );
        }

        ClientReceiveMessageEvents.ALLOW_GAME.register(CoreProtectGui::onGameMessage);
        ClientSendMessageEvents.COMMAND.register(CoreProtectGui::commandSent);
        ClientTickEvents.END_CLIENT_TICK.register((EndTick)client -> CoreProtectGui.tick());
        ClientLifecycleEvents.CLIENT_STOPPING.register((ClientStopping)client -> CoreProtectGui.beforeExit());
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
            if (screen instanceof ChatScreen && Config.get().showChatDock) {
                ChatDockOverlay dock = new ChatDockOverlay(screen, w, h);
                Screens.getWidgets(screen).add(dock);
                ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, dx, dy) -> !dock.mouseScrolled(mx, my, dx, dy));
            }
        });
    }
}
