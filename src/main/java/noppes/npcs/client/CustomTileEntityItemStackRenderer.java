package noppes.npcs.client;

import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

// 26.1 移除了 BlockEntityWithoutLevelRenderer 与客户端物品渲染器扩展 保留入口避免方块物品初始化崩溃
// 有坑 物品形态要显示自定义方块模型需改走 SpecialModelRenderer 数据驱动模型 这里暂不渲染
public class CustomTileEntityItemStackRenderer {

   private static CustomTileEntityItemStackRenderer i = null;
   public static final IClientItemExtensions itemRenderProperties = IClientItemExtensions.DEFAULT;
   public static final IClientItemExtensions itemPortalRenderProperties = IClientItemExtensions.DEFAULT;

   public static CustomTileEntityItemStackRenderer instance() {
       if (i == null) {
           i = new CustomTileEntityItemStackRenderer();
       }
       return i;
   }
}
