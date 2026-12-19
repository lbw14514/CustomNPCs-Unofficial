package noppes.npcs.shared.client.gui.components.custom;

import net.minecraft.client.gui.GuiGraphicsExtractor;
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
      // 2026-12-19 26.1 旧 RenderStateShard 线渲染已移除 且旧缓冲源是空实现 线条绘制待新管线重写 当前不绘制
   }

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int mouseButton, double dx, double dy) {
      return true;
   }

   @Override
   public ICustomGuiComponent component() { return component; }

}
