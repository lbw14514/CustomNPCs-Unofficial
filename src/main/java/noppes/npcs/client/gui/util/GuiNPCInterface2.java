package noppes.npcs.client.gui.util;

import net.minecraft.client.renderer.RenderPipelines;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.gui.INpcMenuGui;
import noppes.npcs.client.NoppesUtil;
import noppes.npcs.client.gui.mainmenu.GuiNpcGlobalMainMenu;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.util.LogWriter;

import javax.annotation.Nonnull;

// Menu GUI
public abstract class GuiNPCInterface2 extends GuiNPCInterface implements INpcMenuGui {

   protected final Identifier background = getResource("menubg.png");
   protected final @Nonnull GuiNpcMenu menuTabs;
   public EnumGuiType backGui = EnumGuiType.MainMenuDisplay;

   public GuiNPCInterface2(EntityNPCInterface npc) { this(npc, -1); }

   public GuiNPCInterface2(EntityNPCInterface npc, int activeMenu) {
      super(npc);
      imageWidth = 420;
      imageHeight = 200;
      menuTabs = new GuiNpcMenu(this, activeMenu, npc);
   }

   @Override
   public void init() {
      super.init();
      if (!hasSubGui()) { menuTabs.init(guiLeft, guiTop, imageWidth); }
   }

   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
      return !hasSubGui() && menuTabs.mouseClicked(mouseX, mouseY, mouseButton) || super.mouseClicked(mouseX, mouseY, mouseButton);
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      if (drawDefaultBackground) { extractBackground(graphics, mouseX, mouseY, partialTicks); }
      if (this instanceof GuiNpcGlobalMainMenu && npc == null) {
         graphics.blit(RenderPipelines.GUI_TEXTURED, background, guiLeft + 70, guiTop, (float)(0), (float)(0), 142, 220, 256, 256);
         graphics.blit(RenderPipelines.GUI_TEXTURED, background, guiLeft + imageWidth - 208, guiTop, (float)(113), (float)(0), 143, 220, 256, 256);
      }
      else {
         graphics.blit(RenderPipelines.GUI_TEXTURED, background, guiLeft, guiTop, (float)(0), (float)(0), 200, 220, 256, 256);
         graphics.blit(RenderPipelines.GUI_TEXTURED, background, guiLeft + imageWidth - 230, guiTop, (float)(26), (float)(0), 230, 220, 256, 256);
      }
      int x = mouseX;
      int y = mouseY;
      if (hasSubGui()) { y = (x = 0); }
      if (npc != null) { menuTabs.drawElements(graphics, x, y, partialTicks); }
      boolean bo = drawDefaultBackground;
      drawDefaultBackground = false;
      super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      drawDefaultBackground = bo;
   }

   @Override
   public abstract void save();

   // New from Unofficial (BetaZavr)
   @Override
   public void onClose() {
      if (menuTabs.activeMenu != 1) {
         menuTabs.save();
         if (backGui != null && (npc != null || backGui != EnumGuiType.MainMenuDisplay)) {
            NoppesUtil.requestOpenGUI(backGui);
            return;
         }
      }
      super.onClose();
      if (menuTabs.activeMenu != 1 && npc == null && backGui == EnumGuiType.MainMenuDisplay) {
         CustomNpcs.proxy.openGui(player, EnumGuiType.NpcRemote);
      }
   }

   @Override
   public void setMenuData(boolean display, boolean stats, boolean ai, boolean inventory, boolean advanced) {
      menuTabs.permissions[0] = display;
      menuTabs.permissions[1] = stats;
      menuTabs.permissions[2] = ai;
      menuTabs.permissions[3] = inventory;
      menuTabs.permissions[4] = advanced;
   }

}
