package noppes.npcs.client.gui.player;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.client.CustomNpcResourceListener;
import noppes.npcs.client.gui.util.GuiContainerNPCInterface;
import noppes.npcs.containers.ContainerDead;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketDeadLootsGet;
import noppes.npcs.packets.server.SPacketDeadLootsOpen;
import noppes.npcs.shared.client.gui.GuiBasic;
import noppes.npcs.shared.client.gui.components.GuiCustomScrollNop;
import noppes.npcs.shared.client.gui.listeners.ICustomScrollListener;
import noppes.npcs.shared.client.gui.listeners.IScrollData;
import noppes.npcs.util.Util;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Vector;

public class GuiNPCDeadInventory extends GuiContainerNPCInterface<ContainerDead>
        implements ICustomScrollListener, IScrollData {

    protected final ContainerDead menu;
    protected GuiCustomScrollNop scroll;
    protected boolean wait = false;

    public GuiNPCDeadInventory(ContainerDead container, Inventory inv, Component ignoredTitle) {
        super(NoppesUtilServer.getEditingNpc(Minecraft.getInstance().player), container, inv, Component.empty());
        setBackground("largebg.png");
        drawDefaultBackground = false;
        imageWidth = 177;
        imageHeight = container.size + 152;

        menu = container;
        Packets.sendServer(new SPacketDeadLootsGet());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        if (npc.isAlive()) { onClose(); }
        else {
            org.joml.Matrix3x2fStack matrixPose = graphics.pose();
            int size = menu.size - 1;
            matrixPose.pushPose();
            matrixPose.translate(guiLeft, guiTop + 20, 0.0f);
            matrixPose.scale(bgScale, bgScale, bgScale);
            // background
            int w = imageWidth - 4;
            // up
            graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, 0, (float)(0), (float)(0), w, imageHeight - 34, 256, 256);
            int sh = 227;
            int h = 4;
            if (size > 0) {
                sh -= size * 18 - size;
                h += size * 18 - size;
            }
            // down
            graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, imageHeight - 34, (float)(0), (float)(sh), w, h, 256, 256);
            // left
            if (player.isCreative()) {
                matrixPose.translate(imageWidth - 5, 0.0f, 0.0f);
                graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, 0, (float)(84), (float)(0), 108, imageHeight - 34, 256, 256);
                graphics.blit(RenderPipelines.GUI_TEXTURED, background, 0, imageHeight - 34, (float)(84), (float)(sh), 108, h, 256, 256);
                matrixPose.translate(5 - imageWidth, 0.0f, 0.0f);
            } else {
                graphics.blit(RenderPipelines.GUI_TEXTURED, background, w, 0, (float)(189), (float)(0), 3, imageHeight - 34, 256, 256);
                graphics.blit(RenderPipelines.GUI_TEXTURED, background, w, imageHeight - 34, (float)(189), (float)(sh), 3, h, 256, 256);
            }
            // inventory slots
            matrixPose.translate(-1.0f, -21.0f, 0.0f);
            if (size > 0) { matrixPose.translate(0.0f, size * 9.0f, 0.0f); }
            for (Slot slot : menu.slots) { graphics.blit(RenderPipelines.GUI_TEXTURED, GuiBasic.RESOURCE_SLOT, slot.x, slot.y, (float)(0), (float)(0), 18, 18, 256, 256); }
            matrixPose.popPose();
            // title
            MutableComponent textComponent = Component.translatable("inv.loot.0", npc.getName());
            if (menu.pos > -1) { textComponent.append(Component.translatable("inv.loot.1", menu.playerParent)); }
            String customTitle = Util.instance.getOldFormattedText(textComponent);
            graphics.text(font, customTitle, (width - font.width(customTitle)) / 2, guiTop + 24, CustomNpcResourceListener.DefaultTextColor);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        if (wait) { drawWait(graphics); }
        else { super.extractRenderState(graphics, mouseX, mouseY, partialTicks); }
    }

    @Override
    public void init() {
        super.init();
        int size = menu.size - 1;
        if (size > 0) { guiTop -= size * 9; }
        if (player.isCreative()) {
            if (scroll == null) { scroll = addScroll(0).setSize(100, imageHeight - 50); }
            add(scroll.setPos(guiLeft + imageWidth - 1, guiTop + 35));
            addLabel(0, guiLeft + imageWidth, guiTop + 25, "inv.loot.players");
        }
    }

    @Override
    public void setData(Vector<String> dataList, Map<String, Integer> dataMap) {
        scroll.setList(dataList);
        scroll.setSelected(menu.playerParent);
    }

    @Override
    public void scrollClicked(GuiCustomScrollNop scroll) {
        if (menu.playerParent.getString().equals(scroll.getSelected())) { return; }
        wait = true;
        Packets.sendServer(new SPacketDeadLootsOpen(scroll.getSelected()));
    }

    @Override
    public void scrollDoubleClicked(GuiCustomScrollNop scroll) { }

    @Override
    public void setSelected(String select) { }

}
