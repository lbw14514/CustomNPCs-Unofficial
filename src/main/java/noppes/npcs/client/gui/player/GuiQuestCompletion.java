package noppes.npcs.client.gui.player;

import noppes.npcs.util.LegacyRenderCompat;

import net.minecraft.client.renderer.RenderPipelines;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import noppes.npcs.client.CustomNpcResourceListener;
import noppes.npcs.client.TextBlockClient;
import noppes.npcs.client.gui.util.GuiNPCInterface;
import noppes.npcs.controllers.data.Quest;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketQuestCompletionCheck;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.listeners.ITopButtonListener;

import javax.annotation.Nonnull;

public class GuiQuestCompletion extends GuiNPCInterface implements ITopButtonListener {

   protected static final Identifier resource = getResource("smallbg.png");
   protected final Quest quest;

   // New from Unofficial (BetaZavr)
   protected static final Identifier bookGuiTextures = Identifier.parse("textures/gui/book.png");
   protected TextBlockClient textBlockClient;
   protected int maxLine;
   protected int currentPage = 0;
   protected int hover;

   public GuiQuestCompletion(@Nonnull Quest questIn) {
      super();
      imageWidth = 176;
      imageHeight = 222;
      drawDefaultBackground = false;
      closeOnEsc = false;

      quest = questIn;
   }

   @Override
   public void init() {
      super.init();
      addLabel(0, guiLeft + 4, guiTop + 4, Component.translatable("questlog.completed")
              .append(" ")
              .append(Component.translatable(quest.getName())))
              .setSize(imageWidth - 8, 10);
      textBlockClient = new TextBlockClient(Component.translatable(quest.getCompleteText()).getString(), 170, true, npc, player);
      maxLine = 180 / font.lineHeight;
      addButton(0, guiLeft + 28 + (textBlockClient.lines.size() > maxLine ? 0 : 20), guiTop + imageHeight - 20, "quest.complete")
              .setSize(80, 16);
   }

   @Override
   public void buttonEvent(GuiButtonNop guiButton) {
      if (guiButton.id == 0) {
         Packets.sendServer(new SPacketQuestCompletionCheck(quest.getId(), ItemStack.EMPTY));
         onClose();
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      extractBackground(graphics, mouseX, mouseY, partialTicks);
      LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
      LegacyRenderCompat.noop();
      graphics.blit(RenderPipelines.GUI_TEXTURED, resource, guiLeft, guiTop, (float)(0), (float)(0), imageWidth, imageHeight, 256, 256);
      graphics.horizontalLine(guiLeft + 4, guiLeft + 170, guiTop + 13, CustomNpcResourceListener.DefaultTextColor | 0xFF000000);
      drawQuestText(graphics);
      hover = -1;
      if (textBlockClient.lines.size() * font.lineHeight > maxLine) {
         String page = (currentPage + 1) + "/" + ((int) Math.ceil((double) textBlockClient.lines.size() / (double) maxLine));
         graphics.text(font, page, guiLeft + 150 - font.width(page), guiTop + imageHeight - 20, CustomNpcResourceListener.DefaultTextColor);
         org.joml.Matrix3x2fStack matrixStack = graphics.pose();
         if (currentPage > 0) {
            matrixStack.pushMatrix();
            matrixStack.translate(guiLeft + 6, guiTop + imageHeight - 20);
            if (isMouseHover(mouseX, mouseY, guiLeft + 6, guiTop + imageHeight - 20, 18, 10)) { hover = 0; }
            LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(RenderPipelines.GUI_TEXTURED, bookGuiTextures, 0, 0, (float)(hover == 0 ? 26 : 3), (float)(207), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
         if ((currentPage + 1) * maxLine < textBlockClient.lines.size()) {
            matrixStack.pushMatrix();
            matrixStack.translate(guiLeft + imageWidth - 24, guiTop + imageHeight - 20);
            if (isMouseHover(mouseX, mouseY, guiLeft + imageWidth - 24, guiTop + imageHeight - 20, 18, 10)) { hover = 1; }
            LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(RenderPipelines.GUI_TEXTURED, bookGuiTextures, 0, 0, (float)(hover == 1 ? 26 : 3), (float)(194), 18, 10, 256, 256);
            matrixStack.popMatrix();
         }
      }
      super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
   }

   // New from Unofficial (BetaZavr)
   @Override
   public boolean mouseClicked(double mouseX, double mouseY, int mouseButton) {
      if (!hasSubGui() && hover != -1) {
         if (hover == 1) { currentPage++; }
         else { currentPage--; }
         return true;
      }
      return super.mouseClicked(mouseX, mouseY, mouseButton);
   }

   private void drawQuestText(GuiGraphicsExtractor graphics) {
      for (int i = currentPage * maxLine, j = 0; j < maxLine && i < textBlockClient.lines.size(); ++i, ++j) {
         graphics.text(font, textBlockClient.lines.get(i), guiLeft + 4, guiTop + 16 + j * font.lineHeight, CustomNpcResourceListener.DefaultTextColor, false);
      }
   }

}
