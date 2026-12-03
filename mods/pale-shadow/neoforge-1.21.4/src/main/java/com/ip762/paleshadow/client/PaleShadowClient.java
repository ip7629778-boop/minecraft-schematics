package com.ip762.paleshadow.client;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = PaleShadowMod.MOD_ID, value = Dist.CLIENT)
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

    private PaleShadowClient() {
    }
}
