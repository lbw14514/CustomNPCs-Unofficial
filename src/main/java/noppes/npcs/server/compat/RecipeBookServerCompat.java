package noppes.npcs.server.compat;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundRecipeBookAddPacket;
import net.minecraft.network.protocol.game.ClientboundRecipeBookRemovePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplayEntry;
import net.minecraft.world.item.crafting.display.RecipeDisplayId;
import net.minecraft.stats.ServerRecipeBook;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.RecipeController;
import noppes.npcs.controllers.data.RecipeCarpentry;
import noppes.npcs.shared.common.util.LogWriter;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

@EventBusSubscriber(modid = CustomNpcs.MODID)
public final class RecipeBookServerCompat {

    // 26.1 的展示表是 RecipeManager 的私有快照 没有公开的动态注册口 只能在服务端线程替换这三项
    // 用私有查找的 MethodHandle 替代 Field.setAccessible 并先核对字段类型与修饰符
    private static final VarHandle RECIPES = findHandle("recipes", RecipeMap.class);
    private static final VarHandle ALL_DISPLAYS = findHandle("allDisplays", List.class);
    private static final VarHandle RECIPE_TO_DISPLAY = findHandle("recipeToDisplay", Map.class);
    private static final Map<RecipeManager, InjectionState> STATES = new WeakHashMap<>();
    private static final Map<UUID, SentState> SENT = new HashMap<>();

    private RecipeBookServerCompat() {}

    private static VarHandle findHandle(String name, Class<?> expectedType) {
        try {
            Field field = RecipeManager.class.getDeclaredField(name);
            int modifiers = field.getModifiers();
            if (Modifier.isStatic(modifiers) || Modifier.isFinal(modifiers) || !expectedType.isAssignableFrom(field.getType())) {
                throw new IllegalStateException("字段类型或修饰符不符合预期 实际为 " + field.getType().getName());
            }
            return MethodHandles.privateLookupIn(RecipeManager.class, MethodHandles.lookup()).unreflectVarHandle(field);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            LogWriter.error("RecipeManager 缺少可写的字段 " + name + " 只停用依赖它的配方注入 其余配方功能照旧", e);
            return null;
        }
    }

    public static void rebuild(MinecraftServer server) {
        if (server == null) { return; }
        boolean canRecipes = RECIPES != null;
        boolean canDisplays = ALL_DISPLAYS != null && RECIPE_TO_DISPLAY != null;
        if (!canRecipes && !canDisplays) { return; }
        RecipeManager manager = server.getRecipeManager();
        try {
            InjectionState old = STATES.get(manager);
            List<RecipeHolder<?>> baseline = new ArrayList<>();
            for (RecipeHolder<?> holder : manager.getRecipes()) {
                if (old == null || !old.injectedGameplayHolders.contains(holder)) { baseline.add(holder); }
            }
            Set<ResourceKey<?>> usedKeys = new HashSet<>();
            for (RecipeHolder<?> holder : baseline) { usedKeys.add(holder.id()); }

            RecipeController controller = RecipeController.getInstance();
            List<RecipeHolder<?>> combined = new ArrayList<>(baseline);
            List<RecipeHolder<?>> displayHolders = new ArrayList<>(baseline);
            Map<ResourceKey<Recipe<?>>, RecipeCarpentry> customByKey = new IdentityHashMap<>();
            List<RecipeHolder<?>> globalHolders = new ArrayList<>();
            // 全局配方不论是否在配方书展示都要进合成表 否则隐藏展示的配方连普通工作台手动合成都失效
            if (canRecipes) {
                List<RecipeCarpentry> globalRecipes = new ArrayList<>(controller.getCraftingRecipes(true));
                globalRecipes.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
                for (RecipeCarpentry recipe : globalRecipes) {
                    ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, recipe.getId());
                    if (!usedKeys.add(key)) {
                        LogWriter.warn("木工配方 " + recipe.getId() + " 与已有配方标识冲突 跳过配方书注入");
                        continue;
                    }
                    RecipeHolder<?> holder = new RecipeHolder<>(key, recipe);
                    globalHolders.add(holder);
                    combined.add(holder);
                    if (canDisplays && recipe.showInRecipeBook()) {
                        displayHolders.add(holder);
                        customByKey.put(key, recipe);
                    }
                }
            }
            if (canDisplays) {
                for (RecipeCarpentry recipe : controller.getRecipeBookRecipes(false)) {
                    ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, recipe.getId());
                    if (!usedKeys.add(key)) { continue; }
                    RecipeHolder<?> holder = new RecipeHolder<>(key, recipe);
                    displayHolders.add(holder);
                    customByKey.put(key, recipe);
                }
            }

            RecipeMap gameplayMap = canRecipes ? RecipeMap.create(combined) : null;
            FeatureFlagSet flags = server.getWorldData().enabledFeatures();
            List<RecipeManager.ServerDisplayInfo> allDisplays = canDisplays ? unpackDisplays(displayHolders, flags) : List.of();
            Map<ResourceKey<Recipe<?>>, List<RecipeManager.ServerDisplayInfo>> recipeToDisplay = new IdentityHashMap<>();
            InjectionState next = new InjectionState();
            next.injectedGameplayHolders.addAll(globalHolders);
            next.keys.addAll(customByKey.keySet());
            if (canDisplays) {
                for (RecipeManager.ServerDisplayInfo info : allDisplays) {
                    RecipeCarpentry custom = customByKey.get(info.parent().id());
                    if (custom != null) { next.displays.add(new CustomDisplay(info.display(), custom)); }
                    recipeToDisplay.computeIfAbsent(info.parent().id(), key -> new ArrayList<>()).add(info);
                }
            }

            Object oldRecipes = canRecipes ? RECIPES.get(manager) : null;
            Object oldDisplays = canDisplays ? ALL_DISPLAYS.get(manager) : null;
            Object oldRecipeToDisplay = canDisplays ? RECIPE_TO_DISPLAY.get(manager) : null;
            boolean recipesWritten = false;
            boolean displaysWritten = false;
            boolean mappingWritten = false;
            try {
                if (canRecipes) {
                    RECIPES.set(manager, gameplayMap);
                    recipesWritten = true;
                }
                if (canDisplays) {
                    ALL_DISPLAYS.set(manager, allDisplays);
                    displaysWritten = true;
                    RECIPE_TO_DISPLAY.set(manager, recipeToDisplay);
                    mappingWritten = true;
                }
                if (canRecipes && (RECIPES.get(manager) != gameplayMap || manager.recipeMap() != gameplayMap)) {
                    throw new IllegalStateException("配方管理器回读的配方表与写入不一致");
                }
                if (canDisplays) {
                    if (ALL_DISPLAYS.get(manager) != allDisplays || RECIPE_TO_DISPLAY.get(manager) != recipeToDisplay) {
                        throw new IllegalStateException("配方管理器回读的展示表与写入不一致");
                    }
                    if (!allDisplays.isEmpty()) {
                        int lastIndex = allDisplays.size() - 1;
                        RecipeManager.ServerDisplayInfo tail = manager.getRecipeFromDisplay(new RecipeDisplayId(lastIndex));
                        if (tail == null || tail.parent() != allDisplays.get(lastIndex).parent()) {
                            throw new IllegalStateException("展示编号无法解析回末尾配方");
                        }
                    }
                }
                STATES.put(manager, next);
            } catch (RuntimeException e) {
                // 三个字段要么一起生效要么恢复原样 不留半注入的展示表
                try {
                    if (recipesWritten) { RECIPES.set(manager, oldRecipes); }
                    if (displaysWritten) { ALL_DISPLAYS.set(manager, oldDisplays); }
                    if (mappingWritten) { RECIPE_TO_DISPLAY.set(manager, oldRecipeToDisplay); }
                } catch (RuntimeException restoreError) {
                    e.addSuppressed(restoreError);
                }
                throw e;
            }
        } catch (RuntimeException e) {
            LogWriter.error("注入自定义木工配方失败 已恢复原配方状态 木工台手动合成不受影响", e);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) { return; }
        RecipeManager manager = server.getRecipeManager();
        if (!STATES.containsKey(manager)) { rebuild(server); }
        InjectionState state = STATES.get(manager);
        if (state == null) { return; }

        ServerRecipeBook book = player.getRecipeBook();
        SentState previous = SENT.get(player.getUUID());
        if (previous != null) {
            for (ResourceKey<Recipe<?>> oldKey : previous.keys) {
                if (!state.keys.contains(oldKey)) { book.remove(oldKey); }
            }
        }
        for (ResourceKey<Recipe<?>> key : state.keys) { book.add(key); }
        Set<RecipeDisplayId> desiredIds = new HashSet<>();
        List<ClientboundRecipeBookAddPacket.Entry> additions = new ArrayList<>(state.displays.size());
        for (CustomDisplay display : state.displays) {
            desiredIds.add(display.entry.id());
            additions.add(new ClientboundRecipeBookAddPacket.Entry(display.entry, false, display.recipe.isKnown()));
        }
        // 同一展示编号的配方结果或材料改了也要重发 客户端按编号覆盖旧条目
        if (previous != null && previous.keys.equals(state.keys) && previous.entries.equals(additions)) { return; }
        if (previous != null) {
            List<RecipeDisplayId> removals = new ArrayList<>();
            for (RecipeDisplayId id : previous.displayIds) {
                if (!desiredIds.contains(id)) { removals.add(id); }
            }
            if (!removals.isEmpty()) { player.connection.send(new ClientboundRecipeBookRemovePacket(removals)); }
        }
        if (!additions.isEmpty()) { player.connection.send(new ClientboundRecipeBookAddPacket(additions, false)); }
        SENT.put(player.getUUID(), new SentState(Set.copyOf(state.keys), List.copyOf(additions), Set.copyOf(desiredIds)));
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        rebuild(server);
        List<ServerPlayer> players = event.getRelevantPlayers().toList();
        for (ServerPlayer player : players) { SENT.remove(player.getUUID()); }
        // 原版随后会用 replace=true 重发自身配方书 必须等它清完再补发自定义条目
        server.execute(() -> {
            for (ServerPlayer player : players) {
                if (player.connection != null && !player.isRemoved()) { syncToPlayer(player); }
            }
        });
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { syncToPlayer(player); }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) { SENT.remove(player.getUUID()); }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STATES.remove(event.getServer().getRecipeManager());
        SENT.clear();
    }

    private static List<RecipeManager.ServerDisplayInfo> unpackDisplays(Iterable<RecipeHolder<?>> holders, FeatureFlagSet flags) {
        List<RecipeManager.ServerDisplayInfo> result = new ArrayList<>();
        Map<String, Integer> recipeGroups = new HashMap<>();
        for (RecipeHolder<?> holder : holders) {
            Recipe<?> recipe = holder.value();
            OptionalInt groupId = recipe.group().isEmpty()
                    ? OptionalInt.empty()
                    : OptionalInt.of(recipeGroups.computeIfAbsent(recipe.group(), key -> recipeGroups.size()));
            Optional<List<Ingredient>> requirements = recipe.isSpecial()
                    ? Optional.empty()
                    : Optional.of(recipe.placementInfo().ingredients());
            for (RecipeDisplay display : recipe.display()) {
                if (!display.isEnabled(flags)) { continue; }
                RecipeDisplayId id = new RecipeDisplayId(result.size());
                RecipeDisplayEntry entry = new RecipeDisplayEntry(id, display, groupId, recipe.recipeBookCategory(), requirements);
                result.add(new RecipeManager.ServerDisplayInfo(entry, holder));
            }
        }
        return result;
    }

    private static final class InjectionState {
        private final Set<RecipeHolder<?>> injectedGameplayHolders = Collections.newSetFromMap(new IdentityHashMap<>());
        private final Set<ResourceKey<Recipe<?>>> keys = new HashSet<>();
        private final List<CustomDisplay> displays = new ArrayList<>();
    }

    private record CustomDisplay(RecipeDisplayEntry entry, RecipeCarpentry recipe) {}

    private record SentState(Set<ResourceKey<Recipe<?>>> keys, List<ClientboundRecipeBookAddPacket.Entry> entries,
                             Set<RecipeDisplayId> displayIds) {}
}
