package com.ip762.paleshadow.registry;

import com.ip762.paleshadow.PaleShadowMod;
import com.ip762.paleshadow.block.DecoyChestBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public final class ModBlocks {
    public static final Block DECOY_CHEST = register(
            "decoy_chest",
            DecoyChestBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(2.5f, 6.0f)
                    .sound(SoundType.WOOD)
    );

    private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties props) {
        Block block = factory.apply(props);
        Registry.register(BuiltInRegistries.BLOCK, PaleShadowMod.id(name), block);
        BlockItem blockItem = new BlockItem(block, new Item.Properties());
        Registry.register(BuiltInRegistries.ITEM, PaleShadowMod.id(name), blockItem);
        return block;
    }

    public static void registerAll() {}
    private ModBlocks() {}
}
