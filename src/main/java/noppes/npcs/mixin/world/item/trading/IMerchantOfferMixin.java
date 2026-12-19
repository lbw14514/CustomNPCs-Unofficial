package noppes.npcs.mixin.world.item.trading;

import net.minecraft.core.component.DataComponentExactPredicate;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(value = MerchantOffer.class, priority = 499)
public interface IMerchantOfferMixin {

    @Mutable @Accessor("baseCostA") void cnpcs$setBaseCost(ItemCost newBaseCostA);

    @Mutable @Accessor("costB") void cnpcs$setCost(Optional<ItemCost> newCostB);

    @Mutable @Accessor void setResult(ItemStack newResult);

    // 26.1 价格改成 ItemCost 与 Optional<ItemCost> 这里从旧物品堆转换 只保留物品与数量
    default void setBaseCostA(ItemStack newBaseCostA) {
        cnpcs$setBaseCost(new ItemCost(newBaseCostA.getItem().builtInRegistryHolder(),
                newBaseCostA.getCount(), DataComponentExactPredicate.EMPTY));
    }

    default void setCostB(ItemStack newCostB) {
        cnpcs$setCost(newCostB == null || newCostB.isEmpty() ? Optional.empty() :
                Optional.of(new ItemCost(newCostB.getItem().builtInRegistryHolder(),
                        newCostB.getCount(), DataComponentExactPredicate.EMPTY)));
    }

}
