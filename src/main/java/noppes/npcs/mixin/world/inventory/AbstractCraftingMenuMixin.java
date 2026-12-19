package noppes.npcs.mixin.world.inventory;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import noppes.npcs.controllers.data.RecipeCarpentry;
import noppes.npcs.server.compat.RecipePlacementCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AbstractCraftingMenu.class, priority = 498)
public abstract class AbstractCraftingMenuMixin {

    @Shadow
    protected abstract void beginPlacingRecipe();

    @Shadow
    protected abstract void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe);

    // 只接普通 3x3 工作台的全局木工配方 木工台走自己的覆盖方法 其余配方保持原版摆料
    @Inject(method = "handlePlacement", at = @At("HEAD"), cancellable = true)
    private void npcs$placeCustomRecipe(boolean useMaxItems, boolean allowDroppingItemsToClear,
                                        RecipeHolder<?> recipe, ServerLevel level, Inventory inventory,
                                        CallbackInfoReturnable<RecipeBookMenu.PostPlaceAction> callback) {
        if (!(recipe.value() instanceof RecipeCarpentry custom) || !custom.isGlobal()) { return; }
        if (!((Object) this instanceof CraftingMenu)) { return; }
        AbstractCraftingMenu menu = (AbstractCraftingMenu) (Object) this;
        this.beginPlacingRecipe();
        RecipeBookMenu.PostPlaceAction action;
        try {
            action = RecipePlacementCompat.place(menu, custom, useMaxItems, allowDroppingItemsToClear, inventory);
        } finally {
            @SuppressWarnings("unchecked")
            RecipeHolder<CraftingRecipe> typed = (RecipeHolder<CraftingRecipe>) (RecipeHolder<?>) recipe;
            this.finishPlacingRecipe(level, typed);
        }
        callback.setReturnValue(action);
    }
}
