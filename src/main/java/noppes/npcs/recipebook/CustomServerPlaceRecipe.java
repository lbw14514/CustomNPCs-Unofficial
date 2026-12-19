package noppes.npcs.recipebook;

import com.google.common.collect.Lists;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import noppes.npcs.NoppesUtilPlayer;
import noppes.npcs.controllers.data.RecipeCarpentry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CustomServerPlaceRecipe<C extends Container> {

    protected final Inventory inventory;
    protected final RecipeBookMenu menu;
    protected final CustomStackedContents<C> customStackedContents;

    public CustomServerPlaceRecipe(Recipe<?> npcRecipe, boolean isShiftPress, Inventory inventoryIn,
                                                                 RecipeBookMenu menuIn, CustomStackedContents<C> customStackedContentsIn) {
        customStackedContents = customStackedContentsIn;
        inventory = inventoryIn;
        menu = menuIn;
        handleRecipeClicked(npcRecipe, isShiftPress);
    }

    public void handleRecipeClicked(Recipe<?> recipe, boolean isShiftPress) {
        // 26.1 RecipeBookMenu 已移除 recipeMatches/getGridWidth/clearCraftingContent 等旧接口
        // 自定义木工配方书界面已停用 这里降级为不自动摆料 保留方法壳供旧调用方链接
    }

}
