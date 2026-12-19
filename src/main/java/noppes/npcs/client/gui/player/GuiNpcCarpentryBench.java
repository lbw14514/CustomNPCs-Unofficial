package noppes.npcs.client.gui.player;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.client.CustomNpcResourceListener;
import noppes.npcs.client.gui.util.GuiContainerNPCInterface;
import noppes.npcs.containers.ContainerCarpentryBench;

import javax.annotation.Nonnull;

// net.minecraft.client.gui.screens.inventory.CraftingScreen
@OnlyIn(Dist.CLIENT)
public class GuiNpcCarpentryBench extends GuiContainerNPCInterface<ContainerCarpentryBench> {

   public GuiNpcCarpentryBench(ContainerCarpentryBench container, Inventory inv, Component titleIn) {
      super(null, container, inv, titleIn, 176, 180);
      setBackground("carpentry.png");
      titleLabelX = 7;
   }

   // 2026-12-19 有坑 26.1 配方书改为抽象 RecipeBookComponent<T extends RecipeBookMenu>，木工台菜单未接入配方书体系，先不显示配方书按钮
   @Override
   public void init() {
      super.init();
   }

   @Override
   protected void extractLabels(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      graphics.text(font, Component.translatable("block.customnpcs.npccarpentybench").append(":"),
              titleLabelX, titleLabelY - 2, CustomNpcResourceListener.DefaultTextColor, false);
      graphics.text(font, Component.translatable("container.inventory").append(":"),
              titleLabelX, titleLabelY + 82, CustomNpcResourceListener.DefaultTextColor, false);
   }

}
