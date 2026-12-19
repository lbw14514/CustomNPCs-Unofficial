package noppes.npcs.client.gui.util;

import net.minecraft.client.renderer.rendertype.RenderTypes;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.ARGB;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.client.gui.GuiBasic;
import org.joml.Matrix4f;

public abstract class GuiNPCInterface extends GuiBasic {

   public EntityNPCInterface npc;

   public GuiNPCInterface(EntityNPCInterface npcIn) {
      this();
      npc = npcIn;
   }

   public GuiNPCInterface() {
      super();
   }

   @Override
   public void setSubGui(Screen gui) {
      if (gui instanceof GuiNPCInterface guiNpc) { guiNpc.npc = this.npc; }
      if (gui instanceof GuiContainerNPCInterface<?> guiCont) { guiCont.npc = npc; }
      super.setSubGui(gui);
   }

   public void drawNpc(GuiGraphicsExtractor graphics, int x, int y) {
      if (npc == null) { return; }
      drawNpc(graphics, npc, x, y, 1.0F, 0, 0, 0);
   }

   public static void fill(GuiGraphicsExtractor graphics, float left, float top, float right, float bottom, int colorLeft, int colorRight) {
      // 26.1 fillGradient 只能纵向渐变，这里沿用渐变能力但方向与旧横向不同
      graphics.fillGradient((int) left, (int) top, (int) right, (int) bottom, colorLeft, colorRight);
   }

}
