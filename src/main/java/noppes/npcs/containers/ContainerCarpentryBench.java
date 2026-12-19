package noppes.npcs.containers;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.event.EventHooks;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomContainer;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.controllers.data.RecipeCarpentry;
import noppes.npcs.server.compat.RecipePlacementCompat;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

// net.minecraft.world.inventory.CraftingMenu
public class ContainerCarpentryBench extends AbstractCraftingMenu {

   public static final int RESULT_SLOT = 0;
   public static final int CRAFT_SLOT_START = 1;
   public static final int CRAFT_SLOT_END = CRAFT_SLOT_START + 4 * 4; // 17
   public static final int INV_SLOT_START = CRAFT_SLOT_END; // 17
   public static final int INV_SLOT_END = INV_SLOT_START + 27; // 44
   public static final int USE_ROW_SLOT_START = INV_SLOT_END; // 44
   public static final int USE_ROW_SLOT_END = USE_ROW_SLOT_START + 9; // 53
   public final boolean active = true;
   private final Player player;
   private final ContainerLevelAccess access;
   private boolean placingRecipe;
   private RecipeCarpentry activeRecipe;

   public ContainerCarpentryBench(int id, Inventory inv, BlockPos pos) {
      super(CustomContainer.container_carpentrybench, id, 4, 4);
      access = ContainerLevelAccess.create(inv.player.level(), pos);
      player = inv.player;
      addSlot(new CarpentryResultSlot(player, craftSlots, resultSlots, RESULT_SLOT, 140, 41));
      addCraftingGridSlots(30, 14);
      addStandardInventorySlots(inv, 8, 98);
   }

   protected static void slotChangedCraftingGrid(AbstractContainerMenu menu, ServerLevel level, Player playerIn,
                                                 CraftingContainer craftingContainer, ResultContainer resultContainer,
                                                 @Nullable RecipeHolder<?> recipeHint) {
      if (!(playerIn instanceof ServerPlayer serverPlayer)) { return; }
      CraftingInput input = craftingContainer.asCraftInput();
      RecipeCarpentry matched = null;
      RecipeHolder<?> usedHolder = null;
      if (recipeHint != null && recipeHint.value() instanceof RecipeCarpentry hinted && hinted.matches(input, level)) {
         matched = hinted;
         usedHolder = recipeHint;
      }
      if (matched == null) {
         List<RecipeCarpentry> candidates = RecipeController.getInstance().getCraftingRecipes(false);
         candidates.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
         for (RecipeCarpentry recipe : candidates) {
            if (recipe.matches(input, level)) {
               matched = recipe;
               usedHolder = new RecipeHolder<>(ResourceKey.create(Registries.RECIPE, recipe.getId()), recipe);
               break;
            }
         }
      }
      ItemStack result = ItemStack.EMPTY;
      if (matched != null && resultContainer.setRecipeUsed(serverPlayer, usedHolder)) {
         ItemStack assembled = matched.assemble(input);
         if (assembled.isItemEnabled(level.enabledFeatures())) { result = assembled; }
      }
      if (matched == null) { resultContainer.setRecipeUsed(null); }
      if (menu instanceof ContainerCarpentryBench bench) { bench.activeRecipe = matched; }
      resultContainer.setItem(RESULT_SLOT, result);
      menu.setRemoteSlot(RESULT_SLOT, result);
      serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(menu.containerId, menu.incrementStateId(), RESULT_SLOT, result));
   }

   @Override
   public void slotsChanged(@Nonnull Container container) {
      if (placingRecipe) { return; }
      access.execute((level, pos) -> {
         if (level instanceof ServerLevel serverLevel) {
            slotChangedCraftingGrid(this, serverLevel, player, craftSlots, resultSlots, null);
         }
      });
   }

   @Override
   protected void beginPlacingRecipe() { placingRecipe = true; }

   @Override
   protected void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe) {
      placingRecipe = false;
      slotChangedCraftingGrid(this, level, player, craftSlots, resultSlots, recipe);
   }

   // 26.1 原版摆料按物品种类取材料 会把耐久或组件不同的物品抓来凑数 木工配方改按实际物品堆配对
   @Override
   public RecipeBookMenu.PostPlaceAction handlePlacement(boolean useMaxItems, boolean allowDroppingItemsToClear,
                                                         RecipeHolder<?> recipe, ServerLevel level, Inventory inventory) {
      if (!(recipe.value() instanceof RecipeCarpentry custom) || custom.isGlobal()) {
         return super.handlePlacement(useMaxItems, allowDroppingItemsToClear, recipe, level, inventory);
      }
      beginPlacingRecipe();
      try {
         return RecipePlacementCompat.place(this, custom, useMaxItems, allowDroppingItemsToClear, inventory);
      } finally {
         @SuppressWarnings("unchecked")
         RecipeHolder<CraftingRecipe> typed = (RecipeHolder<CraftingRecipe>) (RecipeHolder<?>) recipe;
         finishPlacingRecipe(level, typed);
      }
   }

   // 非全局木工配方不在原版 RecipeMap 里 原版 ResultSlot 取不到剩余物会把整堆材料当成剩余物退回
   private final class CarpentryResultSlot extends ResultSlot {
      private final CraftingContainer grid;
      private final Player owner;
      private int takenCount;

      CarpentryResultSlot(Player player, CraftingContainer grid, ResultContainer result, int slot, int x, int y) {
         super(player, grid, result, slot, x, y);
         this.grid = grid;
         this.owner = player;
      }

      @Override
      public ItemStack remove(int amount) {
         if (this.hasItem()) { takenCount += Math.min(amount, this.getItem().getCount()); }
         return super.remove(amount);
      }

      @Override
      protected void onQuickCraft(ItemStack picked, int count) {
         takenCount += count;
         checkTakeAchievements(picked);
      }

      @Override
      protected void onSwapCraft(int count) { takenCount += count; }

      @Override
      protected void checkTakeAchievements(ItemStack carried) {
         if (takenCount > 0) {
            carried.onCraftedBy(owner, takenCount);
            EventHooks.firePlayerCraftingEvent(owner, carried, grid);
         }
         if (this.container instanceof RecipeCraftingHolder holder) {
            holder.awardUsedRecipes(owner, grid.getItems());
         }
         takenCount = 0;
      }

      @Override
      public void onTake(Player player, ItemStack carried) {
         this.checkTakeAchievements(carried);
         CraftingInput input = grid.asCraftInput();
         NonNullList<ItemStack> remaining = activeRecipe != null
                 ? activeRecipe.getRemainingItems(input)
                 : CraftingRecipe.defaultCraftingReminder(input);
         for (int slot = 0; slot < grid.getContainerSize(); slot++) {
            ItemStack stack = grid.getItem(slot);
            ItemStack replacement = slot < remaining.size() ? remaining.get(slot) : ItemStack.EMPTY;
            if (!stack.isEmpty()) {
               grid.removeItem(slot, 1);
               stack = grid.getItem(slot);
            }
            if (replacement.isEmpty()) { continue; }
            if (stack.isEmpty()) {
               grid.setItem(slot, replacement);
            } else if (ItemStack.isSameItemSameComponents(stack, replacement)) {
               replacement.grow(stack.getCount());
               grid.setItem(slot, replacement);
            } else if (!player.getInventory().add(replacement)) {
               player.drop(replacement, false);
            }
         }
      }
   }

   @Override
   public void removed(@Nonnull Player playerIn) {
      super.removed(playerIn);
      access.execute((level, pos) -> clearContainer(playerIn, craftSlots));
   }

   @Override
   public boolean stillValid(@Nonnull Player playerIn) {
      return stillValid(access, playerIn, CustomBlocks.carpenty);
   }

   @Override
   public @Nonnull ItemStack quickMoveStack(@Nonnull Player playerIn, int slotIn) {
      ItemStack itemstack = ItemStack.EMPTY;
      Slot slot = slots.get(slotIn);
      if (slot.hasItem()) {
         ItemStack itemstack1 = slot.getItem();
         itemstack = itemstack1.copy();
         if (slotIn == RESULT_SLOT) {
            itemstack1.getItem().onCraftedBy(itemstack1, playerIn);
            if (!moveItemStackTo(itemstack1, INV_SLOT_START, USE_ROW_SLOT_END, true)) { return ItemStack.EMPTY; }
            slot.onQuickCraft(itemstack1, itemstack);
         }
         else if (slotIn >= INV_SLOT_START && slotIn < USE_ROW_SLOT_END) {
            if (!moveItemStackTo(itemstack1, CRAFT_SLOT_START, CRAFT_SLOT_END, false)) {
               if (slotIn < USE_ROW_SLOT_START) {
                  if (!moveItemStackTo(itemstack1, USE_ROW_SLOT_START, USE_ROW_SLOT_END, false)) { return ItemStack.EMPTY; }
               }
               else if (!moveItemStackTo(itemstack1, INV_SLOT_START, USE_ROW_SLOT_START, false)) { return ItemStack.EMPTY; }
            }
            if (!moveItemStackTo(itemstack1, USE_ROW_SLOT_END - 9, USE_ROW_SLOT_END, false)) { return ItemStack.EMPTY; }
         }
         else if (!moveItemStackTo(itemstack1, INV_SLOT_START, USE_ROW_SLOT_END, false)) { return ItemStack.EMPTY; }
         if (itemstack1.isEmpty()) { slot.setByPlayer(ItemStack.EMPTY); }
         else { slot.setChanged(); }
         if (itemstack1.getCount() == itemstack.getCount()) { return ItemStack.EMPTY; }
         slot.onTake(playerIn, itemstack1);
         if (slotIn == RESULT_SLOT) { playerIn.drop(itemstack1, false); }
      }
      return itemstack;
   }

   @Override
   public boolean canTakeItemForPickAll(@Nonnull ItemStack stack, Slot slotIn) {
      return slotIn.container != resultSlots && super.canTakeItemForPickAll(stack, slotIn);
   }

   @Override
   public Slot getResultSlot() { return slots.get(RESULT_SLOT); }

   @Override
   public List<Slot> getInputGridSlots() { return slots.subList(CRAFT_SLOT_START, CRAFT_SLOT_END); }

   @Override
   public RecipeBookType getRecipeBookType() { return RecipeBookType.CRAFTING; }

   @Override
   protected Player owner() { return player; }
}
