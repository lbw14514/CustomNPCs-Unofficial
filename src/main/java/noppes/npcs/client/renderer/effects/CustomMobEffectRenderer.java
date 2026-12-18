package noppes.npcs.client.renderer.effects;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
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
    public boolean renderInventoryIcon(MobEffectInstance effect, EffectRenderingInventoryScreen<?> screen, GuiGraphicsExtractor graphics, int x, int y, int blitOffset) {
        if (!isLoad) { load(); }
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        matrixStack.translate((float) x, (float) y + 7.0f, 0.0f);
        matrixStack.scale(0.0703125f, 0.0703125f);
        graphics.blit(RenderPipelines.GUI_TEXTURED, resource, 0, 0, (float)(0), (float)(0), 256, 256, 256, 256);
        matrixStack.popMatrix();
        return true;
    }

    @Override
    public boolean renderGuiIcon(MobEffectInstance effect, Gui gui, GuiGraphicsExtractor graphics, int x, int y, float z, float alpha) {
        if (!isLoad) { load(); }
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();
        matrixStack.pushMatrix();
        graphics.setColor(1.0F, 1.0F, 1.0F, alpha);
        matrixStack.translate((float) x + 3.0f, (float) y + 3.0f, 0.0f);
        matrixStack.scale(0.0703125f, 0.0703125f);
        graphics.blit(RenderPipelines.GUI_TEXTURED, resource, 0, 0, (float)(0), (float)(0), 256, 256, 256, 256);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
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

