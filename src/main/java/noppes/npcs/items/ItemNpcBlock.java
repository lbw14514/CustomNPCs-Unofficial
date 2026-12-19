package noppes.npcs.items;

import java.util.function.Consumer;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import noppes.npcs.CustomBlocks;
import noppes.npcs.client.CustomTileEntityItemStackRenderer;

import javax.annotation.Nonnull;

public class ItemNpcBlock extends BlockItem {

   public final Block block;

   public ItemNpcBlock(Block blockIn, Properties builder) {
      super(blockIn, builder.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(blockIn))));
      block = blockIn;
   }

   // 26.1 Item.initializeClient 已移除 客户端物品扩展统一走 RegisterClientExtensionsEvent 原来给的两个扩展本身都是 DEFAULT 这里直接删掉覆写

}
