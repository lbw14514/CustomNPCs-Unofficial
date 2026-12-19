package noppes.npcs.mixin.client.gui.screens.recipebook;

import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.SlotSelectTime;
import noppes.npcs.client.gui.recipebook.CustomOverlayRecipeComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 原版弹层把预览写死成 3x3 4x4 配方会缺一块 这里换成能识别宽配方的实现
@Mixin(value = RecipeBookPage.class, priority = 498)
public class RecipeBookPageMixin {

    @Final
    @Shadow
    @Mutable
    private OverlayRecipeComponent overlay;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void npcs$useCustomOverlay(RecipeBookComponent<?> parent, SlotSelectTime slotSelectTime, boolean isFurnaceMenu, CallbackInfo ci) {
        // 父类路径仍要按共享计时轮播材料 熔炉菜单也要保留熔炉按钮贴图
        this.overlay = new CustomOverlayRecipeComponent(slotSelectTime, isFurnaceMenu);
    }
}
