package com.ip762.paleshadow.client;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.registry.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class PaleShadowClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(
                ModEntities.PALE_RIVAL,
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/pale_rival.png"))
        );
        EntityRendererRegistry.register(
                ModEntities.SHADOW_SCOUT,
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/shadow_scout.png"))
        );
        EntityRendererRegistry.register(
                ModEntities.NIGHT_PILFERER,
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/night_pilferer.png"))
        );
        EntityRendererRegistry.register(
                ModEntities.ENCLAVE_WARDEN,
                ctx -> new PaleHumanoidRenderer<>(ctx, PaleShadowMod.id("textures/entity/enclave_warden.png"))
        );
    }
}
