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
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(PaleShadowMod.MOD_ID)
public class PaleShadowMod {
    public static final String MOD_ID = "paleshadow";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public PaleShadowMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.register(modEventBus);
        ModEntities.register(modEventBus);
        ModItems.register(modEventBus);

        MinecraftForge.EVENT_BUS.addListener((TickEvent.LevelTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD) {
                RivalDirector.onOverworldTick(serverLevel);
            }
        });

        MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && player.serverLevel().dimension() == Level.OVERWORLD) {
                RivalDirector.onPlayerDied(player, event.getSource());
            }
        });

        MinecraftForge.EVENT_BUS.addListener((RegisterCommandsEvent event) ->
                PaleShadowCommands.register(event.getDispatcher())
        );

        LOGGER.info("Pale Shadow (Forge 1.20.1) initialized — the Hollow Enclave awaits.");
    }
}
