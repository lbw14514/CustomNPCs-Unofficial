package noppes.npcs.controllers.data;

import noppes.npcs.util.StackNbt;

import java.util.*;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.crafting.CompoundIngredient;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NBTTags;
import noppes.npcs.NoppesUtilPlayer;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.INbt;
import noppes.npcs.api.NpcAPI;
import noppes.npcs.api.handler.data.IAvailability;
import noppes.npcs.api.handler.data.INpcRecipe;
import noppes.npcs.api.item.IItemStack;
import noppes.npcs.api.wrapper.ItemStackWrapper;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.api.wrapper.gui.WrapperRecipe;
import noppes.npcs.client.util.ClientRecipeRegister;
import noppes.npcs.controllers.RecipeController;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class RecipeCarpentry implements CraftingRecipe, INpcRecipe {

   static int MAX_WIDTH = 4;
   static int MAX_HEIGHT = 4;

   // 2026-12-19 26.1 Ingredient 不接受空 HolderSet，空槽位用自定义空配料占位
   private static final Ingredient EMPTY_INGREDIENT = new Ingredient(EmptyIngredient.INSTANCE);

   public static Ingredient emptyIngredient() { return EMPTY_INGREDIENT; }

   private enum EmptyIngredient implements ICustomIngredient {
      INSTANCE;

      @Override
      public boolean test(ItemStack stack) { return false; }

      @Override
      public Stream<Holder<Item>> items() { return Stream.empty(); }

      @Override
      public boolean isSimple() { return true; }

      @Override
      public IngredientType<?> getType() { return null; } // 空配料只做占位不参与序列化
   }

   public static final RecipeSerializer<RecipeCarpentry> CARPENTRY_RECIPE = new RecipeSerializer<>(Serializer.MAP_CODEC, Serializer.STREAM_CODEC);
   public final Availability availability = new Availability();
   public boolean isGlobal;
   public boolean ignoreDamage = false;
   public boolean ignoreNBT = false;
   public String name;

   // New from Unofficial (BetaZavr)
   protected @Nonnull NonNullList<Ingredient> ingredients;
   protected @Nonnull ItemStack result;
   protected @Nonnull Identifier id;
   protected @Nonnull String group;
   protected int width;
   protected int height;
   protected boolean isShaped;
   protected boolean isKnown = false;
   protected boolean showInRecipeBook = true;

   public RecipeCarpentry(@Nonnull Identifier idIn, @Nonnull String groupIn, int widthIn, int heightIn, boolean isGlobalIn, boolean isShapedIn, @Nonnull NonNullList<Ingredient> recipeItemsIn, @Nonnull ItemStack resultIn) {
      id = idIn;
      group = groupIn;
      width = widthIn;
      height = heightIn;
      ingredients = recipeItemsIn;
      if (ingredients.isEmpty()) {
         ingredients = NonNullList.create();
         ingredients.add(noppes.npcs.util.Util.ingredientOf(new ItemStack(Blocks.COBBLESTONE)));
      }
      result = resultIn;
      if (result.isEmpty()) { result = new ItemStack(Blocks.COBBLESTONE); }

      name = idIn.getPath();
      isShaped = isShapedIn;
      isGlobal = isGlobalIn;
   }

   public static RecipeCarpentry create(CompoundTag compound) {
      RecipeCarpentry recipe = new RecipeCarpentry(Identifier.fromNamespaceAndPath(CustomNpcs.MODID, ""), "", 0, 0, true, true, NonNullList.create(), ItemStack.EMPTY);
      recipe.loadFrom(compound);
      return recipe;
   }

   public static RecipeCarpentry createRecipe(@Nonnull Identifier location, String group, boolean isGlobal, boolean isShaped, ItemStack result, Object... objects) {
      StringBuilder lineData = new StringBuilder();
      int size = 0;
      int width = 0;
      int height = 0;
      if (objects[size] instanceof String[]) {
         for (String line : (String[]) objects[size++]) {
            ++height;
            width = line.length();
            lineData.append(line);
         }
      }
      else {
         while(objects[size] instanceof String) {
            String line = (String) objects[size++];
            ++height;
            width = line.length();
            lineData.append(line);
         }
      }
      HashMap<Character, ItemStack> mapData;
      for(mapData = new HashMap<>(); size < objects.length; size += 2) {
         Character character = (Character) objects[size];
         ItemStack stack = ItemStack.EMPTY;
         if (objects[size + 1] instanceof Item item) { stack = new ItemStack(item); }
         else if (objects[size + 1] instanceof Block block) { stack = new ItemStack(block, 1); }
         else if (objects[size + 1] instanceof ItemStack stackIn) { stack = stackIn; }
         mapData.put(character, stack);
      }
      NonNullList<Ingredient> ingredients = NonNullList.create();
      for(int slotId = 0; slotId < width * height; ++slotId) {
         char c = lineData.charAt(slotId);
         if (mapData.containsKey(c)) {
            ingredients.add(slotId, ingredientOf(mapData.get(c).copy()));
         } else {
            ingredients.add(slotId, EMPTY_INGREDIENT);
         }
      }
      return new RecipeCarpentry(location, group, width, height, isGlobal, isShaped, ingredients, result);
   }

   @Override
   public boolean matches(@Nonnull CraftingInput input, @Nullable Level world) {
      if (isShaped) {
         int gridWidth = input.width();
         int gridHeight = input.height();
         for(int x = 0; x <= gridWidth - width; ++x) {
            for(int y = 0; y <= gridHeight - height; ++y) {
               if (checkMatch(input, x, y, true)) { return true; }
               if (checkMatch(input, x, y, false)) { return true; }
            }
         }
         return false;
      }
      List<ItemStack> inputs = new ArrayList<>();
      for(int slotId = 0; slotId < input.size(); ++slotId) {
         ItemStack stackInGrid = input.getItem(slotId);
         if (!stackInGrid.isEmpty()) {
            inputs.add(stackInGrid);
         }
      }
      List<Ingredient> needed = ingredients.stream().filter(ing -> ing != null && !ing.isEmpty()).toList();
      return matchShapeless(needed, inputs);
   }

   // 26.1 的 Ingredient 不保存物品堆数量与旧 NBT 模板 这里直接用配料真实的物品与组件判定
   private boolean matchShapeless(List<Ingredient> needed, List<ItemStack> inputs) {
      int size = needed.size();
      if (inputs.size() != size) { return false; }
      int[] stackOwner = new int[size];
      Arrays.fill(stackOwner, -1);
      for (int ingredientIndex = 0; ingredientIndex < size; ingredientIndex++) {
         if (!assignShapeless(ingredientIndex, needed, inputs, stackOwner, new boolean[size])) { return false; }
      }
      return true;
   }

   private boolean assignShapeless(int ingredientIndex, List<Ingredient> needed, List<ItemStack> inputs,
                                   int[] stackOwner, boolean[] seen) {
      Ingredient ingredient = needed.get(ingredientIndex);
      for (int stackIndex = 0; stackIndex < inputs.size(); stackIndex++) {
         if (seen[stackIndex] || !matchesIngredient(ingredient, inputs.get(stackIndex))) { continue; }
         seen[stackIndex] = true;
         if (stackOwner[stackIndex] == -1 ||
                 assignShapeless(stackOwner[stackIndex], needed, inputs, stackOwner, seen)) {
            stackOwner[stackIndex] = ingredientIndex;
            return true;
         }
      }
      return false;
   }

   // 关闭忽略选项时要求物品与全部组件一致 放宽时按旧设置只忽略耐久或其余数据
   public boolean matchesIngredient(@Nullable Ingredient ingredient, @Nonnull ItemStack stack) {
      if (ingredient == null || ingredient.isEmpty() || stack.isEmpty()) { return false; }
      if (!ignoreDamage && !ignoreNBT) { return ingredient.test(stack); }
      return matchesIngredientLoose(ingredient, stack);
   }

   private boolean matchesIngredientLoose(Ingredient ingredient, ItemStack stack) {
      ICustomIngredient custom = ingredient.getCustomIngredient();
      if (custom instanceof CompoundIngredient compound) {
         for (Ingredient child : compound.children()) {
            if (matchesIngredientLoose(child, stack)) { return true; }
         }
         return false;
      }
      if (custom instanceof DataComponentIngredient data) {
         for (Holder<Item> holder : data.itemSet()) {
            ItemStack template = new ItemStackTemplate(holder, 1, data.components()).create();
            if (templateMatches(template, stack)) { return true; }
         }
         return false;
      }
      return ingredient.test(stack);
   }

   private boolean templateMatches(ItemStack template, ItemStack stack) {
      if (template.isEmpty() || !ItemStack.isSameItem(template, stack)) { return false; }
      if (ignoreNBT) { return ignoreDamage || template.getDamageValue() == stack.getDamageValue(); }
      if (ignoreDamage) {
         if (!template.isDamageableItem()) { return ItemStack.isSameItemSameComponents(template, stack); }
         ItemStack left = template.copy();
         ItemStack right = stack.copy();
         left.setDamageValue(0);
         right.setDamageValue(0);
         return ItemStack.isSameItemSameComponents(left, right);
      }
      return ItemStack.isSameItemSameComponents(template, stack);
   }

   // 工作台仍在调旧的 CraftingContainer 签名，保留兼容重载
   public boolean matches(@Nonnull CraftingContainer inventoryCrafting, @Nullable Level world) {
      return matches(CraftingInput.of(inventoryCrafting.getWidth(), inventoryCrafting.getHeight(), inventoryCrafting.getItems()), world);
   }

   @Override
   public @Nonnull ItemStack assemble(@Nonnull CraftingInput input) { return result.copy(); }

   public @Nonnull ItemStack assemble(@Nonnull CraftingContainer container, @Nonnull RegistryAccess registryAccess) { return result.copy(); }

   public boolean canCraftInDimensions(int widthIn, int heightIn) {
      if (isShaped) { return widthIn >= width && heightIn >= height; }
      return widthIn * heightIn >= ingredients.stream().filter(ing -> !ing.isEmpty()).toList().size();
   }

   public @Nonnull ItemStack getResultItem(@Nonnull RegistryAccess registryAccess) {
      return result.isEmpty() ? ItemStack.EMPTY : result.copy();
   }

   @Override
   public @Nonnull NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
      return CraftingRecipe.defaultCraftingReminder(input);
   }

   @Override
   public String getName() { return name; }

   @Override
   public IItemStack getResult() { return Objects.requireNonNull(NpcAPI.Instance()).getIItemStack(getResultItem(RegistryAccess.EMPTY)); }

   @Override
   public boolean isGlobal() { return isGlobal; }

   @Override
   public void setIsGlobal(boolean isGlobalIn) {
      if (isGlobal != isGlobalIn && CustomNpcs.Server != null) {
         isGlobal = isGlobalIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public boolean getIgnoreNBT() { return ignoreNBT; }

   @Override
   public void setIgnoreNBT(boolean ignoreNBTIn) {
      if (ignoreNBT != ignoreNBTIn && CustomNpcs.Server != null) {
         ignoreNBT = ignoreNBTIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public boolean getIgnoreDamage() { return ignoreDamage; }

   @Override
   public void setIgnoreDamage(boolean ignoreDamageIn) {
      if (ignoreDamage != ignoreDamageIn && CustomNpcs.Server != null) {
         ignoreDamage = ignoreDamageIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public int getWidth() { return width; }

   @Override
   public int getHeight() { return height; }

   @Override
   public void save() {
      if (CustomNpcs.Server != null) { RecipeController.getInstance().addAndSaveRecipe(this); }
   }

   @Override
   public void delete() {
      if (CustomNpcs.Server != null) { RecipeController.getInstance().delete(id); }
   }

   @Override
   public boolean isKnown() { return isKnown; }

   @Override
   public void setIsKnown(boolean isKnownIn) {
      if (isKnown != isKnownIn && CustomNpcs.Server != null) {
         isKnown = isKnownIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public boolean showInRecipeBook() { return showInRecipeBook; }

   @Override
   public void setShowInRecipeBook(boolean showInRecipeBookIn) {
      if (showInRecipeBook != showInRecipeBookIn && CustomNpcs.Server != null) {
         showInRecipeBook = showInRecipeBookIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public IAvailability getAvailability() { return availability; }

   @Override
   public IItemStack[][] getRecipe() {
      IItemStack[][] array = new IItemStack[ingredients.size()][];
      for (int i = 0; i < ingredients.size(); i++) {
         ItemStack[] items = ingredientItems(ingredients.get(i));
         array[i] = new IItemStack[items.length];
         for (int j = 0; j < items.length; j++) {
            array[i][j] = Objects.requireNonNull(NpcAPI.Instance()).getIItemStack(items[j]);
         }
      }
      return array;
   }

   @Override
   public boolean isSpecial() { return !showInRecipeBook; }

   @Override
   public boolean showNotification() { return showInRecipeBook; }

   public @Nonnull Identifier getId() { return id; }

   @Override
   public @Nonnull Identifier getMCId() { return id; }

   @Override
   public INbt getNbt() { return new NBTWrapper(saveTo()); }

   @Override
   public String getNpcGroup() { return getGroup(); }

   @Override
   public void setNbt(INbt nbt) {
      if (nbt != null && CustomNpcs.Server != null) {
         loadFrom(nbt.getMCNBT());
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public boolean isRecipeItemsEmpty() {
      for (Ingredient ingredient : ingredients) {
         if (ingredientItems(ingredient).length > 0) { return false; }
      }
      return true;
   }

   @Override
   public @Nonnull RecipeSerializer<? extends CraftingRecipe> getSerializer() { return CARPENTRY_RECIPE; }

   public @Nonnull NonNullList<Ingredient> getIngredients() { return ingredients; }

   @Override
   public @Nonnull RecipeType<CraftingRecipe> getType() { return RecipeType.CRAFTING; }

   @Override
   public @Nonnull CraftingBookCategory category() { return CraftingBookCategory.MISC; }

   @Override
   public @Nonnull RecipeBookCategory recipeBookCategory() {
      // 恢复旧版分页 全局配方走自己的页签 工作台的页签入口由 RecipeBookComponentMixin 补回
      if (isGlobal) { return ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY; }
      return ClientRecipeRegister.CRAFTING_CUSTOM_ANVIL_CATEGORY;
   }

   @Override
   public @Nonnull String group() { return group; }

   public @Nonnull String getGroup() { return group; }

   @Override
   public @Nonnull PlacementInfo placementInfo() {
      int gridSize = isGlobal ? 3 : 4;
      if (isShaped && (width <= 0 || height <= 0 || width > gridSize || height > gridSize)) { return PlacementInfo.NOT_PLACEABLE; }
      List<Optional<Ingredient>> slots = new ArrayList<>(Collections.nCopies(gridSize * gridSize, Optional.empty()));
      if (isShaped) {
         // 摆料辅助把非 ShapedRecipe 按整个网格遍历 这里直接给出按原版居中规则铺满网格的映射
         int startRow = height < gridSize / 2.0F ? Mth.floor(gridSize / 2.0F - height / 2.0F) : 0;
         int startCol = width < gridSize / 2.0F ? Mth.floor(gridSize / 2.0F - width / 2.0F) : 0;
         for (int row = 0; row < height; row++) {
            for (int col = 0; col < width; col++) {
               int ingredientIndex = row * width + col;
               if (ingredientIndex >= ingredients.size()) { continue; }
               Ingredient ingredient = ingredients.get(ingredientIndex);
               if (ingredient != null && !ingredient.isEmpty()) {
                  slots.set((startRow + row) * gridSize + startCol + col, Optional.of(ingredient));
               }
            }
         }
      } else {
         int slot = 0;
         for (Ingredient ingredient : ingredients) {
            if (ingredient == null || ingredient.isEmpty()) { continue; }
            if (slot >= slots.size()) { return PlacementInfo.NOT_PLACEABLE; }
            slots.set(slot++, Optional.of(ingredient));
         }
      }
      return PlacementInfo.createFromOptionals(slots);
   }

   @Override
   public List<RecipeDisplay> display() {
      if (!showInRecipeBook || result.isEmpty()) { return List.of(); }
      SlotDisplay resultDisplay = new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(result));
      SlotDisplay station = new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE);
      if (isShaped) {
         if (width <= 0 || height <= 0) { return List.of(); }
         List<SlotDisplay> slots = new ArrayList<>(width * height);
         for (int i = 0; i < width * height; i++) {
            Ingredient ingredient = i < ingredients.size() ? ingredients.get(i) : null;
            slots.add(ingredient == null || ingredient.isEmpty() ? SlotDisplay.Empty.INSTANCE : ingredient.display());
         }
         return List.of(new ShapedCraftingRecipeDisplay(width, height, slots, resultDisplay, station));
      }
      List<SlotDisplay> slots = new ArrayList<>();
      for (Ingredient ingredient : ingredients) {
         if (ingredient != null && !ingredient.isEmpty()) { slots.add(ingredient.display()); }
      }
      if (slots.isEmpty()) { return List.of(); }
      return List.of(new ShapelessCraftingRecipeDisplay(slots, resultDisplay, station));
   }

   @Override
   public boolean isShaped() { return isShaped; }

   @Override
   public void setIsShaped(boolean isShapedIn) {
      if (isShaped != isShapedIn && CustomNpcs.Server != null) {
         isShaped = isShapedIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   @Override
   public void setResult(IItemStack newResult) {
      ItemStack resultIn = newResult == null ? ItemStack.EMPTY : newResult.getMCItemStack();
      if (!sameResult(result, resultIn) && CustomNpcs.Server != null) {
         result = resultIn;
         RecipeController.getInstance().updateToAll();
      }
   }

   // 旧比较只看 CUSTOM_DATA 会漏掉附魔和自定义名结果变更 这里按配方忽略选项比较完整组件
   private boolean sameResult(ItemStack left, ItemStack right) {
      if (left.isEmpty() || right.isEmpty()) { return left.isEmpty() && right.isEmpty(); }
      return left.getCount() == right.getCount() && templateMatches(left, right);
   }

   public CompoundTag saveTo() {
      CompoundTag compound = new CompoundTag();
      compound.putString("Id", id.toString());
      compound.putString("Group", group);
      compound.putInt("Width", width);
      compound.putInt("Height", height);
      compound.put("Materials", saveIngredientList(ingredients));
      compound.put("Item", StackNbt.save(result));
      compound.put("Availability", availability.save(new CompoundTag()));
      compound.putBoolean("IgnoreDamage", ignoreDamage);
      compound.putBoolean("IgnoreNBT", ignoreNBT);
      compound.putBoolean("Global", isGlobal);
      compound.putBoolean("IsKnown", isKnown);
      compound.putBoolean("IsShaped", isShaped);
      compound.putBoolean("ShowInRecipeBook", showInRecipeBook);
      compound.putString("Name", name);
      return compound;
   }

   public void loadFrom(CompoundTag compound) {
      if (compound.contains("ID")) { id = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, NoppesUtilServer.validPath(compound.getStringOr("ID", ""))); }
      else { id = Identifier.parse(NoppesUtilServer.validLocation(compound.getStringOr("Id", ""))); }
      group = compound.getStringOr("Group", "");
      width = compound.getIntOr("Width", 0);
      height = compound.getIntOr("Height", 0);
      ingredients = readIngredientList(compound.getListOrEmpty("Materials"));
      if (ingredients.isEmpty()) {
         ingredients = NonNullList.create();
         ingredients.add(noppes.npcs.util.Util.ingredientOf(new ItemStack(Blocks.COBBLESTONE)));
      }
      result = compound.contains("Item") ? StackNbt.load(compound.getCompoundOrEmpty("Item")) : ItemStack.EMPTY;
      if (result.isEmpty()) { result = new ItemStack(Blocks.COBBLESTONE); }
      availability.load(compound.getCompoundOrEmpty("Availability"));

      ignoreDamage = compound.getBooleanOr("IgnoreDamage", false);
      ignoreNBT = compound.getBooleanOr("IgnoreNBT", false);
      isGlobal = compound.getBooleanOr("Global", false);
      isKnown = compound.getBooleanOr("IsKnown", false);
      isShaped = compound.getBooleanOr("IsShaped", false);
      showInRecipeBook = compound.getBooleanOr("ShowInRecipeBook", false);
      name = compound.getStringOr("Name", "");
   }

   // 2026-12-19 26.1 Util.ingredientOf 对空数组会构造空 HolderSet 并抛异常，空配料回退到占位
   private static Ingredient ingredientOf(ItemStack stack) {
      return stack.isEmpty() ? EMPTY_INGREDIENT : noppes.npcs.util.Util.ingredientOf(stack);
   }

   private static Ingredient ingredientOf(ItemStack[] stacks) {
      for (ItemStack stack : stacks) {
         if (!stack.isEmpty()) { return noppes.npcs.util.Util.ingredientOf(stacks); }
      }
      return EMPTY_INGREDIENT;
   }

   // 26.1 原版 Ingredient.items 只有物品 Holder 会丢掉组件模板 这里还原带组件的候选堆用于显示与落盘
   private static ItemStack[] ingredientItems(@Nullable Ingredient ingredient) {
      if (ingredient == null || ingredient.isEmpty()) { return new ItemStack[0]; }
      ICustomIngredient custom = ingredient.getCustomIngredient();
      if (custom instanceof CompoundIngredient compound) {
         List<ItemStack> stacks = new ArrayList<>();
         for (Ingredient child : compound.children()) {
            Collections.addAll(stacks, ingredientItems(child));
         }
         return stacks.toArray(ItemStack[]::new);
      }
      if (custom instanceof DataComponentIngredient data) {
         List<ItemStack> stacks = new ArrayList<>();
         for (Holder<Item> holder : data.itemSet()) {
            ItemStack stack = new ItemStackTemplate(holder, 1, data.components()).create();
            if (!stack.isEmpty()) { stacks.add(stack); }
         }
         return stacks.toArray(ItemStack[]::new);
      }
      return ingredient.items().map(holder -> new ItemStack(holder.value())).toArray(ItemStack[]::new);
   }

   private static ListTag saveIngredientList(@Nullable NonNullList<Ingredient> list) {
      ListTag nbtList = new ListTag();
      if (list == null) { return nbtList; }
      for (int slot = 0; slot < list.size(); slot++) {
         Ingredient ingredient = list.get(slot);
         CompoundTag compound = new CompoundTag();
         compound.putByte("Slot", (byte) slot);
         ListTag itemList = new ListTag();
         for (ItemStack stack : ingredientItems(ingredient)) { itemList.add(StackNbt.save(stack)); }
         compound.put("Ingredients", itemList);
         nbtList.add(compound);
      }
      return nbtList;
   }

   // 与 NBTTags.getIngredientList 同格式，只是空配料走占位而不是 Util.ingredientOf
   private static NonNullList<Ingredient> readIngredientList(ListTag tagList) {
      NonNullList<Ingredient> list = NonNullList.create();
      for (int i = 0; i < tagList.size(); ++i) {
         CompoundTag compound = tagList.getCompoundOrEmpty(i);
         Ingredient ingredient;
         Tag tag = compound.get("Ingredients");
         if (tag instanceof ListTag ingredientsNBT && noppes.npcs.util.TagUtil.elementType(ingredientsNBT) == (byte) 10) {
            ItemStack[] ings = new ItemStack[ingredientsNBT.size()];
            for (int j = 0; j < ingredientsNBT.size(); j++) { ings[j] = StackNbt.load(ingredientsNBT.getCompoundOrEmpty(j)); }
            ingredient = ingredientOf(ings);
         }
         else { ingredient = ingredientOf(StackNbt.load(compound)); }
         int slot = compound.getByteOr("Slot", (byte) 0) & 0xFF;
         while (list.size() <= slot) { list.add(EMPTY_INGREDIENT); }
         list.set(slot, ingredient);
      }
      return list;
   }

   private boolean checkMatch(CraftingInput inventoryCrafting, int x, int y, boolean isRevers) {
      int gridWidth = inventoryCrafting.width();
      int gridHeight = inventoryCrafting.height();
      for(int i = 0; i < gridWidth; ++i) {
         for(int j = 0; j < gridHeight; ++j) {
            int u = i - x;
            int v = j - y;
            Ingredient ingredient = EMPTY_INGREDIENT;
            if (u >= 0 && v >= 0 && u < width && v < height) {
               int ingredientIndex = isRevers ? width - u - 1 + v * width : u + v * width;
               if (ingredientIndex >= 0 && ingredientIndex < ingredients.size() && ingredients.get(ingredientIndex) != null) {
                  ingredient = ingredients.get(ingredientIndex);
               }
            }
            ItemStack stackInGrid = inventoryCrafting.getItem(i + j * inventoryCrafting.width());
            if (ingredient != null && !ingredient.isEmpty()) {
               if (stackInGrid.isEmpty() || !matchesIngredient(ingredient, stackInGrid)) { return false; }
            }
            else if (!stackInGrid.isEmpty()) { return false; }
         }
      }
      return true;
   }

   @Override
   public boolean isValid() {
      return !name.isEmpty() && !result.isEmpty() && !isRecipeItemsEmpty();
   }

   @Override
   public WrapperRecipe getWrapperRecipe() {
      WrapperRecipe wrapper = new WrapperRecipe();
      wrapper.parent = this;
      wrapper.isShaped = isShaped;
      wrapper.isGlobal = isGlobal;
      wrapper.isKnown = isKnown;
      wrapper.ignoreDamage = ignoreDamage;
      wrapper.ignoreNBT = ignoreNBT;
      wrapper.id = id;
      wrapper.width = width;
      wrapper.height = height;
      wrapper.group = Component.literal(getGroup());
      wrapper.product = result.copy();
      wrapper.availability = availability;

      wrapper.ingredients.clear();
      int size = isGlobal ? 3 : 4;
      for (int slotId = 0; slotId < size * size; slotId++) {
         int x = slotId % size;
         int y = (int) Math.floor((double) slotId / (double) size);
         if (isShaped) {
            if (x < width && y < height) {
               int ingredient = x + y * width;
               if (ingredient < ingredients.size()) { wrapper.ingredients.put(slotId, ingredientItems(ingredients.get(ingredient))); }
               else { wrapper.ingredients.put(slotId, new ItemStack[0]); }
            }
            else { wrapper.ingredients.put(slotId, new ItemStack[0]); }
         } else {
            if (slotId < ingredients.size()) { wrapper.ingredients.put(slotId, ingredientItems(ingredients.get(slotId))); }
            else { wrapper.ingredients.put(slotId, new ItemStack[0]); }
         }
      }
      return wrapper;
   }

   @Override
   public void setItems(IItemStack[][] items) {
      if (CustomNpcs.Server != null && items != null && items.length > 0) {
         Map<Integer, List<IItemStack>> mapItems = new HashMap<>();
         int limit = isShaped && width * height > 0 ? Math.min(items.length, width * height) : items.length;
         for (int slotId = 0; slotId < limit; slotId++) {
            List<IItemStack> stacks = new ArrayList<>();
            if (items[slotId] != null) {
               for (IItemStack stack : items[slotId]) {
                  if (stack != null && !stack.isEmpty()) { stacks.add(stack); }
               }
            }
            mapItems.put(slotId, stacks);
         }
         setItems(mapItems);
      }
   }

   @Override
   public void setItems(Map<Integer, List<IItemStack>> mapItems) {
      if (CustomNpcs.Server != null && mapItems != null) {
         NonNullList<Ingredient> updated = NonNullList.create();
         if (isShaped) {
            int size = width * height;
            for (int slotId = 0; slotId < size; slotId++) {
               updated.add(ingredientOf(toItemStacks(mapItems.get(slotId))));
            }
         } else {
            for (Map.Entry<Integer, List<IItemStack>> entry : new TreeMap<>(mapItems).entrySet()) {
               ItemStack[] stacks = toItemStacks(entry.getValue());
               if (stacks.length > 0) { updated.add(ingredientOf(stacks)); }
            }
         }
         ingredients = updated;
         RecipeController.getInstance().updateToAll();
      }
   }

   private static ItemStack[] toItemStacks(@Nullable List<IItemStack> list) {
      if (list == null) { return new ItemStack[0]; }
      List<ItemStack> stacks = new ArrayList<>();
      for (IItemStack stack : list) {
         if (stack == null || stack.isEmpty()) { continue; }
         ItemStack mc = stack.getMCItemStack();
         if (!mc.isEmpty()) { stacks.add(mc); }
      }
      return stacks.toArray(ItemStack[]::new);
   }

   public void setGroup(String newGroup) {
      if (newGroup != null && !group.equals(newGroup) && CustomNpcs.Server != null) {
         group = newGroup;
         RecipeController.getInstance().updateToAll();
      }
   }

   public void setId(Identifier newId) {
      if (newId != null && !id.equals(newId) && CustomNpcs.Server != null) {
         id = newId;
         RecipeController.getInstance().updateToAll();
      }
   }


   public static class Serializer {

      public static final MapCodec<RecipeCarpentry> MAP_CODEC = RecordCodecBuilder.mapCodec(
            i -> i.group(
                  Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(o -> o.ingredients),
                  Codec.STRING.optionalFieldOf("group", "npc_new").forGetter(o -> o.group),
                  Codec.INT.optionalFieldOf("width", 3).forGetter(o -> o.width),
                  Codec.INT.optionalFieldOf("height", 3).forGetter(o -> o.height),
                  Codec.BOOL.optionalFieldOf("is_global", true).forGetter(o -> o.isGlobal),
                  Codec.BOOL.optionalFieldOf("is_shaped", true).forGetter(o -> o.isShaped),
                  ItemStack.CODEC.fieldOf("result").forGetter(o -> o.result),
                  Codec.BOOL.optionalFieldOf("show_notification", true).forGetter(o -> o.showInRecipeBook),
                  Codec.BOOL.optionalFieldOf("ignore_damage", false).forGetter(o -> o.ignoreDamage),
                  Codec.BOOL.optionalFieldOf("ignore_nbt", false).forGetter(o -> o.ignoreNBT),
                  Codec.BOOL.optionalFieldOf("is_known", false).forGetter(o -> o.isKnown),
                  Codec.STRING.optionalFieldOf("name", "").forGetter(o -> o.name),
                  CompoundTag.CODEC.optionalFieldOf("availability", new CompoundTag()).forGetter(o -> o.availability.save(new CompoundTag()))
            ).apply(i, Serializer::fromCodec)
      );

      public static final StreamCodec<RegistryFriendlyByteBuf, RecipeCarpentry> STREAM_CODEC = StreamCodec.of(Serializer::toNetwork, Serializer::fromNetwork);

      // 26.1 编解码器不再传入配方 id，JSON 没写 name 时只能给个占位 id
      private static RecipeCarpentry fromCodec(List<Ingredient> ingredientsIn, String group, int width, int height, boolean isGlobal, boolean isShaped,
                                               ItemStack result, boolean showInRecipeBook, boolean ignoreDamage, boolean ignoreNBT, boolean isKnown,
                                               String name, CompoundTag availabilityTag) {
         NonNullList<Ingredient> list = NonNullList.create();
         list.addAll(ingredientsIn);
         Identifier recipeId = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, name.isEmpty() ? "unknown" : name);
         RecipeCarpentry npcRecipe = new RecipeCarpentry(recipeId, group, width, height, isGlobal, isShaped, list, result);
         npcRecipe.showInRecipeBook = showInRecipeBook;
         npcRecipe.ignoreDamage = ignoreDamage;
         npcRecipe.ignoreNBT = ignoreNBT;
         npcRecipe.isKnown = isKnown;
         npcRecipe.availability.load(availabilityTag);
         return npcRecipe;
      }

      public static RecipeCarpentry fromNetwork(RegistryFriendlyByteBuf buf) {
         Identifier idIn = Identifier.parse(buf.readUtf()); // 26.1 流编解码不再传 id，随流带上
         int width = buf.readVarInt(); // width
         int height = buf.readVarInt(); // height
         String group = buf.readUtf(); // group
         NonNullList<Ingredient> ingredients = NonNullList.create();
         int ingredientCount = buf.readVarInt(); // 无形状配方的宽高乘积不等于材料格数 单独传实际长度
         for (int i = 0; i < ingredientCount; i++) { // ingredients，空槽位按可空配料编解码
            ingredients.add(Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.decode(buf).orElse(EMPTY_INGREDIENT));
         }
         ItemStack itemstack = noppes.npcs.util.PacketBufUtil.readItem(buf); // result
         RecipeCarpentry npcRecipe = new RecipeCarpentry(idIn, group, width, height,
                 buf.readBoolean(), // isGlobal
                 buf.readBoolean(), // isShaped
                 ingredients, itemstack);
         npcRecipe.showInRecipeBook = buf.readBoolean(); // showInRecipeBook
         npcRecipe.ignoreDamage = buf.readBoolean(); // ignoreDamage
         npcRecipe.ignoreNBT = buf.readBoolean(); // ignoreNBT
         npcRecipe.isKnown = buf.readBoolean(); // isKnown
         npcRecipe.name = buf.readUtf(); // name
         npcRecipe.availability.load(Objects.requireNonNull(buf.readNbt())); // availability
         return npcRecipe;
      }

      public static void toNetwork(RegistryFriendlyByteBuf buf, RecipeCarpentry npcRecipe) {
         buf.writeUtf(npcRecipe.id.toString()); // id
         buf.writeVarInt(npcRecipe.width); // width
         buf.writeVarInt(npcRecipe.height); // height
         buf.writeUtf(npcRecipe.group); // group
         buf.writeVarInt(npcRecipe.getIngredients().size()); // 实际材料格数
         for (Ingredient ingredient : npcRecipe.getIngredients()) { // ingredients
            Optional<Ingredient> optionalIngredient = ingredient.isEmpty() ? Optional.empty() : Optional.of(ingredient);
            Ingredient.OPTIONAL_CONTENTS_STREAM_CODEC.encode(buf, optionalIngredient);
         }
         noppes.npcs.util.PacketBufUtil.writeItem(buf, npcRecipe.result); // result
         buf.writeBoolean(npcRecipe.isGlobal); // isGlobal
         buf.writeBoolean(npcRecipe.isShaped); // isShaped
         buf.writeBoolean(npcRecipe.showInRecipeBook); // showInRecipeBook
         buf.writeBoolean(npcRecipe.ignoreDamage); // ignoreDamage
         buf.writeBoolean(npcRecipe.ignoreNBT); // ignoreNBT
         buf.writeBoolean(npcRecipe.isKnown); // isKnown
         buf.writeUtf(npcRecipe.name); // name
         buf.writeNbt(npcRecipe.availability.save(new CompoundTag())); // availability
      }
   }

}
