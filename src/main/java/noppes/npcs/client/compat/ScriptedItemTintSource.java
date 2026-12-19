package noppes.npcs.client.compat;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.wrapper.ItemScriptedWrapper;
import org.jspecify.annotations.Nullable;

/**
 * 26.1 物品着色改为物品模型定义里引用着色源
 * 脚本物品定义需要引用 customnpcs:scripted_item 这个类型才能取到这里的颜色
 */
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class ScriptedItemTintSource implements ItemTintSource {

   public static final Identifier ID = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "scripted_item");
   private static final MapCodec<ScriptedItemTintSource> MAP_CODEC = MapCodec.unit(ScriptedItemTintSource::new);

   @SubscribeEvent
   public static void register(RegisterColorHandlersEvent.ItemTintSources event) {
      event.register(ID, MAP_CODEC);
   }

   @Override
   public int calculate(ItemStack itemStack, @Nullable ClientLevel level, @Nullable LivingEntity owner) {
      int color = ItemScriptedWrapper.readItemColor(itemStack);
      // -1 同时是原版 ItemFeatureRenderer 的无着色标记 不能再当普通颜色乘进去
      return color == -1 ? -1 : ARGB.opaque(color);
   }

   @Override
   public MapCodec<ScriptedItemTintSource> type() {
      return MAP_CODEC;
   }
}
