package com.ip762.paleshadow.client;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = PaleShadowMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PaleShadowClient {
    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
                ModEntities.PALE_RIVAL.get(),
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/pale_rival.png"))
        );
        event.registerEntityRenderer(
                ModEntities.SHADOW_SCOUT.get(),
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/shadow_scout.png"))
        );
        event.registerEntityRenderer(
                ModEntities.NIGHT_PILFERER.get(),
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/night_pilferer.png"))
        );
        event.registerEntityRenderer(
                ModEntities.ENCLAVE_WARDEN.get(),
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/enclave_warden.png"))
        );
    }

    private PaleShadowClient() {}
}
