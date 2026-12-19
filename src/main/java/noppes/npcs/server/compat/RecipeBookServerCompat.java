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

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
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
    private static final Field RECIPES_FIELD = findField("recipes");
    private static final Field ALL_DISPLAYS_FIELD = findField("allDisplays");
    private static final Field RECIPE_TO_DISPLAY_FIELD = findField("recipeToDisplay");
    private static final Map<RecipeManager, InjectionState> STATES = new WeakHashMap<>();
    private static final Map<UUID, SentState> SENT = new HashMap<>();

    private RecipeBookServerCompat() {}

    private static Field findField(String name) {
        try {
            Field field = RecipeManager.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            LogWriter.error("RecipeManager 缺少配方书展示字段 " + name + " 自定义木工配方书同步停用", e);
            return null;
        }
    }

    public static void rebuild(MinecraftServer server) {
        if (server == null || RECIPES_FIELD == null || ALL_DISPLAYS_FIELD == null || RECIPE_TO_DISPLAY_FIELD == null) { return; }
        RecipeManager manager = server.getRecipeManager();
        try {
            RecipeMap currentMap = (RecipeMap) RECIPES_FIELD.get(manager);
            InjectionState old = STATES.get(manager);
            List<RecipeHolder<?>> baseline = new ArrayList<>();
            for (RecipeHolder<?> holder : currentMap.values()) {
                if (old == null || !old.injectedGameplayHolders.contains(holder)) { baseline.add(holder); }
            }
            Set<ResourceKey<?>> usedKeys = new HashSet<>();
            for (RecipeHolder<?> holder : baseline) { usedKeys.add(holder.id()); }

            RecipeController controller = RecipeController.getInstance();
            List<RecipeHolder<?>> combined = new ArrayList<>(baseline);
            List<RecipeHolder<?>> displayHolders = new ArrayList<>();
            Map<ResourceKey<Recipe<?>>, RecipeCarpentry> customByKey = new IdentityHashMap<>();
            List<RecipeHolder<?>> globalHolders = new ArrayList<>();
            for (RecipeCarpentry recipe : controller.getRecipeBookRecipes(true)) {
                ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, recipe.getId());
                if (!usedKeys.add(key)) {
                    LogWriter.warn("木工配方 " + recipe.getId() + " 与已有配方标识冲突 跳过配方书注入");
                    continue;
                }
                RecipeHolder<?> holder = new RecipeHolder<>(key, recipe);
                globalHolders.add(holder);
                combined.add(holder);
                customByKey.put(key, recipe);
            }
            displayHolders.addAll(combined);
            for (RecipeCarpentry recipe : controller.getRecipeBookRecipes(false)) {
                ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, recipe.getId());
                if (!usedKeys.add(key)) { continue; }
                RecipeHolder<?> holder = new RecipeHolder<>(key, recipe);
                displayHolders.add(holder);
                customByKey.put(key, recipe);
            }

            RecipeMap gameplayMap = RecipeMap.create(combined);
            FeatureFlagSet flags = server.getWorldData().enabledFeatures();
            List<RecipeManager.ServerDisplayInfo> allDisplays = unpackDisplays(displayHolders, flags);
            Map<ResourceKey<Recipe<?>>, List<RecipeManager.ServerDisplayInfo>> recipeToDisplay = new IdentityHashMap<>();
            InjectionState next = new InjectionState();
            next.injectedGameplayHolders.addAll(globalHolders);
            next.keys.addAll(customByKey.keySet());
            for (RecipeManager.ServerDisplayInfo info : allDisplays) {
                RecipeCarpentry custom = customByKey.get(info.parent().id());
                if (custom != null) { next.displays.add(new CustomDisplay(info.display(), custom)); }
                recipeToDisplay.computeIfAbsent(info.parent().id(), key -> new ArrayList<>()).add(info);
            }

            RECIPES_FIELD.set(manager, gameplayMap);
            ALL_DISPLAYS_FIELD.set(manager, allDisplays);
            RECIPE_TO_DISPLAY_FIELD.set(manager, recipeToDisplay);
            STATES.put(manager, next);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LogWriter.error("注入自定义木工配方书展示失败", e);
        }
    }

    public static void syncToPlayer(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) { return; }
        rebuild(server);
        InjectionState state = STATES.get(server.getRecipeManager());
        if (state == null) { return; }

        ServerRecipeBook book = player.getRecipeBook();
        SentState previous = SENT.get(player.getUUID());
        if (previous != null) {
            for (ResourceKey<Recipe<?>> key : previous.keys) {
                if (!state.keys.contains(key)) { book.remove(key); }
            }
        }
        for (ResourceKey<Recipe<?>> key : state.keys) { book.add(key); }

        Set<RecipeDisplayId> desiredIds = new HashSet<>();
        List<ClientboundRecipeBookAddPacket.Entry> additions = new ArrayList<>(state.displays.size());
        for (CustomDisplay display : state.displays) {
            desiredIds.add(display.entry.id());
            additions.add(new ClientboundRecipeBookAddPacket.Entry(display.entry, false, display.recipe.isKnown()));
        }
        if (previous != null) {
            List<RecipeDisplayId> removals = new ArrayList<>();
            for (RecipeDisplayId id : previous.displayIds) {
                if (!desiredIds.contains(id)) { removals.add(id); }
            }
            if (!removals.isEmpty()) { player.connection.send(new ClientboundRecipeBookRemovePacket(removals)); }
        }
        if (!additions.isEmpty()) { player.connection.send(new ClientboundRecipeBookAddPacket(additions, false)); }
        SENT.put(player.getUUID(), new SentState(Set.copyOf(state.keys), Set.copyOf(desiredIds)));
    }

    @SubscribeEvent
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        MinecraftServer server = event.getPlayerList().getServer();
        rebuild(server);
        List<ServerPlayer> players = event.getRelevantPlayers().toList();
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

    private record SentState(Set<ResourceKey<Recipe<?>>> keys, Set<RecipeDisplayId> displayIds) {}
}
