package noppes.npcs.shared.client.gui.components.custom;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.network.chat.Component;
import noppes.npcs.api.gui.ICustomGuiComponent;
import noppes.npcs.api.wrapper.gui.CustomGuiColoredLineWrapper;
import noppes.npcs.client.gui.custom.GuiCustom;
import noppes.npcs.shared.client.gui.components.GuiLabel;
import noppes.npcs.shared.client.gui.listeners.custom.IComponentCustomGui;

public class CustomGuiColoredLine extends GuiLabel implements IComponentCustomGui {

   public CustomGuiColoredLineWrapper component;

   public CustomGuiColoredLine(GuiCustom parent, CustomGuiColoredLineWrapper componentIn) {
      super(parent, componentIn.getId(), Component.empty(), componentIn.getPosX(), componentIn.getPosY());
      component = componentIn;
      init();
   }

   @Override
   public void init() {
      id = component.getId();
      setX(component.getPosX());
      setY(component.getPosY());
      setWidth(component.getXEnd() - component.getPosX());
      setHeight(component.getYEnd() - component.getPosY());
      enabled = true;
      visible = component.getVisible();
      hoverText.clear();
   }

   @Override
   protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      if (!enabled || !visible) { return; }
      double dx = component.getXEnd() - getX();
      double dy = component.getYEnd() - getY();
      double length = Math.sqrt(dx * dx + dy * dy);
      float thickness = component.getThickness();
      if (length < 0.01D || thickness <= 0.0F) { return; }
      int color = component.getColor();
      // 旧接口颜色字节序是 RGBA 不能直接当 ARGB 填
      int r = color >>> 24 & 255;
      int g = color >> 16 & 255;
      int b = color >> 8 & 255;
      int a = color & 255;
      int argb = a << 24 | r << 16 | g << 8 | b;
      org.joml.Matrix3x2fStack pose = graphics.pose();
      pose.pushMatrix();
      pose.translate(getX(), getY());
      pose.rotate((float) Math.atan2(dy, dx));
      pose.translate(0.0F, -thickness / 2.0F);
      pose.scale((float) length, thickness);
      graphics.submitGuiElementRenderState(new ColoredRectangleRenderState(RenderPipelines.GUI, TextureSetup.noTexture(),
              new org.joml.Matrix3x2f(pose), 0, 0, 1, 1, argb, argb, graphics.peekScissorStack()));
      pose.popMatrix();
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int mouseButton, double dx, double dy) {
      return true;
   }

   @Override
   public ICustomGuiComponent component() { return component; }

}
