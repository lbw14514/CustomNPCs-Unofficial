package noppes.npcs.client.gui;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import noppes.npcs.containers.ContainerEntityInventory;
import noppes.npcs.client.compat.GuiLegacyCompat;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.GuiBasicContainer;

import javax.annotation.Nonnull;

public class GuiEntityInventory extends GuiBasicContainer<ContainerEntityInventory> {

    public GuiEntityInventory(ContainerEntityInventory container, Inventory inv, Component titleIn) {
        super(container, inv, titleIn, 172, 166);
        setBackground("companioninv.png");
        inventoryLabelX = 167;
    }

    @Override
    public void init() {
        super.init();
    }

    @Override
    protected void renderBg(@Nonnull GuiGraphicsExtractor graphics, float partialTicks, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTicks, mouseX, mouseY);
        org.joml.Matrix3x2fStack matrixStack = graphics.pose();

        matrixStack.pushMatrix();
        for (int slotId = 0; slotId < 6; ++slotId) {
            Slot slot = menu.getSlot(slotId);
            graphics.blit(RenderPipelines.GUI_TEXTURED, GuiBasic.RESOURCE_SLOT, guiLeft + slot.x - 1, guiTop + slot.y - 1, (float)(0), (float)(0), 18, 18, 256, 256);
        }
        matrixStack.popMatrix();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
        if (menu.entity == null) { onClose(); }
        else {
            GuiLegacyCompat.renderEntity(graphics, menu.entity, 50, 72, 1.0f, 0, 0,
                    wrapper.mouseX, wrapper.mouseY, guiLeft, guiTop, 0, true);
        }
    }

}
