package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.entity.EnclaveWardenEntity;
import com.ip762.paleshadow.entity.NightPilfererEntity;
import com.ip762.paleshadow.entity.PaleRivalEntity;
import com.ip762.paleshadow.entity.ShadowScoutEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {
    public static final EntityType<PaleRivalEntity> PALE_RIVAL = register(
            "pale_rival",
            EntityType.Builder.of(PaleRivalEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.98f)
                    .clientTrackingRange(12)
    );

    public static final EntityType<ShadowScoutEntity> SHADOW_SCOUT = register(
            "shadow_scout",
            EntityType.Builder.of(ShadowScoutEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(12)
    );

    public static final EntityType<NightPilfererEntity> NIGHT_PILFERER = register(
            "night_pilferer",
            EntityType.Builder.of(NightPilfererEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.85f)
                    .clientTrackingRange(10)
    );

    public static final EntityType<EnclaveWardenEntity> ENCLAVE_WARDEN = register(
            "enclave_warden",
            EntityType.Builder.of(EnclaveWardenEntity::new, MobCategory.MONSTER)
                    .sized(0.68f, 2.05f)
                    .clientTrackingRange(10)
    );

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, PaleShadowMod.id(name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
    }

    public static void registerAll() {
        FabricDefaultAttributeRegistry.register(PALE_RIVAL, PaleRivalEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(SHADOW_SCOUT, ShadowScoutEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(NIGHT_PILFERER, NightPilfererEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(ENCLAVE_WARDEN, EnclaveWardenEntity.createAttributes());
    }

    private ModEntities() {
    }
}
