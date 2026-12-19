package noppes.npcs.client.gui.recipebook;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.OverlayRecipeComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeCollection;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.world.item.crafting.display.ShapedCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import noppes.npcs.CustomNpcs;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 旧版 CustomOverlayRecipeComponent 的等价实现 4x4 木工配方沿用 32 像素按钮与自定义贴图 超出原版 3x3 预差的条目才接管
@OnlyIn(Dist.CLIENT)
public class CustomOverlayRecipeComponent extends OverlayRecipeComponent {

    private static final Identifier CUSTOM_RECIPE_BOOK_LOCATION = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/gui/recipe_book.png");
    private static final int CUSTOM_BUTTON_SIZE = 32;
    private static final float ITEM_RENDER_SCALE = 0.375F;

    private final List<OverlayButton> recipeButtons = new ArrayList<>();
    private RecipeCollection collection = RecipeCollection.EMPTY;
    @Nullable
    private RecipeDisplayId lastRecipeClicked;
    private boolean usingCustomLayout;
    private boolean customVisible;
    private int x;
    private int y;
    private int buttonSize;
    private int columns;
    private float time;

    public CustomOverlayRecipeComponent() {
        super(() -> 0, false);
    }

    @Override
    public void init(RecipeCollection collectionIn, ContextMap context, boolean isFiltering, int buttonX, int buttonY, int centerX, int centerY, float buttonWidth) {
        collection = collectionIn;
        List<RecipeDisplayEntry> craftable = collectionIn.getSelectedRecipes(RecipeCollection.CraftableStatus.CRAFTABLE);
        List<RecipeDisplayEntry> notCraftable = isFiltering
                ? Collections.emptyList()
                : collectionIn.getSelectedRecipes(RecipeCollection.CraftableStatus.NOT_CRAFTABLE);
        int total = craftable.size() + notCraftable.size();
        usingCustomLayout = false;
        for (int i = 0; i < total; i++) {
            RecipeDisplayEntry entry = i < craftable.size() ? craftable.get(i) : notCraftable.get(i - craftable.size());
            if (needsWidePreview(entry.display())) { usingCustomLayout = true; break; }
        }
        if (!usingCustomLayout) {
            // 原版 3x3 与熔炉配方交给父类 保持原生表现
            super.init(collectionIn, context, isFiltering, buttonX, buttonY, centerX, centerY, buttonWidth);
            recipeButtons.clear();
            return;
        }
        super.setVisible(false);
        customVisible = true;
        buttonSize = CUSTOM_BUTTON_SIZE;
        columns = total <= 16 ? 4 : 5;
        int rows = (int) Math.ceil((float) total / columns);
        int panelWidth = Math.min(total, columns) * buttonSize + 8;
        int panelHeight = rows * buttonSize + 8;
        x = buttonX;
        y = buttonY;
        if (x + panelWidth > centerX + 50) { x = centerX + 50 - panelWidth; }
        if (y + panelHeight > centerY + 50) { y = centerY + 50 - panelHeight; }
        if (y < centerY - 100) { y = centerY - 100; }
        int guiWidth = Minecraft.getInstance().getWindow().getGuiScaledWidth();
        int guiHeight = Minecraft.getInstance().getWindow().getGuiScaledHeight();
        x = Mth.clamp(x, 2, Math.max(2, guiWidth - panelWidth - 2));
        y = Mth.clamp(y, 2, Math.max(2, guiHeight - panelHeight - 2));
        recipeButtons.clear();
        for (int i = 0; i < total; i++) {
            boolean canCraft = i < craftable.size();
            RecipeDisplayEntry entry = canCraft ? craftable.get(i) : notCraftable.get(i - craftable.size());
            int buttonXPos = x + 4 + buttonSize * (i % columns);
            int buttonYPos = y + 5 + buttonSize * (i / columns);
            recipeButtons.add(new OverlayButton(entry, buttonXPos, buttonYPos, canCraft, layout(entry.display(), context)));
        }
        lastRecipeClicked = null;
    }

    private static boolean needsWidePreview(RecipeDisplay display) {
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            return shaped.width() > 3 || shaped.height() > 3;
        }
        if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            return shapeless.ingredients().size() > 9;
        }
        return false;
    }

    // 不走原版写死的 3x3 摆位 4x4 的 16 个材料格全部排进 32 像素按钮
    private static List<IngredientPos> layout(RecipeDisplay display, ContextMap context) {
        List<IngredientPos> result = new ArrayList<>();
        if (display instanceof ShapedCraftingRecipeDisplay shaped) {
            List<SlotDisplay> ingredients = shaped.ingredients();
            for (int row = 0; row < shaped.height(); row++) {
                for (int col = 0; col < shaped.width(); col++) {
                    int index = row * shaped.width() + col;
                    if (index >= ingredients.size()) { continue; }
                    List<ItemStack> items = ingredients.get(index).resolveForStacks(context);
                    if (!items.isEmpty()) { result.add(new IngredientPos(3 + col * 7, 3 + row * 7, items)); }
                }
            }
        } else if (display instanceof ShapelessCraftingRecipeDisplay shapeless) {
            int count = shapeless.ingredients().size();
            int layoutColumns = count > 9 ? 4 : 3;
            for (int i = 0; i < count; i++) {
                List<ItemStack> items = shapeless.ingredients().get(i).resolveForStacks(context);
                if (!items.isEmpty()) {
                    result.add(new IngredientPos(3 + (i % layoutColumns) * 7, 3 + (i / layoutColumns) * 7, items));
                }
            }
        }
        return result;
    }

    @Override
    public RecipeCollection getRecipeCollection() { return collection; }

    @Override
    public @Nullable RecipeDisplayId getLastRecipeClicked() {
        return usingCustomLayout ? lastRecipeClicked : super.getLastRecipeClicked();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!usingCustomLayout) { return super.mouseClicked(event, doubleClick); }
        if (!customVisible || event.button() != 0) { return false; }
        for (OverlayButton button : recipeButtons) {
            if (button.contains(event.x(), event.y())) {
                lastRecipeClicked = button.entry().id();
                return true;
            }
        }
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        if (!usingCustomLayout) {
            super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
            return;
        }
        if (!customVisible) { return; }
        time += partialTicks;
        int rows = (int) Math.ceil((float) recipeButtons.size() / columns);
        int panelWidth = Math.min(recipeButtons.size(), columns) * buttonSize + 8;
        int panelHeight = rows * buttonSize + 8;
        graphics.fill(x - 1, y - 1, x + panelWidth + 1, y + panelHeight + 1, 0xFF2B2118);
        graphics.fill(x, y, x + panelWidth, y + panelHeight, 0xFFC6B798);
        OverlayButton hovered = null;
        for (OverlayButton button : recipeButtons) {
            boolean hover = button.contains(mouseX, mouseY);
            if (hover) { hovered = button; }
            int u = button.craftable() ? 0 : 33;
            int v = hover ? 33 : 0;
            graphics.blit(RenderPipelines.GUI_TEXTURED, CUSTOM_RECIPE_BOOK_LOCATION,
                    button.x(), button.y(), (float) u, (float) v, buttonSize, buttonSize, 256, 256);
            for (IngredientPos pos : button.ingredients()) {
                if (pos.items().isEmpty()) { continue; }
                ItemStack stack = pos.items().get(Mth.floor(time / 30.0F) % pos.items().size());
                graphics.pose().pushMatrix();
                graphics.pose().translate(button.x() + 2 + pos.x(), button.y() + 2 + pos.y());
                graphics.pose().scale(ITEM_RENDER_SCALE, ITEM_RENDER_SCALE);
                graphics.pose().translate(-8.0F, -8.0F);
                graphics.item(stack, 0, 0);
                graphics.pose().popMatrix();
            }
        }
        if (hovered != null) {
            boolean shaped = hovered.entry().display() instanceof ShapedCraftingRecipeDisplay;
            Component type = Component.translatable("item.craft.type." + shaped);
            graphics.centeredText(Minecraft.getInstance().font, type,
                    hovered.x() + buttonSize / 2, hovered.y() - 12, 0xFFFFFFFF);
        }
    }

    @Override
    public void setVisible(boolean visible) {
        if (usingCustomLayout) {
            customVisible = visible;
            super.setVisible(false);
        } else {
            super.setVisible(visible);
        }
    }

    @Override
    public boolean isVisible() {
        return usingCustomLayout ? customVisible : super.isVisible();
    }

    private record IngredientPos(int x, int y, List<ItemStack> items) {}

    private record OverlayButton(RecipeDisplayEntry entry, int x, int y, boolean craftable, List<IngredientPos> ingredients) {
        public boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + CUSTOM_BUTTON_SIZE && mouseY >= y && mouseY < y + CUSTOM_BUTTON_SIZE;
        }
    }
}
