package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.item.BanishmentSealItem;
import com.ip762.paleshadow.item.EnderSnareItem;
import com.ip762.paleshadow.item.TrackerCompassItem;
import com.ip762.paleshadow.item.WardLockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, PaleShadowMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PaleShadowMod.MOD_ID);

    public static final RegistryObject<Item> DECOY_CHEST = ITEMS.register("decoy_chest", () -> new BlockItem(ModBlocks.DECOY_CHEST.get(), new Item.Properties()));
    public static final RegistryObject<Item> CALLING_CARD = ITEMS.register("calling_card", () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> TRACKER_COMPASS = ITEMS.register("tracker_compass", () -> new TrackerCompassItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> WARD_LOCK = ITEMS.register("ward_lock", () -> new WardLockItem(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> ENDER_SNARE = ITEMS.register("ender_snare", () -> new EnderSnareItem(new Item.Properties().stacksTo(8).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PALE_MASK = ITEMS.register("pale_mask", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BANISHMENT_SEAL = ITEMS.register("banishment_seal", () -> new BanishmentSealItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<Item> PALE_RIVAL_SPAWN_EGG = ITEMS.register("pale_rival_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.PALE_RIVAL, 0x1A1E22, 0xE09F3E, new Item.Properties()));
    public static final RegistryObject<Item> SHADOW_SCOUT_SPAWN_EGG = ITEMS.register("shadow_scout_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.SHADOW_SCOUT, 0x14171A, 0x6DD19C, new Item.Properties()));
    public static final RegistryObject<Item> NIGHT_PILFERER_SPAWN_EGG = ITEMS.register("night_pilferer_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.NIGHT_PILFERER, 0x101316, 0xA855F7, new Item.Properties()));
    public static final RegistryObject<Item> ENCLAVE_WARDEN_SPAWN_EGG = ITEMS.register("enclave_warden_spawn_egg", () -> new ForgeSpawnEggItem(ModEntities.ENCLAVE_WARDEN, 0x20242A, 0xCBD5E1, new Item.Properties()));

    public static final RegistryObject<CreativeModeTab> PALE_SHADOW_TAB = CREATIVE_TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.paleshadow.main"))
                    .icon(() -> new ItemStack(PALE_MASK.get()))
                    .displayItems((params, output) -> {
                        output.accept(CALLING_CARD.get());
                        output.accept(TRACKER_COMPASS.get());
                        output.accept(WARD_LOCK.get());
                        output.accept(DECOY_CHEST.get());
                        output.accept(ENDER_SNARE.get());
                        output.accept(PALE_MASK.get());
                        output.accept(BANISHMENT_SEAL.get());
                        output.accept(PALE_RIVAL_SPAWN_EGG.get());
                        output.accept(SHADOW_SCOUT_SPAWN_EGG.get());
                        output.accept(NIGHT_PILFERER_SPAWN_EGG.get());
                        output.accept(ENCLAVE_WARDEN_SPAWN_EGG.get());
                    })
                    .build()
    );

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
    }

    private ModItems() {}
}
