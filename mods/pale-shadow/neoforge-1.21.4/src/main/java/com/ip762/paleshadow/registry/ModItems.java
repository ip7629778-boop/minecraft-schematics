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
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(PaleShadowMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PaleShadowMod.MOD_ID);

    public static final DeferredItem<BlockItem> DECOY_CHEST = ITEMS.registerSimpleBlockItem(ModBlocks.DECOY_CHEST);

    public static final DeferredItem<Item> CALLING_CARD = ITEMS.registerItem(
            "calling_card",
            Item::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<TrackerCompassItem> TRACKER_COMPASS = ITEMS.registerItem(
            "tracker_compass",
            TrackerCompassItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)
    );

    public static final DeferredItem<WardLockItem> WARD_LOCK = ITEMS.registerItem(
            "ward_lock",
            WardLockItem::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
    );

    public static final DeferredItem<EnderSnareItem> ENDER_SNARE = ITEMS.registerItem(
            "ender_snare",
            EnderSnareItem::new,
            new Item.Properties().stacksTo(8).rarity(Rarity.RARE)
    );

    public static final DeferredItem<Item> PALE_MASK = ITEMS.registerItem(
            "pale_mask",
            Item::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
    );

    public static final DeferredItem<BanishmentSealItem> BANISHMENT_SEAL = ITEMS.registerItem(
            "banishment_seal",
            BanishmentSealItem::new,
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
    );

    public static final DeferredItem<Item> PALE_RIVAL_SPAWN_EGG = ITEMS.registerItem(
            "pale_rival_spawn_egg",
            props -> new SpawnEggItem(ModEntities.PALE_RIVAL.get(), props),
            new Item.Properties()
    );

    public static final DeferredItem<Item> SHADOW_SCOUT_SPAWN_EGG = ITEMS.registerItem(
            "shadow_scout_spawn_egg",
            props -> new SpawnEggItem(ModEntities.SHADOW_SCOUT.get(), props),
            new Item.Properties()
    );

    public static final DeferredItem<Item> NIGHT_PILFERER_SPAWN_EGG = ITEMS.registerItem(
            "night_pilferer_spawn_egg",
            props -> new SpawnEggItem(ModEntities.NIGHT_PILFERER.get(), props),
            new Item.Properties()
    );

    public static final DeferredItem<Item> ENCLAVE_WARDEN_SPAWN_EGG = ITEMS.registerItem(
            "enclave_warden_spawn_egg",
            props -> new SpawnEggItem(ModEntities.ENCLAVE_WARDEN.get(), props),
            new Item.Properties()
    );

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PALE_SHADOW_TAB = CREATIVE_TABS.register(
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

    private ModItems() {
    }
}
