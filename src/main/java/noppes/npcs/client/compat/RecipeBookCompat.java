package noppes.npcs.client.compat;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.ExtendedRecipeBookCategory;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRecipeBookSearchCategoriesEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.util.ClientRecipeRegister;
import noppes.npcs.containers.ContainerCarpentryBench;

import java.util.List;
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

    public static final class CarpentryRecipeBookComponent extends RecipeBookComponent<ContainerCarpentryBench> {

        private static final WidgetSprites FILTER_BUTTON_SPRITES = new WidgetSprites(
                Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
                Identifier.withDefaultNamespace("recipe_book/filter_disabled"),
                Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted"),
                Identifier.withDefaultNamespace("recipe_book/filter_disabled_highlighted")
        );
        private static final Component ONLY_CRAFTABLES_TOOLTIP = Component.translatable("gui.recipebook.toggleRecipes.craftable");
        private static final List<RecipeBookComponent.TabInfo> TABS = List.of(
                new RecipeBookComponent.TabInfo(new ItemStack(Items.COMPASS), Optional.empty(), CARPENTRY_SEARCH),
                new RecipeBookComponent.TabInfo(Items.CRAFTING_TABLE, ClientRecipeRegister.CRAFTING_CUSTOM_ANVIL_CATEGORY)
        );

        public CarpentryRecipeBookComponent(ContainerCarpentryBench menu) {
            super(menu, TABS);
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
        protected void selectMatchingRecipes(net.minecraft.client.gui.screens.recipebook.RecipeCollection collection, StackedItemContents stackedContents) {
            collection.selectRecipes(stackedContents, this::canDisplay);
        }
    }
}
