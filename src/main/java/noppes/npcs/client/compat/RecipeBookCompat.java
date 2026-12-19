package noppes.npcs.client.compat;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRecipeBookSearchCategoriesEvent;
import noppes.npcs.CustomBlocks;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.handler.data.INpcRecipe;
import noppes.npcs.client.util.ClientRecipeRegister;
import noppes.npcs.containers.ContainerCarpentryBench;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.controllers.data.RecipeCarpentry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
@OnlyIn(Dist.CLIENT)
public final class RecipeBookCompat {

    private static final ExtendedRecipeBookCategory CARPENTRY_SEARCH = new ExtendedRecipeBookCategory() {};

    private RecipeBookCompat() {}

    @SubscribeEvent
    public static void registerSearchCategories(RegisterRecipeBookSearchCategoriesEvent event) {
        event.register(CARPENTRY_SEARCH, ClientRecipeRegister.CRAFTING_CUSTOM_ANVIL_CATEGORY);
    }

    public static void rebuildClient(Minecraft minecraft, ClientRecipeBook book) {
        book.rebuildCollections();
        ClientPacketListener connection = minecraft.getConnection();
        if (connection != null && minecraft.level != null) {
            connection.searchTrees().updateRecipes(book, minecraft.level);
        }
        if (minecraft.screen instanceof RecipeUpdateListener listener) { listener.recipesUpdated(); }
    }

    // 旧版全局分类图标是 NPC 魔杖加复制工具 放在工作台配方书页签上
    public static RecipeBookComponent.TabInfo globalCarpentryTab() {
        return new RecipeBookComponent.TabInfo(
                customIcon(CustomItems.wand, Items.CRAFTING_TABLE),
                Optional.of(customIcon(CustomItems.cloner, Items.CRAFTING_TABLE)),
                ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY
        );
    }

    private static List<RecipeBookComponent.TabInfo> carpentryTabs() {
        return List.of(
                new RecipeBookComponent.TabInfo(new ItemStack(Items.COMPASS), Optional.empty(), CARPENTRY_SEARCH),
                new RecipeBookComponent.TabInfo(customIcon(CustomBlocks.carpenty_item, Items.CRAFTING_TABLE), Optional.empty(), ClientRecipeRegister.CRAFTING_CUSTOM_ANVIL_CATEGORY)
        );
    }

    // 注册事件还没把动态物品写进静态字段时退回原版图标 正常进游戏后走不到这里
    private static ItemStack customIcon(@Nullable Item custom, Item fallback) {
        return new ItemStack(custom == null ? fallback : custom);
    }

    // 26.1 展示条目不再带配方 id 只能拿结果物品先筛再用完整展示比对回客户端同步的 RecipeCarpentry
    public static @Nullable RecipeCarpentry findCarpentry(RecipeDisplayEntry entry) {
        RecipeBookCategory category = entry.category();
        if (category != ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY
                && category != ClientRecipeRegister.CRAFTING_CUSTOM_ANVIL_CATEGORY) {
            return null;
        }
        RecipeController controller = RecipeController.getInstance();
        if (controller == null) { return null; }
        List<INpcRecipe> recipes = category == ClientRecipeRegister.CRAFTING_CUSTOM_GLOBAL_CATEGORY
                ? controller.getAllGlobalRecipes()
                : controller.getAllAnvilRecipes();
        RecipeDisplay display = entry.display();
        for (INpcRecipe wrapper : recipes) {
            if (!(wrapper instanceof RecipeCarpentry recipe) || recipe.recipeBookCategory() != category) { continue; }
            if (!sameResult(recipe, display)) { continue; }
            for (RecipeDisplay candidate : recipe.display()) {
                if (candidate.equals(display)) { return recipe; }
            }
        }
        return null;
    }

    private static boolean sameResult(RecipeCarpentry recipe, RecipeDisplay display) {
        if (!(display.result() instanceof SlotDisplay.ItemStackSlotDisplay resultDisplay)) { return false; }
        ItemStack result = recipe.getResultItem(RegistryAccess.EMPTY);
        return !result.isEmpty() && resultDisplay.stack().equals(ItemStackTemplate.fromNonEmptyStack(result));
    }

    // 真实背包物品堆加精确配料判定 原版按种类汇总会跳过损坏 附魔 改名物品 木工配方会因此灰掉或被过滤藏起
    public static final class ExactStackedItemContents extends StackedItemContents {

        private final List<ItemStack> stacks = new ArrayList<>();
        private @Nullable Map<List<SlotDisplay>, RecipeCarpentry> carpentryRecipes;

        @Override
        public void clear() {
            super.clear();
            stacks.clear();
            carpentryRecipes = null;
        }

        @Override
        public void accountSimpleStack(ItemStack stack) {
            if (!stack.isEmpty()) { stacks.add(stack.copy()); }
            super.accountSimpleStack(stack);
        }

        @Override
        public boolean canCraft(List<? extends StackedContents.IngredientInfo<Holder<Item>>> contents, StackedContents.Output<Holder<Item>> output) {
            if (output != null || !requiresExactMatch(contents)) { return super.canCraft(contents, output); }
            List<Ingredient> ingredients = new ArrayList<>(contents.size());
            for (StackedContents.IngredientInfo<Holder<Item>> info : contents) { ingredients.add((Ingredient) info); }
            // 只有木工配方走真实物品堆 其他配方保持原版汇总结果
            RecipeCarpentry recipe = carpentryRecipes().get(displayKey(ingredients));
            if (recipe == null) { return super.canCraft(contents, output); }
            return matches(ingredients, recipe);
        }

        // 纯按物品种类的配料原版汇总就够用 只有带组件等非简单配料才需要逐堆比对
        private static boolean requiresExactMatch(List<? extends StackedContents.IngredientInfo<Holder<Item>>> contents) {
            boolean hasNonSimple = false;
            for (StackedContents.IngredientInfo<Holder<Item>> info : contents) {
                if (!(info instanceof Ingredient ingredient)) { return false; }
                if (!ingredient.isSimple()) { hasNonSimple = true; }
            }
            return hasNonSimple;
        }

        // 按服务端换料判定 recipe.matchesIngredient 匹配 忽略耐久或数据的配方会放宽 其余严格按组件模板
        private boolean matches(List<Ingredient> ingredients, RecipeCarpentry recipe) {
            int required = ingredients.size();
            if (required == 0) { return false; }
            List<ItemStack> tokens = new ArrayList<>();
            for (ItemStack stack : stacks) {
                if (stack.isEmpty()) { continue; }
                int units = Math.min(stack.getCount(), required);
                for (int unit = 0; unit < units; unit++) { tokens.add(stack); }
            }
            if (tokens.size() < required) { return false; }
            List<List<Integer>> acceptable = new ArrayList<>(required);
            for (Ingredient ingredient : ingredients) {
                List<Integer> candidates = new ArrayList<>();
                for (int token = 0; token < tokens.size(); token++) {
                    if (recipe.matchesIngredient(ingredient, tokens.get(token))) { candidates.add(token); }
                }
                if (candidates.isEmpty()) { return false; }
                acceptable.add(candidates);
            }
            int[] tokenOwner = new int[tokens.size()];
            Arrays.fill(tokenOwner, -1);
            for (int cell = 0; cell < required; cell++) {
                if (!assign(cell, acceptable, tokenOwner, new boolean[tokens.size()])) { return false; }
            }
            return true;
        }

        // 同一种物品可能同时满足多个材料格 用增广路分配 免得先占掉别的格唯一能用的那一堆
        private static boolean assign(int cell, List<List<Integer>> acceptable, int[] tokenOwner, boolean[] seen) {
            for (int token : acceptable.get(cell)) {
                if (seen[token]) { continue; }
                seen[token] = true;
                if (tokenOwner[token] == -1 || assign(tokenOwner[token], acceptable, tokenOwner, seen)) {
                    tokenOwner[token] = cell;
                    return true;
                }
            }
            return false;
        }

        private static List<SlotDisplay> displayKey(List<Ingredient> ingredients) {
            List<SlotDisplay> key = new ArrayList<>(ingredients.size());
            for (Ingredient ingredient : ingredients) { key.add(ingredient.display()); }
            return key;
        }

        // 每次重新填充材料清空后重建 客户端配方重发或重载后下一轮判定用新配方
        private Map<List<SlotDisplay>, RecipeCarpentry> carpentryRecipes() {
            if (carpentryRecipes == null) {
                Map<List<SlotDisplay>, RecipeCarpentry> index = new HashMap<>();
                RecipeController controller = RecipeController.getInstance();
                if (controller != null) {
                    for (INpcRecipe wrapper : controller.getAllGlobalRecipes()) { addRecipe(index, wrapper); }
                    for (INpcRecipe wrapper : controller.getAllAnvilRecipes()) { addRecipe(index, wrapper); }
                }
                carpentryRecipes = index;
            }
            return carpentryRecipes;
        }

        private static void addRecipe(Map<List<SlotDisplay>, RecipeCarpentry> index, INpcRecipe wrapper) {
            if (!(wrapper instanceof RecipeCarpentry recipe)) { return; }
            List<Ingredient> requirements = recipe.placementInfo().ingredients();
            if (requirements.isEmpty()) { return; }
            // 同材料的配方只要有一个放开耐久或数据 服务端摆料就按放宽口径 客户端跟随
            index.merge(displayKey(requirements), recipe,
                    (first, second) -> first.getIgnoreDamage() || first.getIgnoreNBT() ? first : second);
        }
    }

    public static final class CarpentryRecipeBookComponent extends RecipeBookComponent<ContainerCarpentryBench> {

        private static final WidgetSprites FILTER_BUTTON_SPRITES = new WidgetSprites(
                Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
                Identifier.withDefaultNamespace("recipe_book/filter_disabled"),
                Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted"),
                Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted")
        );
        private static final Component ONLY_CRAFTABLES_TOOLTIP = Component.translatable("gui.recipebook.toggleRecipes.craftable");

        public CarpentryRecipeBookComponent(ContainerCarpentryBench menu) {
            super(menu, carpentryTabs());
        }

        @Override
        protected boolean isCraftingSlot(Slot slot) {
            return this.menu.getResultSlot() == slot || this.menu.getInputGridSlots().contains(slot);
        }

        private boolean canDisplay(RecipeDisplay display) {
            int gridWidth = this.menu.getGridWidth();
            int gridHeight = this.menu.getGridHeight();
            if (display instanceof ShapedCraftingRecipeDisplay shaped) {
                return gridWidth >= shaped.width() && gridHeight >= shaped.height();
            }
            if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
                return gridWidth * gridHeight >= shapeless.ingredients().size();
            }
            return false;
        }

        @Override
        protected void fillGhostRecipe(GhostSlots ghostSlots, RecipeDisplay recipe, ContextMap context) {
            ghostSlots.setResult(this.menu.getResultSlot(), context, recipe.result());
            if (recipe instanceof ShapedCraftingRecipeDisplay shaped) {
                List<Slot> inputSlots = this.menu.getInputGridSlots();
                PlaceRecipeHelper.placeRecipe(
                        this.menu.getGridWidth(),
                        this.menu.getGridHeight(),
                        shaped.width(),
                        shaped.height(),
                        shaped.ingredients(),
                        (ingredient, gridIndex, gridXPos, gridYPos) -> ghostSlots.setInput(inputSlots.get(gridIndex), context, ingredient)
                );
            } else if (recipe instanceof ShapelessCraftingRecipeDisplay shapeless) {
                List<Slot> inputSlots = this.menu.getInputGridSlots();
                int slotCount = Math.min(shapeless.ingredients().size(), inputSlots.size());
                for (int i = 0; i < slotCount; i++) {
                    ghostSlots.setInput(inputSlots.get(i), context, shapeless.ingredients().get(i));
                }
            }
        }

        @Override
        protected WidgetSprites getFilterButtonTextures() { return FILTER_BUTTON_SPRITES; }

        @Override
        protected Component getRecipeFilterName() { return ONLY_CRAFTABLES_TOOLTIP; }

        @Override
        protected void selectMatchingRecipes(RecipeCollection collection, StackedItemContents stackedContents) {
            collection.selectRecipes(stackedContents, this::canDisplay);
        }
    }
}
