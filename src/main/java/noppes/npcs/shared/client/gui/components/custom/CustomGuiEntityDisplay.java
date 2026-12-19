package noppes.npcs.shared.client.gui.components.custom;

import noppes.npcs.client.compat.GuiLegacyCompat;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.api.constants.GuiComponentType;
import noppes.npcs.api.gui.ICustomGuiComponent;
import noppes.npcs.api.wrapper.gui.CustomGuiEntityDisplayWrapper;
import noppes.npcs.client.gui.custom.GuiCustom;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.client.gui.components.GuiLabel;
import noppes.npcs.shared.client.gui.listeners.custom.IComponentCustomGui;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nonnull;

public class CustomGuiEntityDisplay extends GuiLabel implements IComponentCustomGui {

   protected final Minecraft minecraft;
   protected Entity entity;
   public CustomGuiEntityDisplayWrapper component;

   public CustomGuiEntityDisplay(GuiCustom parent, CustomGuiEntityDisplayWrapper componentIn) {
      super(parent, componentIn.getId(), Component.empty(), componentIn.getPosX(), componentIn.getPosY());
      component = componentIn;
      minecraft = Minecraft.getInstance();
      init();
   }

   @SuppressWarnings("deprecation")
   public static void renderEntity(GuiGraphicsExtractor graphics, Entity entity, double x, double y, double z, float yaw, float pitch) {
      // 旧入口靠外层 3D 矩阵摆位置 26.1 GUI 只有二维姿态 改成在 GUI 坐标 (x,y) 固定朝向出预览
      if (entity == null) { return; }
      GuiLegacyCompat.renderEntity(graphics, entity, x, y, 1.0F, Math.round(yaw), Math.round(pitch), 0.0D, 0.0D, 0.0F, 0.0F, 1, false);
   }

   @Override
   public void init() {
      id = component.getId();
      setX(component.getPosX());
      setY(component.getPosY());
      setWidth(component.getWidth());
      setHeight(component.getHeight());
      if (component.entityId != -1) {
         if (minecraft.player != null) { entity = minecraft.player.level().getEntity(component.entityId); }
      } else if (!component.getEntityData().isEmpty()) {
         if (minecraft.level != null) { entity = EntityType.loadEntityRecursive(component.getEntityData().getMCNBT(), minecraft.level, EntitySpawnReason.LOAD, (e) -> e); }
      }
      enabled = component.getEnabled();
      visible = component.getVisible();
      if (component.hasHoverText()) { hoverText = component.getHoverTextList(); }
   }

   public void setEntity(Entity entityIn) { entity = entityIn; }


   @Override
   protected void extractWidgetRenderState(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      isHovered = false;
      if (!visible) { return; }
      if (component.getBackground()) {
         graphics.fillGradient(getX(), getY(), width + getX(), height + getY(), 0xC0101010, 0xD0101010);
      }
      if (entity != null) {
         drawEntity(graphics, entity, getX(), getY(), component.getScale(), component.getRotation() / 2 + 180, 0, mouseX, mouseY, (float)width / 2.0F, (float)height * 0.9F, component.isFollowingCursor ? 0 : 1, component.isShowingRiders());
      }
      int x = (int) (getX() / component.getScale());
      int y = (int) (getY() / component.getScale());
      int r = (int) ((getX() + width) / component.getScale());
      int b = (int) ((getY() + height)  / component.getScale());
      isHovered = mouseX >= x && mouseY >= y && mouseX < r && mouseY < b;
   
      if (!enabled || !visible) { return; }
if (isHovered && component.hasHoverText() && !hoverText.isEmpty() && listener != null) {
         listener.setHoverText(component.getHoverTextList());
      }
}

   @Override
   public boolean mouseDragged(double mouseX, double mouseY, int mouseButton, double dx, double dy) {
      return true;
   }

   @SuppressWarnings("deprecation")
   public static void drawEntity(GuiGraphicsExtractor graphics, Entity entity, double x, double y, float zoomed, int rotation, int vertical,
                                 double xMouse, double yMouse, float guiLeft, float guiTop,
                                 int followCursor, boolean showRiders) {
      if (entity == null) { return; }
      GuiLegacyCompat.renderEntity(graphics, entity, x, y, zoomed, rotation, vertical, xMouse, yMouse, guiLeft, guiTop, followCursor, showRiders);
   }

   @Override
   public ICustomGuiComponent component() { return component; }

   @Override
   public GuiComponentType getElementType() { return GuiComponentType.ENTITY_DISPLAY; }

}
