package com.win.cinematicswords;

import com.win.cinematicswords.network.CutscenePayload;
import com.win.cinematicswords.registry.ModItemGroups;
import com.win.cinematicswords.registry.ModItems;
import com.win.cinematicswords.server.CutsceneManager;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CinematicSwordsMod implements ModInitializer {
    public static final String MOD_ID = "cinematicswords";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(CutscenePayload.ID, CutscenePayload.CODEC);
        ModItems.register();
        ModItemGroups.register();
        CutsceneManager.register();
        LOGGER.info("[Cinematic Swords] Initialized 4 legendary animated swords with 10-12s cutscenes!");
    }
}
