package noppes.npcs.mixin.client.gui.screens.recipebook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.Items;
import noppes.npcs.client.util.ClientRecipeRegister;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

// 26.1 工作台把页签写死在 CraftingRecipeBookComponent 里 初始化前补回旧版的自定义全局页签
@Mixin(value = RecipeBookComponent.class, priority = 498)
public class RecipeBookComponentMixin {

    @Final
    @Shadow
    @Mutable
    private List<RecipeBookComponent.TabInfo> tabInfos;

    @Shadow
    protected RecipeBookMenu menu;

    @Inject(method = "init", at = @At("HEAD"))
    private void npcs$addCustomGlobalTab(int width, int height, Minecraft minecraft, boolean widthTooNarrow, CallbackInfo ci) {
        // 只给 3x3 工作台补页签 玩家背包的 2x2 配方书放不下木工配方
        if (!((Object) this instanceof CraftingRecipeBookComponent) || !(this.menu instanceof CraftingMenu)) { return; }
        for (RecipeBookComponent.TabInfo info : this.tabInfos) {
            if (info.category() == ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY) { return; }
        }
        List<RecipeBookComponent.TabInfo> tabs = new ArrayList<>(this.tabInfos);
        tabs.add(new RecipeBookComponent.TabInfo(Items.CRAFTING_TABLE, ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY));
        this.tabInfos = tabs;
    }
}
