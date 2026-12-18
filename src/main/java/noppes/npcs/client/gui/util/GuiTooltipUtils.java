package noppes.npcs.client.gui.util;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;

@SuppressWarnings("all")
public class GuiTooltipUtils {

   public static ItemStack tooltipStack = ItemStack.EMPTY;

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
   }

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, List<Component> textComponents, Optional<TooltipComponent> tooltipComponent, ItemStack stack, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(font, textComponents, tooltipComponent, stack, mouseX, mouseY);
   }

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, List<Component> textComponents, Optional<TooltipComponent> tooltipComponent, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(font, textComponents, tooltipComponent, tooltipStack, mouseX, mouseY);
   }

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, Component textComponent, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(font, textComponent, mouseX, mouseY);
   }

   public static void renderComponentTooltip(GuiGraphicsExtractor graphics, Font font, List<Component> textComponents, int mouseX, int mouseY) {
      graphics.setComponentTooltipForNextFrame(font, textComponents, mouseX, mouseY);
   }

   public static void renderComponentTooltip(GuiGraphicsExtractor graphics, Font font, List<? extends FormattedText> tooltips, int mouseX, int mouseY, ItemStack stack) {
      graphics.setComponentTooltipForNextFrame(font, tooltips, mouseX, mouseY, stack);
   }

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, List<? extends FormattedCharSequence> textComponents, int mouseX, int mouseY) {
      graphics.setTooltipForNextFrame(font, textComponents, mouseX, mouseY);
   }

   public static void renderTooltip(GuiGraphicsExtractor graphics, Font font, List<FormattedCharSequence> components, ClientTooltipPositioner positioner, int mouseX, int mouseY) {
      List<ClientTooltipComponent> list = components.stream().map(ClientTooltipComponent::create).collect(Collectors.toList());
      graphics.tooltip(font, list, mouseX, mouseY, positioner, null, tooltipStack);
   }
}
