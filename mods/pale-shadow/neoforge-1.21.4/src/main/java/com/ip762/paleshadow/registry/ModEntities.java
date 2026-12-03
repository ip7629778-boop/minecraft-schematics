package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.entity.EnclaveWardenEntity;
import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, PaleShadowMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<PaleRivalEntity>> PALE_RIVAL =
            ENTITY_TYPES.register("pale_rival", registryName -> EntityType.Builder.of(PaleRivalEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.98f)
                    .clientTrackingRange(12)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, registryName)));

    public static final DeferredHolder<EntityType<?>, EntityType<ShadowScoutEntity>> SHADOW_SCOUT =
            ENTITY_TYPES.register("shadow_scout", registryName -> EntityType.Builder.of(ShadowScoutEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(12)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, registryName)));

    public static final DeferredHolder<EntityType<?>, EntityType<NightPilfererEntity>> NIGHT_PILFERER =
            ENTITY_TYPES.register("night_pilferer", registryName -> EntityType.Builder.of(NightPilfererEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.85f)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, registryName)));

    public static final DeferredHolder<EntityType<?>, EntityType<EnclaveWardenEntity>> ENCLAVE_WARDEN =
            ENTITY_TYPES.register("enclave_warden", registryName -> EntityType.Builder.of(EnclaveWardenEntity::new, MobCategory.MONSTER)
                    .sized(0.68f, 2.05f)
                    .clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, registryName)));

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(PALE_RIVAL.get(), PaleRivalEntity.createAttributes().build());
            event.put(SHADOW_SCOUT.get(), ShadowScoutEntity.createAttributes().build());
            event.put(NIGHT_PILFERER.get(), NightPilfererEntity.createAttributes().build());
            event.put(ENCLAVE_WARDEN.get(), EnclaveWardenEntity.createAttributes().build());
        });
    }

    private ModEntities() {
    }
}
