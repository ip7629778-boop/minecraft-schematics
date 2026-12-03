package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.item.BanishmentSealItem;
import com.ip762.paleshadow.item.EnderSnareItem;
import com.ip762.paleshadow.item.TrackerCompassItem;
import com.ip762.paleshadow.item.WardLockItem;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;

import java.util.function.Function;

public final class ModItems {
    public static final Item CALLING_CARD = register("calling_card", Item::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item TRACKER_COMPASS = register("tracker_compass", TrackerCompassItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.RARE));
    public static final Item WARD_LOCK = register("ward_lock", WardLockItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    public static final Item ENDER_SNARE = register("ender_snare", EnderSnareItem::new, new Item.Properties().stacksTo(8).rarity(Rarity.RARE));
    public static final Item PALE_MASK = register("pale_mask", Item::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final Item BANISHMENT_SEAL = register("banishment_seal", BanishmentSealItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final Item PALE_RIVAL_SPAWN_EGG = register("pale_rival_spawn_egg", props -> new SpawnEggItem(ModEntities.PALE_RIVAL, 0x1A1E22, 0xE09F3E, props), new Item.Properties());
    public static final Item SHADOW_SCOUT_SPAWN_EGG = register("shadow_scout_spawn_egg", props -> new SpawnEggItem(ModEntities.SHADOW_SCOUT, 0x14171A, 0x6DD19C, props), new Item.Properties());
    public static final Item NIGHT_PILFERER_SPAWN_EGG = register("night_pilferer_spawn_egg", props -> new SpawnEggItem(ModEntities.NIGHT_PILFERER, 0x101316, 0xA855F7, props), new Item.Properties());
    public static final Item ENCLAVE_WARDEN_SPAWN_EGG = register("enclave_warden_spawn_egg", props -> new SpawnEggItem(ModEntities.ENCLAVE_WARDEN, 0x20242A, 0xCBD5E1, props), new Item.Properties());

    public static final ResourceKey<CreativeModeTab> PALE_SHADOW_TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, PaleShadowMod.id("main"));
    public static final CreativeModeTab PALE_SHADOW_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            PALE_SHADOW_TAB_KEY,
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.paleshadow.main"))
                    .icon(() -> new ItemStack(PALE_MASK))
                    .displayItems((params, output) -> {
                        output.accept(CALLING_CARD);
                        output.accept(TRACKER_COMPASS);
                        output.accept(WARD_LOCK);
                        output.accept(ModBlocks.DECOY_CHEST);
                        output.accept(ENDER_SNARE);
                        output.accept(PALE_MASK);
                        output.accept(BANISHMENT_SEAL);
                        output.accept(PALE_RIVAL_SPAWN_EGG);
                        output.accept(SHADOW_SCOUT_SPAWN_EGG);
                        output.accept(NIGHT_PILFERER_SPAWN_EGG);
                        output.accept(ENCLAVE_WARDEN_SPAWN_EGG);
                    })
                    .build()
    );

    private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties props) {
        return Registry.register(BuiltInRegistries.ITEM, PaleShadowMod.id(name), factory.apply(props));
    }

    public static void registerAll() {}
    private ModItems() {}
}
