package noppes.npcs.mixin.world.item.crafting;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Map;

// 2026-12-19 26.1 RecipeManager 已无 recipes/byName 字段 停用访问器 仅保留旧签名供范围外调用方编译
// ContainerCarpentryBench 仍会强转访问 运行时不可用 需改为遍历 RecipeManager.getRecipes
public interface IRecipeManagerMixin {

    Map<RecipeType<?>, Map<Identifier, Recipe<?>>> getRecipes();

    void setRecipes(Map<RecipeType<?>, Map<Identifier, Recipe<?>>> newRecipes);

    Map<Identifier, Recipe<?>> getByName();

    void setByName(Map<Identifier, Recipe<?>> newByName);

}
