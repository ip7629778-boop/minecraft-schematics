package com.ip762.paleshadow;

import com.ip762.paleshadow.command.PaleShadowCommands;
import com.ip762.paleshadow.director.RivalDirector;
import com.ip762.paleshadow.registry.ModBlocks;
import com.ip762.paleshadow.registry.ModEntities;
import com.ip762.paleshadow.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PaleShadowMod.MOD_ID)
public class PaleShadowMod {
    public static final String MOD_ID = "paleshadow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public PaleShadowMod(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.register(modEventBus);
        ModEntities.register(modEventBus);
        ModItems.register(modEventBus);

        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
                RivalDirector.onOverworldTick(serverLevel);
            }
        });

        NeoForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.serverLevel().dimension() == Level.OVERWORLD) {
                RivalDirector.onPlayerDied(player, event.getSource());
            }
        });

        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                PaleShadowCommands.register(event.getDispatcher())
        );

        LOGGER.info("Pale Shadow (NeoForge 1.21.4) initialized — the Hollow Enclave awaits.");
    }
}
