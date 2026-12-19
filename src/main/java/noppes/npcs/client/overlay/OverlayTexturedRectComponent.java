package noppes.npcs.client.overlay;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import noppes.npcs.api.constants.AlignmentType;
import noppes.npcs.api.overlay.IOverlayTexturedRect;

import javax.annotation.Nonnull;

public class OverlayTexturedRectComponent implements IOverlayRenderComponent {

   protected final int x;
   protected final int y;
   protected final int width;
   protected final int height;
   protected final float textureX;
   protected final float textureY;
   protected final int textureMaxX;
   protected final int textureMaxY;
   protected final int id;
   protected final int layerColor;
   protected final float scale;
   protected final String texture;
   protected AlignmentType alignment;
   protected final @Nonnull Minecraft minecraft;

   public OverlayTexturedRectComponent(IOverlayTexturedRect component) {
      x = component.getPosX();
      y = component.getPosY();
      id = component.getId();
      width = component.getWidth();
      height = component.getHeight();
      texture = component.getTexture();
      textureX = component.getTextureX();
      textureY = component.getTextureY();
      textureMaxX = component.getTextureMaxX();
      textureMaxY = component.getTextureMaxY();
      alignment = AlignmentType.get(component.getAlignment());
      scale = component.getScale();
      layerColor = component.getColor();
      minecraft = Minecraft.getInstance();
   }

   public void render(GuiGraphicsExtractor graphics, int linkSide) {
      int widthWin = Minecraft.getInstance().getWindow().getGuiScaledWidth();
      int heightWin = Minecraft.getInstance().getWindow().getGuiScaledHeight();
      float xPos = x;
      float yPos = y;
      AlignmentType type = alignment != AlignmentType.NONE ? alignment : AlignmentType.get(linkSide);
      if (type != AlignmentType.NONE) {
         xPos += alignment.getOffsetX(widthWin / 2);
         yPos += alignment.getOffsetY(heightWin / 2);
      }
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();
      matrixStack.pushMatrix();
      matrixStack.translate(xPos, yPos);
      matrixStack.scale(scale, scale);
      Identifier resLoc = Identifier.tryParse(texture);
      if (texture.isEmpty() || resLoc == null) { graphics.fillGradient(0, 0, width, height, 0xC0101010, 0xD0101010); } // no texture
      // 旧版用着色器颜色给贴图染色 26.1 把颜色乘进提交图元
      else { graphics.blit(RenderPipelines.GUI_TEXTURED, resLoc, 0, 0, textureX, textureY, width, height, width, height, textureMaxX, textureMaxY, layerColor); }
      matrixStack.popMatrix();
   }

}
