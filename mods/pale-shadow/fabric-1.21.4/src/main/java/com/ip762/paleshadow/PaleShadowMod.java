package com.ip762.paleshadow;

import com.ip762.paleshadow.command.PaleShadowCommands;
import com.ip762.paleshadow.director.RivalDirector;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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

        // If a player dies during a Hollow Enclave invasion, grant a 1-day Reinforce Window
        // (with occasional creepy 1-2 punch scare appearances!)
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (entity instanceof ServerPlayer player && player.serverLevel().dimension() == Level.OVERWORLD) {
                RivalDirector.onPlayerDied(player, damageSource);
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                PaleShadowCommands.register(dispatcher)
        );

        LOGGER.info("Pale Shadow initialized — the Hollow Enclave awaits.");
    }
}
