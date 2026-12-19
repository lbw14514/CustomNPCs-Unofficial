package noppes.npcs.shared.client.gui.components;

import noppes.npcs.util.LegacyRenderCompat;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.util.GuiTooltipUtils;
import noppes.npcs.shared.client.gui.listeners.IGuiInterface;

import javax.annotation.Nonnull;
import java.util.Optional;

public class GuiButtonBiDirectional extends GuiButtonNop {

   public static final Identifier resource = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/gui/arrowbuttons.png");
   protected boolean hoverL;
   protected boolean hoverR;

   public GuiButtonBiDirectional(IGuiInterface gui, int id, int x, int y, int variant, Object ... variants) {
      super(gui, id, x, y, variant, variants);
   }

   @Override
   public void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      if (!visible) { return; }
      if (offsetHoverX != 0 || offsetHoverY != 0) {
         mouseX -= offsetHoverX;
         mouseY -= offsetHoverY;
      }
      isHovered = mouseX >= getX() && mouseY >= getY() && mouseX < getX() + width && mouseY < getY() + height;
      hoverL = isHovered && mouseX >= getX() && mouseY >= getY() && mouseX < getX() + width / 2 && mouseY < getY() + height;
      hoverR = isHovered && !hoverL;
      org.joml.Matrix3x2fStack matrixStack = graphics.pose();

      matrixStack.pushMatrix();
      LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, alpha);
      LegacyRenderCompat.noop(0, resource);
      matrixStack.translate(getX(), getY());
      float scale = (float) height / 20.0f;
      matrixStack.scale(1.0f, scale);
      graphics.blit(RenderPipelines.GUI_TEXTURED, resource, 0, 0, (float)(0), (float)(hoverL ? 40 : 20), 11, 20, 256, 256);
      graphics.blit(RenderPipelines.GUI_TEXTURED, resource, width - 11, 0, (float)(11), (float)((!isHovered || hoverL) && !hoverR ? 20 : 40), 11, 20, 256, 256);
      matrixStack.popMatrix();

      int color = 0xFF000000;
      graphics.horizontalLine(getX() + 11, getX() + width - 12, getY(), color);
      graphics.horizontalLine(getX() + 11, getX() + width - 12, getY() + getHeight() - 1, color);
      Component mes = getMessage();
      if (isHovered) {
         MutableComponent tempMes = MutableComponent.create(mes.getContents()).withStyle(ChatFormatting.UNDERLINE);
         for (Component c : mes.getSiblings()) { tempMes.append(c); }
         mes = tempMes;
      }
      renderString(graphics, mes, getX() + 11, getY(), getX() + getWidth() - 11, getY() + getHeight(),
              getFGColor() | Mth.ceil(alpha * 255.0F) << 24, showShadow, alignText, false, customFont);
      if (isHovered && !hoverText.isEmpty()) {
         if (listener != null) { listener.setHoverText(hoverText); }
         else { GuiTooltipUtils.renderTooltip(graphics, Minecraft.getInstance().font, hoverText, Optional.empty(), mouseX, mouseY); }
      }
      LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
      if (active && visible) {
         if (clicked(mouseX, mouseY)) {
            if (isValidClickButton(new net.minecraft.client.input.MouseButtonInfo(mouseButton, 0)) && display != null) {
               if (hoverR) {
                  displayValue++;
                  if (displayValue >= display.length) { displayValue = 0; }
               }
               if (hoverL) {
                  --displayValue;
                  if (displayValue < 0) { displayValue = display.length - 1; }
               }
               setDisplay(displayValue);
            }
            if (listener != null && !listener.hasSubGui() && listener.mouseButtonEvent(this, mouseButton) ) {
               playDownSound(Minecraft.getInstance().getSoundManager());
               return true;
            }
            if (isValidClickButton(new net.minecraft.client.input.MouseButtonInfo(mouseButton, 0))) {
               playDownSound(Minecraft.getInstance().getSoundManager());
               onClick(new net.minecraft.client.input.MouseButtonEvent(mouseX, mouseY, new net.minecraft.client.input.MouseButtonInfo(mouseButton, 0)), false);
            }
            return true;
         }
      }
      return false;
   }

}
