package noppes.npcs.shared.client.gui.components;

import noppes.npcs.util.LegacyRenderCompat;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.GuiComponentType;
import noppes.npcs.shared.client.gui.listeners.IGuiInterface;
import noppes.npcs.shared.client.gui.util.EnumAlignText;

import javax.annotation.Nonnull;

public class GuiMenuSideButton extends GuiButtonNop {

   public static final Identifier resource = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/gui/menusidebutton.png");

   // New from Unofficial (BetaZavr)
   protected boolean isRight = false;
   public int data;

   public GuiMenuSideButton(IGuiInterface gui, int id, Object label, int x, int y) {
      super(gui, id, label, x, y, clicked);
      setSize(70, 22);
      alignText = EnumAlignText.CENTER;
   }

   @Override
   public void extractContents(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      isHovered = false;
      if (!visible) { return; }
      LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
      int w = width + (active ? isRight ? -2 : 2 : 0);
      isHovered = mouseX >= getX() - (isRight ? 0 : width) && mouseY >= getY() && mouseX < getX() + w - (isRight ? 0 : width) && mouseY < getY() + height;
      int state = active ? 0 : (isHovered ? 2 : 1) * 22;
      int h0 = height / 2;
      int h1 = height - h0;
      // background
      if (isRight) {
         state += 66;
         int i = 197 - width;
         graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX(), getY(), (float)(i), (float)(state), width, h0, 256, 256);
         graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX(), getY() + h0, (float)(i), (float)((22 - h1) + state), width, h1, 256, 256);
         if (active || isHovered) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 1, getY() + 1, (float)(i - 1), (float)(1 + state), 1, h0 - 1, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 2, getY() + 2, (float)(i - 2), (float)(2 + state), 1, h0 - 2, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 3, getY() + 3, (float)(i - 3), (float)(3 + state), 1, h0 - 3, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 1, getY() + h0, (float)(i - 1), (float)(22 + state - h1), 1, h1 - 1, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 2, getY() + h0, (float)(i - 2), (float)(22 + state - h1), 1, h1 - 2, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - 3, getY() + h0, (float)(i - 3), (float)(22 + state - h1), 1, h1 - 3, 256, 256);
         }
      }
      else {
         graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - width, getY(), (float)(0), (float)(state), width, h0, 256, 256);
         graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() - width, getY() + h0, (float)(0), (float)((22 - h1) + state), width, h1, 256, 256);
         if (active || isHovered) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX(), getY() + 1, (float)(194), (float)(1 + state), 2, h0 - 1, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() + 2, getY() + 2, (float)(196), (float)(2 + state), 1, h0 - 2, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX(), getY() + h0, (float)(194), (float)((22 - h1) + state), 2, h1 - 1, 256, 256);
            graphics.blit(RenderPipelines.GUI_TEXTURED, resource, getX() + 2, getY() + h0, (float)(196), (float)((22 - h1) + state), 2, h1 - 2, 256, 256);
         }
      }
      // Title
      renderString(graphics, getMessage(), getX() + (isRight ? 0 : 5 - width), getY(), getX() + (isRight ? width - 4 : - 4), getY() + height,
              getFGColor() | Mth.ceil(alpha * 255.0F) << 24, showShadow, alignText, false, customFont);
   }

   // New from Unofficial (BetaZavr)
   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
      if (visible && isHovered && isValidClickButton(new net.minecraft.client.input.MouseButtonInfo(mouseButton, 0))) {
         if (listener == null || !listener.hasSubGui()) {
            playDownSound(Minecraft.getInstance().getSoundManager());
            onPress(new net.minecraft.client.input.MouseButtonInfo(mouseButton, 0));
         }
         return true;
      }
      return false;
   }

   @Override
   public int getFGColor() {
      if (packedFGColor != -1) { return packedFGColor; }
      else if (isHovered) { return CustomNpcs.HoverColor.getRGB(); }
      return CustomNpcs.ButtonColor.getRGB();
   }

   @Override
   public GuiComponentType getElementType() { return GuiComponentType.SIDE_BUTTON; }

   public GuiMenuSideButton setIsRight(boolean right) {
      isRight = right;
      return this;
   }

}
