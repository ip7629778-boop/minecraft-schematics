package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.entity.EnclaveWardenEntity;
import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, PaleShadowMod.MOD_ID);

    public static final RegistryObject<EntityType<PaleRivalEntity>> PALE_RIVAL =
            ENTITY_TYPES.register("pale_rival", () -> EntityType.Builder.of(PaleRivalEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.98f).clientTrackingRange(12).build("pale_rival"));

    public static final RegistryObject<EntityType<ShadowScoutEntity>> SHADOW_SCOUT =
            ENTITY_TYPES.register("shadow_scout", () -> EntityType.Builder.of(ShadowScoutEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f).clientTrackingRange(12).build("shadow_scout"));

    public static final RegistryObject<EntityType<NightPilfererEntity>> NIGHT_PILFERER =
            ENTITY_TYPES.register("night_pilferer", () -> EntityType.Builder.of(NightPilfererEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.85f).clientTrackingRange(10).build("night_pilferer"));

    public static final RegistryObject<EntityType<EnclaveWardenEntity>> ENCLAVE_WARDEN =
            ENTITY_TYPES.register("enclave_warden", () -> EntityType.Builder.of(EnclaveWardenEntity::new, MobCategory.MONSTER)
                    .sized(0.68f, 2.05f).clientTrackingRange(10).build("enclave_warden"));

    public static void register(IEventBus modEventBus) {
        ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(PALE_RIVAL.get(), PaleRivalEntity.createAttributes().build());
            event.put(SHADOW_SCOUT.get(), ShadowScoutEntity.createAttributes().build());
            event.put(NIGHT_PILFERER.get(), NightPilfererEntity.createAttributes().build());
            event.put(ENCLAVE_WARDEN.get(), EnclaveWardenEntity.createAttributes().build());
        });
    }

    private ModEntities() {}
}
