package noppes.npcs.client.gui.recipebook;

import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

// 2026-12-19 26.1 原版 OverlayRecipeComponent 改 RecipeDisplayEntry 与新构造参数 旧自定义配方书已停用
// 这里先退化成原生行为 只保留无参构造满足 RecipeBookPageMixin 的字段替换 自定义木工配方弹层待重写
@OnlyIn(Dist.CLIENT)
public class CustomOverlayRecipeComponent extends OverlayRecipeComponent {

   public CustomOverlayRecipeComponent() {
      super(() -> 0, false);
   }
}
