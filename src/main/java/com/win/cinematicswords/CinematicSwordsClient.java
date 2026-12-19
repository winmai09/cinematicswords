package com.win.cinematicswords;

import com.win.cinematicswords.client.CinematicClientState;
import com.win.cinematicswords.client.CinematicHudRenderer;
import com.win.cinematicswords.network.CutscenePayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class CinematicSwordsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(CutscenePayload.ID, (payload, context) -> {
            context.client().execute(() -> CinematicClientState.handlePacket(payload));
        });
        ClientTickEvents.END_CLIENT_TICK.register(CinematicClientState::tick);
        HudRenderCallback.EVENT.register(CinematicHudRenderer::render);
    }
}
