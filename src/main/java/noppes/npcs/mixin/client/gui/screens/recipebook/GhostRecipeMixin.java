package noppes.npcs.mixin.client.gui.screens.recipebook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

// 26.1 已无 GhostRecipe 旧版木工配方材料格的数量角标改在 GhostSlots 提取时补回
@Mixin(value = GhostSlots.class, priority = 498)
public class GhostRecipeMixin {

    @Unique
    private Map<Slot, Integer> npcs$carpentryCounts;

    @Inject(method = "clear", at = @At("HEAD"))
    private void npcs$clearCounts(CallbackInfo ci) {
        this.npcs$carpentryCounts = null;
    }

    // 原版只给结果格画数量 材料格角标只补木工配方的 组件出品的配料展示走 ItemStackSlotDisplay 普通原版配料走 ItemSlotDisplay
    @Inject(method = "setInput", at = @At("HEAD"))
    private void npcs$recordCount(Slot slot, ContextMap context, SlotDisplay contents, CallbackInfo ci) {
        int count = npcs$carpentryCount(contents, context);
        if (count <= 0) {
            if (this.npcs$carpentryCounts != null) { this.npcs$carpentryCounts.remove(slot); }
            return;
        }
        if (this.npcs$carpentryCounts == null) { this.npcs$carpentryCounts = new HashMap<>(); }
        this.npcs$carpentryCounts.put(slot, count);
    }

    @Unique
    private static int npcs$carpentryCount(SlotDisplay display, ContextMap context) {
        if (!npcs$fromComponents(display)) { return 0; }
        int count = 0;
        for (ItemStack stack : display.resolveForStacks(context)) {
            if (!stack.isEmpty()) { count = Math.max(count, stack.getCount()); }
        }
        return count;
    }

    // 配方向量只存物品与组件 模板数量若大于 1 会体现在解析出的展示堆上 这里直接读实际数量
    @Unique
    private static boolean npcs$fromComponents(SlotDisplay display) {
        if (display instanceof SlotDisplay.WithRemainder remainder) { return npcs$fromComponents(remainder.input()); }
        if (display instanceof SlotDisplay.Composite composite) {
            if (composite.contents().isEmpty()) { return false; }
            for (SlotDisplay child : composite.contents()) {
                if (!npcs$fromComponents(child)) { return false; }
            }
            return true;
        }
        return display instanceof SlotDisplay.ItemStackSlotDisplay;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void npcs$drawCarpentryCounts(GuiGraphicsExtractor graphics, Minecraft minecraft, boolean isResultSlotBig, CallbackInfo ci) {
        if (this.npcs$carpentryCounts == null || this.npcs$carpentryCounts.isEmpty()) { return; }
        for (Map.Entry<Slot, Integer> entry : this.npcs$carpentryCounts.entrySet()) {
            String amount = String.valueOf(entry.getValue());
            Slot slot = entry.getKey();
            // 与 GhostSlots 的结果格 itemCount 用同一像素位置 只是材料格原版不画数量
            graphics.text(minecraft.font, amount, slot.x + 19 - 2 - minecraft.font.width(amount), slot.y + 9, -1, true);
        }
    }
}
