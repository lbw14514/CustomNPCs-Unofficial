package noppes.npcs.client.renderer.effects;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import noppes.npcs.CustomNpcs;
import noppes.npcs.potions.CustomMobEffect;

import javax.annotation.Nonnull;

@OnlyIn(Dist.CLIENT)
public class CustomMobEffectRenderer implements IClientMobEffectExtensions {

    protected final @Nonnull CustomMobEffect effect;
    protected final @Nonnull Minecraft mc;
    protected Identifier resource;
    protected boolean isLoad = false;
    protected boolean visibleInInventory;
    protected boolean visibleInGui;

    public CustomMobEffectRenderer(@Nonnull CustomMobEffect effectIn) {
        mc = Minecraft.getInstance();
        effect = effectIn;
    }

    @Override
    public boolean isVisibleInInventory(MobEffectInstance instance)  {
        if (!isLoad) { load(); }
        return visibleInInventory;
    }

    @Override
    public boolean isVisibleInGui(MobEffectInstance instance) {
        if (!isLoad) { load(); }
        return visibleInGui;
    }

    @Override
    public boolean extractInventoryIcon(MobEffectInstance effect, AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics,
                                        int x, int y, int width, int height, int color) {
        if (!isLoad) { load(); }
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        matrixStack.translate((float) x, (float) y);
        matrixStack.scale(0.0703125f, 0.0703125f);
        graphics.blit(RenderPipelines.GUI_TEXTURED, resource, 0, 0, 0.0F, 0.0F, 256, 256, 256, 256, color);
        matrixStack.popMatrix();
        return true;
    }

    @Override
    public boolean extractGuiIcon(MobEffectInstance effect, Gui gui, GuiGraphicsExtractor graphics,
                                  int x, int y, int width, int height, int color) {
        if (!isLoad) { load(); }
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        matrixStack.translate((float) x, (float) y);
        matrixStack.scale(0.0703125f, 0.0703125f);
        graphics.blit(RenderPipelines.GUI_TEXTURED, resource, 0, 0, 0.0F, 0.0F, 256, 256, 256, 256, color);
        matrixStack.popMatrix();
        return true;
    }

    private void load() {
        if (isLoad) { return; }
        resource = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/mob_effect/" + effect.getCustomName() + ".png");
        CompoundTag nbtData = effect.getCustomNbt().getMCNBT();
        visibleInInventory = !nbtData.contains("VisibleInInventory") || nbtData.getBooleanOr("VisibleInInventory", false);
        visibleInGui = !nbtData.contains("VisibleInGui") || nbtData.getBooleanOr("VisibleInGui", false);
        isLoad = true;
    }

}
