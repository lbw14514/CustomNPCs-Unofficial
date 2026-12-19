package noppes.npcs.client.gui.util;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.client.compat.GuiLegacyCompat;
import noppes.npcs.shared.client.gui.GuiBasicContainer;
import org.jetbrains.annotations.NotNull;

public abstract class GuiContainerNPCInterface<T extends AbstractContainerMenu> extends GuiBasicContainer<T> {

   public EntityNPCInterface npc;

   public GuiContainerNPCInterface(EntityNPCInterface npcIn, T cont, Inventory inv, Component ignoredTitleIn) {
      this(npcIn, cont, inv, ignoredTitleIn, 176, 166);
   }

   public GuiContainerNPCInterface(EntityNPCInterface npcIn, T cont, Inventory inv, Component ignoredTitleIn, int width, int height) {
      super(cont, inv, Component.empty(), width, height);
      npc = npcIn;
   }

   public void drawNpc(GuiGraphicsExtractor graphics, int x, int y) {
      if (npc == null) { return; }
      drawNpc(graphics, npc, x, y, 1.0F, 0, 0, 0);
   }

   public void drawNpc(@NotNull GuiGraphicsExtractor graphics, Entity entity, int x, int y, float zoomed, int rotation, int vertical, int followCursor) {
      if (entity == null) { return; }
      GuiLegacyCompat.renderEntity(graphics, entity, x, y, zoomed, rotation, vertical,
              wrapper.mouseX, wrapper.mouseY, guiLeft, guiTop, followCursor, true);
   }

}
