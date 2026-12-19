package noppes.npcs.server.compat;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import noppes.npcs.controllers.data.RecipeCarpentry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 木工配方的材料是带组件的具体物品堆 原版按物品种类从堆叠统计里挑料会抓错耐久附魔改名物品
public final class RecipePlacementCompat {
    private static final int GRID_SLOT_LIMIT = 64;

    private RecipePlacementCompat() {}

    public static RecipeBookMenu.PostPlaceAction place(AbstractCraftingMenu menu, RecipeCarpentry recipe,
                                                       boolean useMaxItems, boolean allowDroppingItemsToClear,
                                                       Inventory inventory) {
        List<Slot> inputSlots = menu.getInputGridSlots();
        int gridWidth = menu.getGridWidth();
        int gridHeight = menu.getGridHeight();
        int gridSize = gridWidth * gridHeight;
        if (gridSize <= 0 || inputSlots.size() < gridSize || recipe == null) {
            return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
        }
        ItemStack[] grid = new ItemStack[gridSize];
        for (int i = 0; i < gridSize; i++) { grid[i] = inputSlots.get(i).getItem().copy(); }
        InventorySnapshot inventoryBefore = InventorySnapshot.capture(inventory);

        CandidateResult best = recipe.isShaped()
                ? bestShaped(recipe, grid, gridWidth, gridHeight, inventoryBefore, allowDroppingItemsToClear)
                : bestShapeless(recipe, grid, gridWidth, gridHeight, inventoryBefore, allowDroppingItemsToClear);
        if (best == null) { return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE; }

        int target;
        int flexCount = best.evaluator.flexCount();
        if (useMaxItems) {
            target = best.capacity;
            if (target <= 0) { return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE; }
            // 已经匹配且没有可再补的一层 只保持现状
            if (best.matchesExisting && target <= best.minCount) { return RecipeBookMenu.PostPlaceAction.NOTHING; }
        } else if (best.matchesExisting) {
            target = best.minCount + 1;
            if (target > GRID_SLOT_LIMIT) { return RecipeBookMenu.PostPlaceAction.NOTHING; }
        } else {
            target = 1;
        }
        if (target <= 0 || !best.evaluator.feasible(target, flexCount == 0 ? null : new int[flexCount])) {
            return best.matchesExisting ? RecipeBookMenu.PostPlaceAction.NOTHING : RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
        }

        // 只退回挡住配方或材料不匹配的格子 能继续用的已有材料原样留在格子里
        for (int gridIndex : best.conflicts) {
            Slot slot = inputSlots.get(gridIndex);
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) { continue; }
            ItemStack returned = stack.copy();
            slot.set(ItemStack.EMPTY);
            inventory.placeItemBackInInventory(returned, false);
        }

        ItemStack[] remainingGrid = new ItemStack[gridSize];
        for (int i = 0; i < gridSize; i++) { remainingGrid[i] = inputSlots.get(i).getItem().copy(); }
        Evaluator actual = new Evaluator(recipe, best.cells, remainingGrid, InventorySnapshot.capture(inventory));
        int[] flexTypes = new int[actual.flexCount()];
        if (!actual.feasible(target, actual.flexCount() == 0 ? null : flexTypes)) {
            inventory.setChanged();
            return RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE;
        }
        actual.applyPlacement(target, flexTypes, inputSlots, inventory);
        inventory.setChanged();
        return RecipeBookMenu.PostPlaceAction.NOTHING;
    }

    private static CandidateResult bestShaped(RecipeCarpentry recipe, ItemStack[] grid, int gridWidth, int gridHeight,
                                              InventorySnapshot inventory, boolean allowDropping) {
        int width = recipe.getWidth();
        int height = recipe.getHeight();
        if (width <= 0 || height <= 0 || width > gridWidth || height > gridHeight) { return null; }
        int preferredRow = height < gridHeight / 2.0F ? net.minecraft.util.Mth.floor(gridHeight / 2.0F - height / 2.0F) : 0;
        int preferredCol = width < gridWidth / 2.0F ? net.minecraft.util.Mth.floor(gridWidth / 2.0F - width / 2.0F) : 0;
        List<int[]> anchors = new ArrayList<>();
        anchors.add(new int[]{preferredRow, preferredCol});
        for (int row = 0; row + height <= gridHeight; row++) {
            for (int col = 0; col + width <= gridWidth; col++) {
                if (row != preferredRow || col != preferredCol) { anchors.add(new int[]{row, col}); }
            }
        }
        List<Ingredient> ingredients = recipe.getIngredients();
        CandidateResult best = null;
        for (int[] anchor : anchors) {
            for (int mirror = 0; mirror < 2; mirror++) {
                if (mirror == 1 && width == 1) { continue; }
                List<Cell> cells = new ArrayList<>();
                boolean[] required = new boolean[grid.length];
                for (int row = 0; row < height; row++) {
                    for (int col = 0; col < width; col++) {
                        int ingredientIndex = row * width + col;
                        if (ingredientIndex >= ingredients.size()) { continue; }
                        Ingredient ingredient = ingredients.get(ingredientIndex);
                        if (ingredient == null || ingredient.isEmpty()) { continue; }
                        int targetCol = anchor[1] + (mirror == 1 ? width - 1 - col : col);
                        int gridIndex = (anchor[0] + row) * gridWidth + targetCol;
                        cells.add(new Cell(gridIndex, ingredient));
                        required[gridIndex] = true;
                    }
                }
                if (cells.isEmpty()) { continue; }
                List<Integer> conflicts = new ArrayList<>();
                for (int i = 0; i < grid.length; i++) {
                    if (grid[i].isEmpty()) { continue; }
                    boolean keep = false;
                    if (required[i]) {
                        for (Cell cell : cells) {
                            if (cell.gridIndex == i && recipe.matchesIngredient(cell.ingredient, grid[i])) {
                                keep = true;
                                break;
                            }
                        }
                    }
                    if (!keep) { conflicts.add(i); }
                }
                CandidateResult candidate = evaluate(recipe, cells, conflicts, grid, inventory, allowDropping);
                best = better(best, candidate);
            }
        }
        return best;
    }

    private static CandidateResult bestShapeless(RecipeCarpentry recipe, ItemStack[] grid, int gridWidth, int gridHeight,
                                                 InventorySnapshot inventory, boolean allowDropping) {
        List<Ingredient> ingredients = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient != null && !ingredient.isEmpty()) { ingredients.add(ingredient); }
        }
        int size = grid.length;
        if (ingredients.isEmpty() || ingredients.size() > size) { return null; }
        List<Existing> existing = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            if (!grid[i].isEmpty()) { existing.add(new Existing(i, grid[i])); }
        }
        existing.sort(Comparator.comparingInt((Existing e) -> -e.stack.getCount()));
        if (existing.isEmpty()) {
            List<Cell> cells = new ArrayList<>();
            for (int i = 0; i < ingredients.size(); i++) { cells.add(new Cell(i, ingredients.get(i))); }
            return evaluate(recipe, cells, List.of(), grid, inventory, allowDropping);
        }
        ShapelessSearch search = new ShapelessSearch(recipe, ingredients, existing, inventory, grid, allowDropping);
        search.run();
        return search.best;
    }

    private static CandidateResult evaluate(RecipeCarpentry recipe, List<Cell> cells, List<Integer> conflicts,
                                            ItemStack[] grid, InventorySnapshot inventory, boolean allowDropping) {
        if (cells.isEmpty()) { return null; }
        InventorySnapshot snapshot = inventory.copy();
        int[] conflictArray = new int[conflicts.size()];
        for (int i = 0; i < conflictArray.length; i++) {
            int gridIndex = conflicts.get(i);
            conflictArray[i] = gridIndex;
            if (!grid[gridIndex].isEmpty()) { snapshot.placeBack(grid[gridIndex]); }
        }
        if (!allowDropping && snapshot.dropped > 0) { return null; }
        ItemStack[] remaining = Arrays.copyOf(grid, grid.length);
        for (int gridIndex : conflictArray) { remaining[gridIndex] = ItemStack.EMPTY; }
        Evaluator evaluator = new Evaluator(recipe, cells, remaining, snapshot);
        int capacity = evaluator.maxLayers();
        boolean matchesExisting = conflictArray.length == 0;
        int minCount = Integer.MAX_VALUE;
        for (Cell cell : cells) {
            ItemStack stack = remaining[cell.gridIndex];
            if (stack.isEmpty()) { matchesExisting = false; }
            else { minCount = Math.min(minCount, stack.getCount()); }
        }
        if (minCount == Integer.MAX_VALUE) {
            matchesExisting = false;
            minCount = 0;
        }
        int keptUnits = 0;
        for (ItemStack stack : remaining) { keptUnits += stack.getCount(); }
        return new CandidateResult(cells, conflictArray, evaluator, capacity, keptUnits, matchesExisting, minCount);
    }

    private static CandidateResult better(CandidateResult current, @Nullable CandidateResult candidate) {
        if (candidate == null) { return current; }
        if (current == null) { return candidate; }
        if (candidate.keptUnits != current.keptUnits) {
            return candidate.keptUnits > current.keptUnits ? candidate : current;
        }
        if (candidate.capacity != current.capacity) {
            return candidate.capacity > current.capacity ? candidate : current;
        }
        if (candidate.conflicts.length != current.conflicts.length) {
            return candidate.conflicts.length < current.conflicts.length ? candidate : current;
        }
        return current;
    }

    private record Cell(int gridIndex, Ingredient ingredient) {}

    private record Existing(int gridIndex, ItemStack stack) {}

    private static final class CandidateResult {
        final List<Cell> cells;
        final int[] conflicts;
        final Evaluator evaluator;
        final int capacity;
        final int keptUnits;
        final boolean matchesExisting;
        final int minCount;

        CandidateResult(List<Cell> cells, int[] conflicts, Evaluator evaluator, int capacity,
                        int keptUnits, boolean matchesExisting, int minCount) {
            this.cells = cells;
            this.conflicts = conflicts;
            this.evaluator = evaluator;
            this.capacity = capacity;
            this.keptUnits = keptUnits;
            this.matchesExisting = matchesExisting;
            this.minCount = minCount;
        }
    }

    private static final class ShapelessSearch {
        private final RecipeCarpentry recipe;
        private final List<Ingredient> ingredients;
        private final List<Existing> existing;
        private final InventorySnapshot inventory;
        private final ItemStack[] grid;
        private final boolean allowDropping;
        private final int[] assigned;
        private final boolean[] usedIngredients;
        private final int[] remainingUnits;
        private final long[] signatures;
        private final int totalExistingUnits;
        private CandidateResult best;

        ShapelessSearch(RecipeCarpentry recipe, List<Ingredient> ingredients, List<Existing> existing,
                        InventorySnapshot inventory, ItemStack[] grid, boolean allowDropping) {
            this.recipe = recipe;
            this.ingredients = ingredients;
            this.existing = existing;
            this.inventory = inventory;
            this.grid = grid;
            this.allowDropping = allowDropping;
            assigned = new int[existing.size()];
            Arrays.fill(assigned, -1);
            usedIngredients = new boolean[ingredients.size()];
            remainingUnits = new int[existing.size() + 1];
            for (int i = existing.size() - 1; i >= 0; i--) {
                remainingUnits[i] = remainingUnits[i + 1] + existing.get(i).stack.getCount();
            }
            totalExistingUnits = remainingUnits[0];
            signatures = new long[ingredients.size()];
            for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
                long signature = 0L;
                for (int i = 0; i < existing.size(); i++) {
                    if (recipe.matchesIngredient(ingredients.get(ingredient), existing.get(i).stack)) {
                        signature |= 1L << i;
                    }
                }
                for (int i = 0; i < inventory.items.length; i++) {
                    if (!inventory.items[i].isEmpty() && recipe.matchesIngredient(ingredients.get(ingredient), inventory.items[i])) {
                        signature |= 1L << (existing.size() + i);
                    }
                }
                signatures[ingredient] = signature;
            }
        }

        void run() { search(0, 0); }

        private void search(int position, int keptUnits) {
            if (best != null && best.keptUnits == totalExistingUnits && best.capacity == GRID_SLOT_LIMIT) { return; }
            if (best != null) {
                int upperBound = keptUnits + remainingUnits[position];
                if (upperBound < best.keptUnits) { return; }
                if (upperBound == best.keptUnits && best.capacity == GRID_SLOT_LIMIT) { return; }
            }
            if (position == existing.size()) {
                evaluateLeaf(keptUnits);
                return;
            }
            Existing current = existing.get(position);
            Set<Long> triedSignatures = new HashSet<>();
            for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
                if (usedIngredients[ingredient]) { continue; }
                if (!recipe.matchesIngredient(ingredients.get(ingredient), current.stack)) { continue; }
                if (!triedSignatures.add(signatures[ingredient])) { continue; }
                usedIngredients[ingredient] = true;
                assigned[position] = ingredient;
                search(position + 1, keptUnits + current.stack.getCount());
                assigned[position] = -1;
                usedIngredients[ingredient] = false;
            }
            search(position + 1, keptUnits);
        }

        private void evaluateLeaf(int keptUnits) {
            List<Cell> cells = new ArrayList<>();
            boolean[] occupied = new boolean[grid.length];
            List<Integer> conflicts = new ArrayList<>();
            for (int i = 0; i < existing.size(); i++) {
                Existing slot = existing.get(i);
                if (assigned[i] >= 0) {
                    cells.add(new Cell(slot.gridIndex, ingredients.get(assigned[i])));
                    occupied[slot.gridIndex] = true;
                } else {
                    conflicts.add(slot.gridIndex);
                }
            }
            int empty = 0;
            for (int ingredient = 0; ingredient < ingredients.size(); ingredient++) {
                if (usedIngredients[ingredient]) { continue; }
                while (empty < occupied.length && occupied[empty]) { empty++; }
                if (empty >= occupied.length) { return; }
                cells.add(new Cell(empty, ingredients.get(ingredient)));
                occupied[empty] = true;
                empty++;
            }
            CandidateResult candidate = evaluate(recipe, cells, conflicts, grid, inventory, allowDropping);
            if (candidate != null && candidate.keptUnits != keptUnits) { return; }
            best = better(best, candidate);
        }
    }

    private static final class InventorySnapshot {
        private final ItemStack[] items;
        private ItemStack offhand;
        private int selected;
        private int dropped;

        private InventorySnapshot(ItemStack[] items) { this.items = items; }

        static InventorySnapshot capture(Inventory inventory) {
            List<ItemStack> source = inventory.getNonEquipmentItems();
            ItemStack[] items = new ItemStack[source.size()];
            for (int i = 0; i < source.size(); i++) { items[i] = source.get(i).copy(); }
            InventorySnapshot snapshot = new InventorySnapshot(items);
            snapshot.offhand = inventory.getItem(Inventory.SLOT_OFFHAND).copy();
            snapshot.selected = inventory.getSelectedSlot();
            return snapshot;
        }

        InventorySnapshot copy() {
            ItemStack[] copiedItems = new ItemStack[items.length];
            for (int i = 0; i < items.length; i++) { copiedItems[i] = items[i].copy(); }
            InventorySnapshot copy = new InventorySnapshot(copiedItems);
            copy.offhand = offhand.copy();
            copy.selected = selected;
            return copy;
        }

        private ItemStack getItem(int slot) {
            if (slot < items.length) { return items[slot]; }
            return slot == Inventory.SLOT_OFFHAND ? offhand : ItemStack.EMPTY;
        }

        private static boolean hasSpace(ItemStack slotStack, ItemStack added) {
            return !slotStack.isEmpty()
                    && ItemStack.isSameItemSameComponents(slotStack, added)
                    && slotStack.isStackable()
                    && slotStack.getCount() < slotStack.getMaxStackSize();
        }

        private int slotWithSpace(ItemStack stack) {
            if (hasSpace(getItem(selected), stack)) { return selected; }
            if (hasSpace(getItem(Inventory.SLOT_OFFHAND), stack)) { return Inventory.SLOT_OFFHAND; }
            for (int i = 0; i < items.length; i++) {
                if (hasSpace(items[i], stack)) { return i; }
            }
            return -1;
        }

        private int freeSlot() {
            for (int i = 0; i < items.length; i++) {
                if (items[i].isEmpty()) { return i; }
            }
            return -1;
        }

        private void setItem(int slot, ItemStack stack) {
            if (slot < items.length) { items[slot] = stack; }
            else if (slot == Inventory.SLOT_OFFHAND) { offhand = stack; }
        }

        // 与 Inventory.placeItemBackInInventory 同样按选中槽 副手 背包顺序堆叠 放不下才计为掉落
        void placeBack(ItemStack stack) {
            ItemStack copy = stack.copy();
            while (!copy.isEmpty()) {
                int slot = slotWithSpace(copy);
                if (slot == -1) { slot = freeSlot(); }
                if (slot == -1) {
                    dropped += copy.getCount();
                    copy.setCount(0);
                    break;
                }
                int space = copy.getMaxStackSize() - getItem(slot).getCount();
                if (space <= 0) {
                    dropped += copy.getCount();
                    copy.setCount(0);
                    break;
                }
                ItemStack part = copy.split(space);
                ItemStack slotStack = getItem(slot);
                if (slotStack.isEmpty()) {
                    setItem(slot, part.copy());
                } else if (slotStack.isDamaged()) {
                    setItem(slot, part.copy());
                } else {
                    slotStack.grow(part.getCount());
                }
            }
        }
    }

    private static final class Evaluator {
        private static final class Type {
            final ItemStack sample;
            int available;

            Type(ItemStack sample) {
                this.sample = sample;
            }
        }

        private final RecipeCarpentry recipe;
        private final List<Cell> cells;
        private final ItemStack[] grid;
        private final List<Type> types = new ArrayList<>();
        private final int[] fixedTypes;
        private final int[] flexCells;
        private final int[][] acceptedTypes;

        Evaluator(RecipeCarpentry recipe, List<Cell> cells, ItemStack[] grid, InventorySnapshot inventory) {
            this.recipe = recipe;
            this.cells = cells;
            this.grid = grid;
            for (int i = 0; i < inventory.items.length; i++) {
                ItemStack stack = inventory.items[i];
                if (stack.isEmpty()) { continue; }
                Type type = findType(stack);
                if (type == null) {
                    ItemStack sample = stack.copyWithCount(1);
                    type = new Type(sample);
                    type.available = stack.getCount();
                    types.add(type);
                } else {
                    type.available += stack.getCount();
                }
            }
            fixedTypes = new int[cells.size()];
            Arrays.fill(fixedTypes, -1);
            int flexCount = 0;
            for (int i = 0; i < cells.size(); i++) {
                ItemStack existing = grid[cells.get(i).gridIndex];
                if (existing.isEmpty()) { flexCount++; }
                else {
                    Type type = findType(existing);
                    if (type != null) { fixedTypes[i] = types.indexOf(type); }
                }
            }
            flexCells = new int[flexCount];
            int flexIndex = 0;
            for (int i = 0; i < cells.size(); i++) {
                if (grid[cells.get(i).gridIndex].isEmpty()) { flexCells[flexIndex++] = i; }
            }
            acceptedTypes = new int[flexCells.length][];
            for (int flex = 0; flex < flexCells.length; flex++) {
                Cell cell = cells.get(flexCells[flex]);
                List<Integer> accepted = new ArrayList<>();
                for (int type = 0; type < types.size(); type++) {
                    if (recipe.matchesIngredient(cell.ingredient, types.get(type).sample)) { accepted.add(type); }
                }
                acceptedTypes[flex] = accepted.stream().mapToInt(Integer::intValue).toArray();
            }
        }

        int flexCount() { return flexCells.length; }

        private Type findType(ItemStack stack) {
            for (Type type : types) {
                if (ItemStack.isSameItemSameComponents(type.sample, stack)) { return type; }
            }
            return null;
        }

        private static int slotLimit(ItemStack stack) {
            return Math.min(GRID_SLOT_LIMIT, stack.getMaxStackSize());
        }

        int maxLayers() {
            int low = 1;
            int high = GRID_SLOT_LIMIT;
            int best = 0;
            while (low <= high) {
                int mid = (low + high) >>> 1;
                if (feasible(mid, null)) {
                    best = mid;
                    low = mid + 1;
                } else {
                    high = mid - 1;
                }
            }
            return best;
        }

        // 已有匹配堆只能补同组件物品 空格可选任一合格组件 固定缺口先扣库存再做空格到组件类型的二分匹配
        boolean feasible(int target, @Nullable int[] flexTypeOut) {
            if (target <= 0 || target > GRID_SLOT_LIMIT) { return false; }
            int typeCount = types.size();
            int[] remaining = new int[typeCount];
            for (int i = 0; i < typeCount; i++) { remaining[i] = types.get(i).available; }
            for (int i = 0; i < cells.size(); i++) {
                ItemStack existing = grid[cells.get(i).gridIndex];
                if (existing.isEmpty()) { continue; }
                if (target > slotLimit(existing)) { return false; }
                int need = target - existing.getCount();
                if (need <= 0) { continue; }
                int type = fixedTypes[i];
                if (type < 0 || remaining[type] < need) { return false; }
                remaining[type] -= need;
            }
            int flexCount = flexCells.length;
            if (flexCount == 0) { return true; }
            if (flexTypeOut != null) { Arrays.fill(flexTypeOut, -1); }
            int[] offsets = new int[typeCount + 1];
            int slotCount = 0;
            for (int type = 0; type < typeCount; type++) {
                offsets[type] = slotCount;
                Type candidate = types.get(type);
                if (remaining[type] >= target && target <= slotLimit(candidate.sample)) {
                    slotCount += Math.min(flexCount, remaining[type] / target);
                }
            }
            offsets[typeCount] = slotCount;
            if (slotCount < flexCount) { return false; }
            int[] slotType = new int[slotCount];
            for (int type = 0; type < typeCount; type++) {
                Arrays.fill(slotType, offsets[type], offsets[type + 1], type);
            }
            int[] slotMatch = new int[slotCount];
            Arrays.fill(slotMatch, -1);
            for (int flex = 0; flex < flexCount; flex++) {
                if (!augment(flex, remaining, target, offsets, slotType, slotMatch, new boolean[slotCount])) {
                    return false;
                }
            }
            if (flexTypeOut != null) {
                for (int slot = 0; slot < slotCount; slot++) {
                    if (slotMatch[slot] >= 0) { flexTypeOut[slotMatch[slot]] = slotType[slot]; }
                }
            }
            return true;
        }

        private boolean augment(int flex, int[] remaining, int target, int[] offsets, int[] slotType,
                                int[] slotMatch, boolean[] seen) {
            for (int type : acceptedTypes[flex]) {
                if (remaining[type] < target || target > slotLimit(types.get(type).sample)) { continue; }
                for (int slot = offsets[type]; slot < offsets[type + 1]; slot++) {
                    if (seen[slot]) { continue; }
                    seen[slot] = true;
                    if (slotMatch[slot] == -1
                            || augment(slotMatch[slot], remaining, target, offsets, slotType, slotMatch, seen)) {
                        slotMatch[slot] = flex;
                        return true;
                    }
                }
            }
            return false;
        }

        private record Transfer(int sourceSlot, int amount) {}

        void applyPlacement(int target, int[] flexTypes, List<Slot> inputSlots, Inventory inventory) {
            List<ItemStack> inventoryItems = inventory.getNonEquipmentItems();
            int[] remainingCounts = new int[inventoryItems.size()];
            for (int i = 0; i < remainingCounts.length; i++) { remainingCounts[i] = inventoryItems.get(i).getCount(); }
            List<List<Transfer>> draws = new ArrayList<>(cells.size());
            int flex = 0;
            for (int i = 0; i < cells.size(); i++) {
                Cell cell = cells.get(i);
                ItemStack existing = inputSlots.get(cell.gridIndex).getItem();
                int need;
                int type;
                if (existing.isEmpty()) {
                    need = target;
                    type = flexTypes[flex++];
                } else {
                    need = Math.max(0, target - existing.getCount());
                    type = fixedTypes[i];
                }
                List<Transfer> transfers = new ArrayList<>();
                if (need > 0) {
                    ItemStack sample = types.get(type).sample;
                    int left = need;
                    for (int source = 0; source < inventoryItems.size() && left > 0; source++) {
                        if (remainingCounts[source] <= 0) { continue; }
                        if (!ItemStack.isSameItemSameComponents(sample, inventoryItems.get(source))) { continue; }
                        int amount = Math.min(left, remainingCounts[source]);
                        remainingCounts[source] -= amount;
                        left -= amount;
                        transfers.add(new Transfer(source, amount));
                    }
                }
                draws.add(transfers);
            }
            for (int i = 0; i < cells.size(); i++) {
                Cell cell = cells.get(i);
                Slot slot = inputSlots.get(cell.gridIndex);
                ItemStack current = slot.getItem();
                List<Transfer> transfers = draws.get(i);
                if (transfers.isEmpty()) { continue; }
                if (current.isEmpty()) {
                    ItemStack built = ItemStack.EMPTY;
                    for (Transfer transfer : transfers) {
                        ItemStack taken = inventory.removeItem(transfer.sourceSlot, transfer.amount);
                        if (built.isEmpty()) { built = taken.copy(); }
                        else { built.grow(taken.getCount()); }
                    }
                    slot.set(built);
                } else {
                    for (Transfer transfer : transfers) {
                        ItemStack taken = inventory.removeItem(transfer.sourceSlot, transfer.amount);
                        current.grow(taken.getCount());
                    }
                    slot.setChanged();
                }
            }
        }
    }
}
