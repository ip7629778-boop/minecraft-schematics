package com.ip762.paleshadow;

import com.ip762.paleshadow.command.PaleShadowCommands;
import com.ip762.paleshadow.director.RivalDirector;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PaleShadowMod implements ModInitializer {
    public static final String MOD_ID = "paleshadow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        ModBlocks.registerAll();
        ModEntities.registerAll();
        ModItems.registerAll();

        ServerTickEvents.END_WORLD_TICK.register(level -> {
            if (level.dimension() == Level.OVERWORLD) {
                RivalDirector.onOverworldTick(level);
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PaleShadowCommands.register(dispatcher)
        );

        LOGGER.info("Pale Shadow initialized — the Hollow Enclave awaits.");
    }
}
