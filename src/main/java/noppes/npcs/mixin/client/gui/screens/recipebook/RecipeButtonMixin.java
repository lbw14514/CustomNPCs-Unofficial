package noppes.npcs.mixin.client.gui.screens.recipebook;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.RecipeBookPage;
import net.minecraft.client.gui.screens.recipebook.RecipeButton;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import noppes.npcs.client.compat.RecipeBookCompat;
import noppes.npcs.controllers.data.RecipeCarpentry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 旧版配方按钮会按配方可用条件置灰并追加类型与条件提示 26.1 只按材料给可合成状态 这里补回
@Mixin(value = RecipeButton.class, priority = 498)
public class RecipeButtonMixin {

    // 每次 init 按当前集合重建 换页 重发配方或筛选变化都会重新初始化
    @Unique
    private final Map<RecipeDisplayId, RecipeCarpentry> npcs$carpentry = new HashMap<>();
    @Unique
    private boolean npcs$multiple;

    @Inject(method = "init", at = @At("RETURN"))
    private void npcs$collectCarpentry(RecipeCollection collection, boolean isFiltering, RecipeBookPage page, ContextMap resolutionContext, CallbackInfo ci) {
        this.npcs$carpentry.clear();
        List<RecipeDisplayEntry> fitting = collection.getSelectedRecipes(
                isFiltering ? RecipeCollection.CraftableStatus.CRAFTABLE : RecipeCollection.CraftableStatus.ANY
        );
        this.npcs$multiple = fitting.size() > 1;
        for (RecipeDisplayEntry entry : fitting) {
            RecipeCarpentry recipe = RecipeBookCompat.findCarpentry(entry);
            if (recipe != null) { this.npcs$carpentry.put(entry.id(), recipe); }
        }
    }

    @Unique
    private @Nullable RecipeCarpentry npcs$currentRecipe() {
        if (this.npcs$carpentry.isEmpty()) { return null; }
        return this.npcs$carpentry.get(((RecipeButton) (Object) this).getCurrentRecipe());
    }

    // 材料够但配方可用条件没满足时沿用不可合成底图 旧版也是把底图换成不可合成那格
    @Redirect(
            method = "extractWidgetRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V")
    )
    private void npcs$drawAvailabilitySprite(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite, int x, int y, int width, int height) {
        if (this.npcs$unavailable()) {
            Identifier uncraftable = Identifier.withDefaultNamespace(this.npcs$multiple ? "recipe_book/slot_many_uncraftable" : "recipe_book/slot_uncraftable");
            graphics.blitSprite(pipeline, uncraftable, x, y, width, height);
        } else {
            graphics.blitSprite(pipeline, sprite, x, y, width, height);
        }
    }

    @Unique
    private boolean npcs$unavailable() {
        RecipeCarpentry recipe = this.npcs$currentRecipe();
        Player player = Minecraft.getInstance().player;
        return recipe != null && player != null && recipe.availability.hasOptions() && !recipe.availability.isAvailable(player);
    }

    // 同一物品的多个木工配方一份都不能用时提示全部缺条件 有的能用有的不能用时提示部分缺条件
    @Unique
    private int npcs$availabilityType(Player player) {
        boolean available = false;
        boolean unavailable = false;
        for (RecipeCarpentry recipe : this.npcs$carpentry.values()) {
            if (!recipe.availability.hasOptions()) { continue; }
            if (recipe.availability.isAvailable(player)) { available = true; } else { unavailable = true; }
        }
        if (available && unavailable) { return 2; }
        return unavailable ? 1 : 0;
    }

    @Inject(method = "getTooltipText", at = @At("RETURN"), cancellable = true)
    private void npcs$appendCarpentryInfo(ItemStack displayStack, CallbackInfoReturnable<List<Component>> cir) {
        RecipeCarpentry recipe = this.npcs$currentRecipe();
        Player player = Minecraft.getInstance().player;
        if (recipe == null || player == null) { return; }
        boolean hasOptions = recipe.availability.hasOptions();
        List<Component> conditions = hasOptions
                ? recipe.availability.getAvailability(player, Component.translatable("recipe.hover.availability.type"))
                : null;
        // 旧版按住 Shift 只显示条件明细
        if (conditions != null && !conditions.isEmpty() && Minecraft.getInstance().hasShiftDown()) {
            cir.setReturnValue(conditions);
            return;
        }
        List<Component> lines = new ArrayList<>(cir.getReturnValue());
        Component moreRecipes = null;
        // 原版把更多配方提示加在最后 扩展文字要插在它前面保持旧版顺序
        if (this.npcs$multiple && !lines.isEmpty()) { moreRecipes = lines.remove(lines.size() - 1); }
        lines.add(Component.empty());
        lines.add(Component.translatable("gui.type").append(": ").append(Component.translatable("item.craft.type." + recipe.isShaped())));
        int availabilityType = npcs$availabilityType(player);
        if (availabilityType != 0) { lines.add(Component.translatable("gui.recipebook.availability." + availabilityType)); }
        if (conditions != null && !conditions.isEmpty()) {
            lines.add(Component.translatable("gui.recipebook.availability.3"));
        }
        if (moreRecipes != null) { lines.add(moreRecipes); }
        cir.setReturnValue(lines);
    }
}
