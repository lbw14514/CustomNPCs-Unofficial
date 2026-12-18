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
      if (minecraft == null) { minecraft = Minecraft.getInstance(); }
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
      VertexConsumer vertexconsumer = graphics.bufferSource().getBuffer(RenderTypes.gui());
      float leftA = (float) ARGB.alpha(colorLeft) / 255.0F;
      float leftR = (float) ARGB.red(colorLeft) / 255.0F;
      float leftG = (float) ARGB.green(colorLeft) / 255.0F;
      float leftB = (float) ARGB.blue(colorLeft) / 255.0F;

      float rightA = (float) ARGB.alpha(colorRight) / 255.0F;
      float rightR = (float) ARGB.red(colorRight) / 255.0F;
      float rightG = (float) ARGB.green(colorRight) / 255.0F;
      float rightB = (float) ARGB.blue(colorRight) / 255.0F;

      Matrix4f matrix4f = graphics.pose().last().pose();
      vertexconsumer.addVertex(matrix4f, left, top, 0.0f).setColor(leftR, leftG, leftB, leftA);
      vertexconsumer.addVertex(matrix4f, left, bottom, 0.0f).setColor(leftR, leftG, leftB, leftA);
      vertexconsumer.addVertex(matrix4f, right, bottom, 0.0f).setColor(rightR, rightG, rightB, rightA);
      vertexconsumer.addVertex(matrix4f, right, top, 0.0f).setColor(rightR, rightG, rightB, rightA);
   }

}
