package noppes.npcs.util;

import java.lang.reflect.Field;
import java.util.Optional;
import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

// 2026-12-19 IMerchantOfferMixin 停用 MerchantOffer 价格字段是私有 final 反射设置
public final class MerchantOfferCompat {
   private static final Field BASE_COST_A = find("baseCostA");
   private static final Field COST_B = find("costB");
   private static final Field RESULT = find("result");

   private MerchantOfferCompat() {}

   private static Field find(String name) {
      try {
         Field f = MerchantOffer.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("MerchantOffer field missing: " + name, e);
      }
   }

   private static void set(MerchantOffer offer, Field field, Object value) {
      try {
         field.set(offer, value);
      } catch (Exception e) {
         throw new IllegalStateException("Cannot set MerchantOffer." + field.getName(), e);
      }
   }

   public static void setBaseCostA(MerchantOffer offer, ItemStack stack) {
      set(offer, BASE_COST_A, new ItemCost(stack.getItem().builtInRegistryHolder(), stack.getCount(), DataComponentExactPredicate.EMPTY));
   }

   public static void setCostB(MerchantOffer offer, ItemStack stack) {
      set(offer, COST_B, stack == null || stack.isEmpty() ? Optional.empty() : Optional.of(new ItemCost(stack.getItem().builtInRegistryHolder(), stack.getCount(), DataComponentExactPredicate.EMPTY)));
   }

   public static void setResult(MerchantOffer offer, ItemStack stack) {
      set(offer, RESULT, stack);
   }
}
