package noppes.npcs.client.overlay;

import net.minecraft.client.gui.GuiGraphicsExtractor;

interface IOverlayRenderComponent {

   void render(GuiGraphicsExtractor graphics, int linkSide);

}
