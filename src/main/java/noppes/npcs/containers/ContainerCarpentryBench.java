package noppes.npcs.containers;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.util.Mth;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomContainer;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.controllers.data.RecipeCarpentry;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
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

   public ContainerCarpentryBench(int id, Inventory inv, BlockPos pos) {
      super(CustomContainer.container_carpentrybench, id, 4, 4);
      access = ContainerLevelAccess.create(inv.player.level(), pos);
      player = inv.player;
      addResultSlot(player, 140, 41);
      addCraftingGridSlots(30, 14);
      addStandardInventorySlots(inv, 8, 98);
   }

   protected static void slotChangedCraftingGrid(AbstractContainerMenu menu, ServerLevel level, Player playerIn,
                                                 CraftingContainer craftingContainer, ResultContainer resultContainer,
                                                 @Nullable RecipeHolder<?> recipeHint) {
      if (!(playerIn instanceof ServerPlayer serverPlayer)) { return; }
      CraftingInput input = craftingContainer.asCraftInput();
      RecipeCarpentry matched = null;
      if (recipeHint != null && recipeHint.value() instanceof RecipeCarpentry hinted && hinted.matches(input, level)) {
         matched = hinted;
      }
      if (matched == null) {
         for (RecipeCarpentry recipe : RecipeController.getInstance().getCraftingRecipes(false)) {
            if (recipe.matches(input, level)) {
               matched = recipe;
               break;
            }
         }
      }
      ItemStack result = ItemStack.EMPTY;
      if (matched != null) {
         ItemStack assembled = matched.assemble(input);
         if (assembled.isItemEnabled(level.enabledFeatures())) { result = assembled; }
      }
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
         List<Slot> inputSlots = getInputGridSlots();
         boolean gridEmpty = true;
         for (Slot slot : inputSlots) {
            if (slot.hasItem()) { gridEmpty = false; break; }
         }
         if (!gridEmpty) {
            if (!allowDroppingItemsToClear && !canReturnGrid(inventory, inputSlots)) {
               return RecipeBookMenu.PostPlaceAction.NOTHING;
            }
            returnGrid(inventory, inputSlots);
         }
         PlacementPlan plan = planPlacement(custom, inventory, inputSlots.size(), useMaxItems);
         if (plan == null) {
            inventory.setChanged();
            return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
         }
         applyPlacement(plan, inventory, inputSlots);
         inventory.setChanged();
         return RecipeBookMenu.PostPlaceAction.NOTHING;
      } finally {
         @SuppressWarnings("unchecked")
         RecipeHolder<CraftingRecipe> typed = (RecipeHolder<CraftingRecipe>) (RecipeHolder<?>) recipe;
         finishPlacingRecipe(level, typed);
      }
   }

   private static boolean canReturnGrid(Inventory inventory, List<Slot> inputSlots) {
      List<ItemStack> items = inventory.getNonEquipmentItems();
      int[] counts = new int[items.size()];
      for (int i = 0; i < items.size(); i++) { counts[i] = items.get(i).getCount(); }
      for (Slot slot : inputSlots) {
         ItemStack stack = slot.getItem();
         if (stack.isEmpty()) { continue; }
         int remaining = stack.getCount();
         for (int i = 0; i < items.size() && remaining > 0; i++) {
            ItemStack inv = items.get(i);
            if (inv.isEmpty()) { continue; }
            int limit = inv.getMaxStackSize();
            if (counts[i] < limit && ItemStack.isSameItemSameComponents(inv, stack)) {
               int moved = Math.min(remaining, limit - counts[i]);
               counts[i] += moved;
               remaining -= moved;
            }
         }
         for (int i = 0; i < items.size() && remaining > 0; i++) {
            if (counts[i] == 0) {
               int moved = Math.min(remaining, stack.getMaxStackSize());
               counts[i] = moved;
               remaining -= moved;
            }
         }
         if (remaining > 0) { return false; }
      }
      return true;
   }

   private static void returnGrid(Inventory inventory, List<Slot> inputSlots) {
      for (Slot slot : inputSlots) {
         ItemStack stack = slot.getItem();
         if (stack.isEmpty()) { continue; }
         ItemStack copy = stack.copy();
         slot.set(ItemStack.EMPTY);
         inventory.placeItemBackInInventory(copy, false);
      }
   }

   private PlacementPlan planPlacement(RecipeCarpentry recipe, Inventory inventory, int inputSlotCount, boolean useMaxItems) {
      // 有形状配方先试原方向 摆不下再试水平镜像 旧版匹配两种方向都认
      int orientations = recipe.isShaped() ? 2 : 1;
      for (int flip = 0; flip < orientations; flip++) {
         List<Cell> cells = collectCells(recipe, flip == 1, inputSlotCount);
         if (cells == null || cells.isEmpty()) { continue; }
         int[] sources = matchCells(recipe, cells, inventory);
         if (sources == null) { continue; }
         int amount = useMaxItems ? maxCraftAmount(sources, inventory) : 1;
         int[] targets = new int[cells.size()];
         for (int i = 0; i < cells.size(); i++) { targets[i] = cells.get(i).gridIndex(); }
         return new PlacementPlan(targets, sources, amount);
      }
      return null;
   }

   private List<Cell> collectCells(RecipeCarpentry recipe, boolean mirror, int inputSlotCount) {
      List<Ingredient> ingredients = recipe.getIngredients();
      List<Cell> cells = new ArrayList<>();
      if (recipe.isShaped()) {
         int width = recipe.getWidth();
         int height = recipe.getHeight();
         int gridWidth = getGridWidth();
         int gridHeight = getGridHeight();
         if (width <= 0 || height <= 0 || width > gridWidth || height > gridHeight) { return null; }
         int startRow = height < gridHeight / 2.0F ? Mth.floor(gridHeight / 2.0F - height / 2.0F) : 0;
         int startCol = width < gridWidth / 2.0F ? Mth.floor(gridWidth / 2.0F - width / 2.0F) : 0;
         for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
               int index = row * width + col;
               if (index >= ingredients.size()) { continue; }
               Ingredient ingredient = ingredients.get(index);
               if (ingredient == null || ingredient.isEmpty()) { continue; }
               int targetCol = startCol + (mirror ? width - 1 - col : col);
               int gridIndex = (startRow + row) * gridWidth + targetCol;
               if (gridIndex < 0 || gridIndex >= inputSlotCount) { return null; }
               cells.add(new Cell(gridIndex, ingredient));
            }
         }
      } else {
         for (Ingredient ingredient : ingredients) {
            if (ingredient == null || ingredient.isEmpty()) { continue; }
            if (cells.size() >= inputSlotCount) { return null; }
            cells.add(new Cell(cells.size(), ingredient));
         }
      }
      return cells;
   }

   private static int[] matchCells(RecipeCarpentry recipe, List<Cell> cells, Inventory inventory) {
      List<ItemStack> items = inventory.getNonEquipmentItems();
      List<Integer> tokenSlots = new ArrayList<>();
      for (int slot = 0; slot < items.size(); slot++) {
         ItemStack stack = items.get(slot);
         if (stack.isEmpty()) { continue; }
         int units = Math.min(stack.getCount(), cells.size());
         for (int unit = 0; unit < units; unit++) { tokenSlots.add(slot); }
      }
      int tokenCount = tokenSlots.size();
      if (tokenCount < cells.size()) { return null; }
      List<List<Integer>> acceptable = new ArrayList<>(cells.size());
      for (Cell cell : cells) {
         List<Integer> candidates = new ArrayList<>();
         for (int token = 0; token < tokenCount; token++) {
            if (recipe.matchesIngredient(cell.ingredient(), items.get(tokenSlots.get(token)))) { candidates.add(token); }
         }
         if (candidates.isEmpty()) { return null; }
         acceptable.add(candidates);
      }
      int[] tokenMatch = new int[tokenCount];
      Arrays.fill(tokenMatch, -1);
      int[] cellToken = new int[cells.size()];
      Arrays.fill(cellToken, -1);
      for (int cell = 0; cell < cells.size(); cell++) {
         if (!augment(cell, acceptable, tokenMatch, cellToken, new boolean[tokenCount])) { return null; }
      }
      int[] sources = new int[cells.size()];
      for (int cell = 0; cell < cells.size(); cell++) { sources[cell] = tokenSlots.get(cellToken[cell]); }
      return sources;
   }

   // 同一种物品可能同时满足多个格子的材料 用增广路分配 避免先到先得抢走别的格子唯一能用的物品
   private static boolean augment(int cell, List<List<Integer>> acceptable, int[] tokenMatch, int[] cellToken, boolean[] seen) {
      for (int token : acceptable.get(cell)) {
         if (seen[token]) { continue; }
         seen[token] = true;
         int owner = tokenMatch[token];
         if (owner == -1 || augment(owner, acceptable, tokenMatch, cellToken, seen)) {
            tokenMatch[token] = cell;
            cellToken[cell] = token;
            return true;
         }
      }
      return false;
   }

   private static int maxCraftAmount(int[] sources, Inventory inventory) {
      List<ItemStack> items = inventory.getNonEquipmentItems();
      int[] used = new int[items.size()];
      for (int source : sources) { used[source]++; }
      int amount = Integer.MAX_VALUE;
      for (int slot = 0; slot < items.size(); slot++) {
         if (used[slot] == 0) { continue; }
         ItemStack stack = items.get(slot);
         amount = Math.min(amount, stack.getCount() / used[slot]);
         amount = Math.min(amount, stack.getMaxStackSize());
      }
      return amount == Integer.MAX_VALUE ? 1 : Math.max(1, amount);
   }

   private static void applyPlacement(PlacementPlan plan, Inventory inventory, List<Slot> inputSlots) {
      for (int i = 0; i < plan.targets().length; i++) {
         ItemStack taken = inventory.removeItem(plan.sources()[i], plan.amount());
         if (taken.isEmpty()) { continue; }
         inputSlots.get(plan.targets()[i]).set(taken);
      }
   }

   private record Cell(int gridIndex, Ingredient ingredient) {}

   private record PlacementPlan(int[] targets, int[] sources, int amount) {}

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
