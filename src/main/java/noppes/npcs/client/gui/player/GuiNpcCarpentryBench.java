package noppes.npcs.client.gui.player;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.client.CustomNpcResourceListener;
import noppes.npcs.client.compat.RecipeBookCompat;
import noppes.npcs.client.gui.util.GuiContainerNPCInterface;
import noppes.npcs.containers.ContainerCarpentryBench;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

// net.minecraft.client.gui.screens.inventory.CraftingScreen
@OnlyIn(Dist.CLIENT)
public class GuiNpcCarpentryBench extends GuiContainerNPCInterface<ContainerCarpentryBench> implements RecipeUpdateListener {

   private static final int RECIPE_BUTTON_X = 5;
   private static final int RECIPE_BUTTON_Y = 41;
   private RecipeBookComponent<ContainerCarpentryBench> recipeBookComponent;
   private boolean widthTooNarrow;

   public GuiNpcCarpentryBench(ContainerCarpentryBench container, Inventory inv, Component titleIn) {
      super(null, container, inv, titleIn, 176, 180);
      setBackground("carpentry.png");
      titleLabelX = 7;
   }

   @Override
   public void init() {
      super.init();
      widthTooNarrow = this.width < 379;
      recipeBookComponent = new RecipeBookCompat.CarpentryRecipeBookComponent(this.menu);
      recipeBookComponent.init(this.width, this.height, this.minecraft, widthTooNarrow);
      this.guiLeft = recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
      this.leftPos = this.guiLeft;
      this.topPos = this.guiTop;
      ImageButton button = new ImageButton(
              this.guiLeft + RECIPE_BUTTON_X, this.guiTop + RECIPE_BUTTON_Y, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, b -> {
               this.recipeBookComponent.toggleVisibility();
               this.guiLeft = this.recipeBookComponent.updateScreenPosition(this.width, this.imageWidth);
               this.leftPos = this.guiLeft;
               this.topPos = this.guiTop;
               b.setPosition(this.guiLeft + RECIPE_BUTTON_X, this.guiTop + RECIPE_BUTTON_Y);
              });
      this.addRenderableWidget(button);
      this.addWidget(recipeBookComponent);
   }

   @Override
   public void containerTick() {
      super.containerTick();
      if (recipeBookComponent != null) { recipeBookComponent.tick(); }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      if (recipeBookComponent.isVisible() && widthTooNarrow) {
         this.extractBackground(graphics, mouseX, mouseY, partialTicks);
      } else {
         super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      }
      graphics.nextStratum();
      recipeBookComponent.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      recipeBookComponent.extractTooltip(graphics, mouseX, mouseY, this.hoveredSlot);
   }

   @Override
   protected void extractSlots(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      super.extractSlots(graphics, mouseX, mouseY);
      if (recipeBookComponent != null) { recipeBookComponent.extractGhostRecipe(graphics, true); }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (recipeBookComponent != null && recipeBookComponent.mouseClicked(event, doubleClick)) {
         this.setFocused(recipeBookComponent);
         return true;
      }
      if (widthTooNarrow && recipeBookComponent != null && recipeBookComponent.isVisible()) { return true; }
      return super.mouseClicked(event, doubleClick);
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (recipeBookComponent != null && recipeBookComponent.mouseDragged(event, dx, dy)) { return true; }
      return super.mouseDragged(event, dx, dy);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (recipeBookComponent != null && recipeBookComponent.keyPressed(event)) { return true; }
      return super.keyPressed(event);
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      if (recipeBookComponent != null && recipeBookComponent.charTyped(event)) { return true; }
      return super.charTyped(event);
   }

   @Override
   protected void slotClicked(@Nullable Slot slot, int slotId, int buttonNum, @Nonnull ContainerInput containerInput) {
      super.slotClicked(slot, slotId, buttonNum, containerInput);
      if (recipeBookComponent != null) { recipeBookComponent.slotClicked(slot); }
   }

   @Override
   protected boolean isHovering(int left, int top, int width, int height, double mouseX, double mouseY) {
      return (!widthTooNarrow || recipeBookComponent == null || !recipeBookComponent.isVisible())
              && super.isHovering(left, top, width, height, mouseX, mouseY);
   }

   @Override
   protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top) {
      boolean outside = super.hasClickedOutside(mouseX, mouseY, left, top);
      return recipeBookComponent.hasClickedOutside(mouseX, mouseY, this.leftPos, this.topPos, this.imageWidth, this.imageHeight) && outside;
   }

   @Override
   public void recipesUpdated() {
      if (recipeBookComponent != null) { recipeBookComponent.recipesUpdated(); }
   }

   @Override
   public void fillGhostRecipe(RecipeDisplay display) {
      if (recipeBookComponent != null) { recipeBookComponent.fillGhostRecipe(display); }
   }

   @Override
   protected void extractLabels(@Nonnull GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
      graphics.text(font, Component.translatable("block.customnpcs.npccarpentybench").append(":"),
              titleLabelX, titleLabelY - 2, CustomNpcResourceListener.DefaultTextColor, false);
      graphics.text(font, Component.translatable("container.inventory").append(":"),
              titleLabelX, titleLabelY + 82, CustomNpcResourceListener.DefaultTextColor, false);
   }

}
