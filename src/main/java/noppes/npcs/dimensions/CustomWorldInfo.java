package noppes.npcs.dimensions;

import com.mojang.logging.LogUtils;
import com.mojang.serialization.Lifecycle;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.timers.TimerQueue;
import net.neoforged.neoforge.common.CommonHooks;
import noppes.npcs.api.INbt;
import noppes.npcs.api.handler.data.IWorldInfo;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.util.ValueUtil;
import org.slf4j.Logger;

import java.util.*;

public class CustomWorldInfo extends PrimaryLevelData implements IWorldInfo {

    private static final Logger LOGGER = LogUtils.getLogger();
    private String dimensionId = "";

    // 26.1 的 LevelSettings 是不可变记录，改设置只能整体替换，不再走旧 mixin accessor
    private LevelSettings settings;
    private WorldOptions worldOptions;
    private PrimaryLevelData.SpecialWorldProperty specialWorldProperty;
    private Lifecycle worldGenSettingsLifecycle;
    private LevelData.RespawnData respawnData = LevelData.RespawnData.DEFAULT;
    private long gameTime;
    private int versionId;
    private boolean initialized;
    private final Set<String> knownServerBrands = new LinkedHashSet<>();
    private boolean wasModded;
    private final Set<String> removedFeatureFlags = new LinkedHashSet<>();
    private boolean confirmedExperimentalWarning;
    private GameRules gameRules;
    // 以下数据 26.1 已迁出 level.dat 各自改为 SavedData，保留字段只为旧自定义维度 NBT 不丢
    private int playerDataVersion;
    private CompoundTag loadedPlayerTag;
    private UUID wanderingTraderId;
    private int wanderingTraderSpawnDelay;
    private int wanderingTraderSpawnChance;
    private CompoundTag customBossEvents;
    private CompoundTag endDragonFightData;
    private WorldBorder.Settings worldBorder = WorldBorder.Settings.DEFAULT;
    private int clearWeatherTime;
    private boolean raining;
    private int rainTime;
    private boolean thundering;
    private int thunderTime;
    private long dayTime;
    private TimerQueue<MinecraftServer> scheduledEvents;
    private Tag scheduledEventsLegacy;

    @SuppressWarnings("deprecation")
    public CustomWorldInfo(CompoundTag nbt) {
        super(buildLevelSettings(nbt), parseSpecialWorldProperty(nbt), parseWorldGenSettingsLifecycle(nbt));
        load(nbt);
    }

    private static LevelSettings buildLevelSettings(CompoundTag nbt) {
        GameType gameType = nbt.contains("GameType") ? GameType.byId(nbt.getIntOr("GameType", 0)) : GameType.SURVIVAL;
        LevelSettings.DifficultySettings difficultySettings;
        if (nbt.contains("difficulty_settings")) {
            difficultySettings = LevelSettings.DifficultySettings.CODEC
                    .parse(NbtOps.INSTANCE, nbt.getCompoundOrEmpty("difficulty_settings"))
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode DifficultySettings: {}", error))
                    .orElse(LevelSettings.DifficultySettings.DEFAULT);
        } else {
            difficultySettings = new LevelSettings.DifficultySettings(
                    nbt.contains("Difficulty") ? Difficulty.byId(nbt.getByteOr("Difficulty", (byte) 0)) : Difficulty.NORMAL,
                    nbt.getBooleanOr("hardcore", false),
                    nbt.getBooleanOr("difficultyLocked", false)
            );
        }
        WorldDataConfiguration dataConfiguration = parseDataConfiguration(nbt);
        Lifecycle lifecycle = CommonHooks.parseLifecycle(nbt.getStringOr("forgeLifecycle", "stable"));
        String levelName = nbt.contains("LevelName") ? nbt.getStringOr("LevelName", "") : "custom_dimension";
        boolean allowCommands = nbt.contains("allowCommands") ? nbt.getBooleanOr("allowCommands", false) : (gameType == GameType.CREATIVE);
        return new LevelSettings(levelName, gameType, difficultySettings, allowCommands, dataConfiguration, lifecycle);
    }

    private static WorldDataConfiguration parseDataConfiguration(CompoundTag nbt) {
        if (nbt.contains("DataConfiguration")) {
            return WorldDataConfiguration.CODEC.parse(NbtOps.INSTANCE, nbt.getCompoundOrEmpty("DataConfiguration"))
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode WorldDataConfiguration: {}", error))
                    .orElseGet(CustomWorldInfo::defaultDataConfiguration);
        }
        return defaultDataConfiguration();
    }

    private static WorldDataConfiguration defaultDataConfiguration() {
        return new WorldDataConfiguration(new DataPackConfig(List.of(), List.of()), FeatureFlags.DEFAULT_FLAGS);
    }

    @SuppressWarnings("deprecation")
    private static PrimaryLevelData.SpecialWorldProperty parseSpecialWorldProperty(CompoundTag nbt) {
        PrimaryLevelData.SpecialWorldProperty[] values = PrimaryLevelData.SpecialWorldProperty.values();
        return nbt.contains("specialWorldProperty")
                ? values[Math.floorMod(nbt.getIntOr("specialWorldProperty", 0), values.length)]
                : PrimaryLevelData.SpecialWorldProperty.NONE;
    }

    private static Lifecycle parseWorldGenSettingsLifecycle(CompoundTag nbt) {
        return !nbt.contains("worldGenSettingsLifecycle") || nbt.getBooleanOr("worldGenSettingsLifecycle", true)
                ? Lifecycle.stable() : Lifecycle.experimental();
    }

    private static WorldOptions buildWorldOptions(CompoundTag nbt) {
        return new WorldOptions(nbt.getLongOr("RandomSeed", 0L),
                !nbt.contains("MapFeatures") || nbt.getBooleanOr("MapFeatures", false),
                false); // generateBonusChest
    }

    // 26.1 规则表按注册名编码，旧驼峰命名和已改名的规则解不出来时退回默认规则
    private static GameRules parseGameRules(CompoundTag nbt, FeatureFlagSet enabledFeatures) {
        if (nbt.contains("GameRules")) {
            return GameRules.codec(enabledFeatures)
                    .parse(NbtOps.INSTANCE, nbt.getCompoundOrEmpty("GameRules"))
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode GameRules: {}", error))
                    .orElseGet(() -> new GameRules(enabledFeatures));
        }
        return new GameRules(enabledFeatures);
    }

    private static WorldBorder.Settings parseWorldBorder(CompoundTag tag) {
        if (tag.contains("center_x")) {
            return WorldBorder.Settings.CODEC.parse(NbtOps.INSTANCE, tag)
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode WorldBorder.Settings: {}", error))
                    .orElse(WorldBorder.Settings.DEFAULT);
        }
        // 旧 BorderCenterX 等键按 1.21 字段含义迁移
        if (tag.contains("BorderCenterX")) {
            return new WorldBorder.Settings(
                    tag.getDoubleOr("BorderCenterX", 0.0D),
                    tag.getDoubleOr("BorderCenterZ", 0.0D),
                    tag.getDoubleOr("BorderDamagePerBlock", 0.2D),
                    tag.getDoubleOr("BorderSafeZone", 5.0D),
                    (int) tag.getDoubleOr("BorderWarningBlocks", 5.0D),
                    (int) tag.getDoubleOr("BorderWarningTime", 300.0D),
                    tag.getDoubleOr("BorderSize", 5.999997E7F),
                    tag.getLongOr("BorderSizeLerpTime", 0L),
                    tag.getDoubleOr("BorderSizeLerpTarget", 0.0D)
            );
        }
        return WorldBorder.Settings.DEFAULT;
    }

    public void load(CompoundTag nbt) {
        dimensionId = nbt.getStringOr("DimensionId", "");
        settings = buildLevelSettings(nbt);
        worldOptions = buildWorldOptions(nbt);
        specialWorldProperty = parseSpecialWorldProperty(nbt);
        worldGenSettingsLifecycle = parseWorldGenSettingsLifecycle(nbt);
        gameRules = parseGameRules(nbt, settings.dataConfiguration().enabledFeatures());
        playerDataVersion = ValueUtil.correctInt(nbt.getIntOr("playerDataVersion", 0), 0, Integer.MAX_VALUE);
        if (nbt.contains("spawn")) {
            respawnData = LevelData.RespawnData.CODEC.parse(NbtOps.INSTANCE, nbt.getCompoundOrEmpty("spawn"))
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode spawn: {}", error))
                    .orElse(LevelData.RespawnData.DEFAULT);
        } else if (nbt.contains("SpawnX") || nbt.contains("SpawnY") || nbt.contains("SpawnZ")) {
            // 旧数据只有坐标和角度没有维度字段，按主世界坐标迁移
            respawnData = LevelData.RespawnData.of(Level.OVERWORLD,
                    new BlockPos(nbt.getIntOr("SpawnX", 0), nbt.getIntOr("SpawnY", 0), nbt.getIntOr("SpawnZ", 0)),
                    nbt.getFloatOr("spawnAngle", nbt.getFloatOr("SpawnAngle", 0.0f)), 0.0f);
        } else {
            respawnData = LevelData.RespawnData.DEFAULT;
        }
        gameTime = nbt.getLongOr("Time", 0L);
        versionId = nbt.contains("version") ? nbt.getIntOr("version", 0) : super.getVersion();
        dayTime = nbt.getLongOr("DayTime", 0L);
        loadedPlayerTag = nbt.contains("Player") ? nbt.getCompoundOrEmpty("Player").copy() : null;
        initialized = !nbt.contains("initialized") || nbt.getBooleanOr("initialized", false);
        clearWeatherTime = nbt.getIntOr("clearWeatherTime", 0);
        raining = nbt.getBooleanOr("raining", false);
        rainTime = nbt.getIntOr("rainTime", 0);
        thundering = nbt.getBooleanOr("thundering", false);
        thunderTime = nbt.getIntOr("thunderTime", 0);
        customBossEvents = nbt.contains("customBossEvents") ? nbt.getCompoundOrEmpty("customBossEvents").copy() : null;
        wanderingTraderSpawnDelay = nbt.getIntOr("WanderingTraderSpawnDelay", 0);
        wanderingTraderSpawnChance = nbt.getIntOr("WanderingTraderSpawnChance", 0);
        wanderingTraderId = nbt.contains("WanderingTraderId") ? noppes.npcs.util.NbtCompat.getUUID(nbt, "WanderingTraderId") : null;
        wasModded = nbt.getBooleanOr("WasModded", false);
        scheduledEvents = null;
        scheduledEventsLegacy = null;
        Tag scheduledTag = nbt.get("ScheduledEvents");
        if (scheduledTag != null) {
            scheduledEvents = TimerQueue.CODEC.parse(NbtOps.INSTANCE, scheduledTag)
                    .resultOrPartial(error -> LOGGER.warn("Failed to decode ScheduledEvents: {}", error))
                    .orElse(null);
            // 新编解码器解不了旧回调格式时原样留存，避免丢数据
            if (scheduledEvents == null) { scheduledEventsLegacy = scheduledTag.copy(); }
        }
        confirmedExperimentalWarning = nbt.getBooleanOr("confirmedExperimentalSettings", false);
        knownServerBrands.clear();
        ListTag known = nbt.getListOrEmpty("ServerBrands");
        for (int i = 0; i < known.size(); i++) { known.getString(i).ifPresent(knownServerBrands::add); }
        removedFeatureFlags.clear();
        ListTag flags = nbt.getListOrEmpty("removed_features");
        for (int i = 0; i < flags.size(); i++) { flags.getString(i).ifPresent(removedFeatureFlags::add); }
        worldBorder = nbt.contains("WorldBorderSettings") ? parseWorldBorder(nbt.getCompoundOrEmpty("WorldBorderSettings")) : WorldBorder.Settings.DEFAULT;
        endDragonFightData = nbt.contains("DragonFight") ? nbt.getCompoundOrEmpty("DragonFight").copy() : null;
    }

    public CompoundTag save() {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("DimensionId", dimensionId);
        nbt.putInt("playerDataVersion", playerDataVersion);

        // --- LevelSettings ---
        nbt.putInt("GameType", settings.gameType().getId());
        nbt.putString("LevelName", settings.levelName());
        LevelSettings.DifficultySettings difficultySettings = settings.difficultySettings();
        nbt.putBoolean("hardcore", difficultySettings.hardcore());
        nbt.putBoolean("allowCommands", settings.allowCommands());
        nbt.putByte("Difficulty", (byte) difficultySettings.difficulty().getId());
        nbt.putString("forgeLifecycle", CommonHooks.encodeLifecycle(settings.getLifecycle()));
        WorldDataConfiguration.CODEC.encodeStart(NbtOps.INSTANCE, settings.dataConfiguration())
                .resultOrPartial((error) -> LOGGER.warn("Failed to encode WorldDataConfiguration: {}", error))
                .ifPresent((encodedTag) -> nbt.put("DataConfiguration", encodedTag));
        // 26.1 每条规则按注册名编码
        GameRules.codec(settings.dataConfiguration().enabledFeatures()).encodeStart(NbtOps.INSTANCE, gameRules)
                .resultOrPartial((error) -> LOGGER.warn("Failed to encode GameRules: {}", error))
                .ifPresent((encodedTag) -> nbt.put("GameRules", encodedTag));

        // --- WorldOptions（26.1 已迁到 WorldGenSettings SavedData，这里仍写入自定义维度自己的 NBT） ---
        nbt.putLong("RandomSeed", worldOptions.seed());
        nbt.putBoolean("MapFeatures", worldOptions.generateStructures());

        // --- Lifecycle / SpecialWorldProperty ---
        nbt.putBoolean("worldGenSettingsLifecycle", worldGenSettingsLifecycle == Lifecycle.stable());
        nbt.putInt("specialWorldProperty", specialWorldProperty.ordinal());

        // --- WorldBorder.Settings（26.1 迁到 world_border SavedData，键名换成新记录字段名） ---
        if (worldBorder != null) {
            WorldBorder.Settings.CODEC.encodeStart(NbtOps.INSTANCE, worldBorder)
                    .resultOrPartial((error) -> LOGGER.warn("Failed to encode WorldBorder.Settings: {}", error))
                    .ifPresent((tag) -> nbt.put("WorldBorderSettings", tag));
        }

        // --- EnderDragonFight（26.1 迁到 ender_dragon_fight SavedData，这里原样存取） ---
        if (endDragonFightData != null) { nbt.put("DragonFight", endDragonFightData.copy()); }

        // --- knownServerBrands / removedFeatureFlags ---
        if (!knownServerBrands.isEmpty()) {
            ListTag list = new ListTag();
            for (String brand : knownServerBrands) { list.add(StringTag.valueOf(brand)); }
            nbt.put("ServerBrands", list);
        }
        if (!removedFeatureFlags.isEmpty()) {
            ListTag list = new ListTag();
            for (String flag : removedFeatureFlags) { list.add(StringTag.valueOf(flag)); }
            nbt.put("removed_features", list);
        }

        // --- Spawn（26.1 用 RespawnData 记录坐标、角度和维度） ---
        nbt.store("spawn", LevelData.RespawnData.CODEC, respawnData);

        // --- Time ---
        nbt.putLong("Time", gameTime);
        nbt.putLong("DayTime", dayTime);

        // --- Player ---
        if (loadedPlayerTag != null) { nbt.put("Player", loadedPlayerTag.copy()); }

        // --- Version ---
        nbt.putInt("version", versionId);

        // --- Weather（26.1 迁到 WeatherData SavedData） ---
        nbt.putInt("clearWeatherTime", clearWeatherTime);
        nbt.putBoolean("raining", raining);
        nbt.putInt("rainTime", rainTime);
        nbt.putBoolean("thundering", thundering);
        nbt.putInt("thunderTime", thunderTime);

        // --- Init / difficultyLocked ---
        nbt.putBoolean("initialized", initialized);
        nbt.putBoolean("difficultyLocked", difficultySettings.locked());

        // --- customBossEvents（26.1 迁到世界级 CustomBossEvents） ---
        if (customBossEvents != null) { nbt.put("customBossEvents", customBossEvents.copy()); }

        // --- WanderingTrader ---
        nbt.putInt("WanderingTraderSpawnDelay", wanderingTraderSpawnDelay);
        nbt.putInt("WanderingTraderSpawnChance", wanderingTraderSpawnChance);
        if (wanderingTraderId != null) {
            noppes.npcs.util.NbtCompat.putUUID(nbt, "WanderingTraderId", wanderingTraderId);
        }

        // --- WasModded ---
        nbt.putBoolean("WasModded", wasModded);

        // --- ScheduledEvents（26.1 迁到 scheduled_events SavedData，改用 TimerQueue.CODEC） ---
        if (scheduledEvents != null) {
            TimerQueue.CODEC.encodeStart(NbtOps.INSTANCE, scheduledEvents)
                    .resultOrPartial((error) -> LOGGER.warn("Failed to encode ScheduledEvents: {}", error))
                    .ifPresent((tag) -> nbt.put("ScheduledEvents", tag));
        } else if (scheduledEventsLegacy != null) {
            nbt.put("ScheduledEvents", scheduledEventsLegacy.copy());
        }

        // --- Experimental warning ---
        nbt.putBoolean("confirmedExperimentalSettings", confirmedExperimentalWarning);
        return nbt;
    }

    @Override
    public LevelData.RespawnData getRespawnData() { return respawnData; }

    @Override
    public void setSpawn(LevelData.RespawnData respawnData) { this.respawnData = respawnData; }

    @Override
    public long getGameTime() { return gameTime; }

    @Override
    public void setGameTime(long time) { gameTime = time; }

    @Override
    public String getLevelName() { return settings.levelName(); }

    @Override
    public int getVersion() { return versionId; }

    @Override
    public GameType getGameType() { return settings.gameType(); }

    @Override
    public void setGameType(GameType gameType) { settings = settings.withGameType(gameType); }

    @Override
    public boolean isHardcore() { return settings.difficultySettings().hardcore(); }

    @Override
    public boolean isAllowCommands() { return settings.allowCommands(); }

    @Override
    public boolean isInitialized() { return initialized; }

    @Override
    public void setInitialized(boolean initialized) { this.initialized = initialized; }

    @Override
    public Difficulty getDifficulty() { return settings.difficultySettings().difficulty(); }

    @Override
    public void setDifficulty(Difficulty difficulty) { settings = settings.withDifficulty(difficulty); }

    @Override
    public boolean isDifficultyLocked() { return settings.difficultySettings().locked(); }

    @Override
    public void setDifficultyLocked(boolean difficultyLocked) { settings = settings.withDifficultyLock(difficultyLocked); }

    @Override
    public boolean isFlatWorld() { return specialWorldProperty == PrimaryLevelData.SpecialWorldProperty.FLAT; }

    @Override
    public boolean isDebugWorld() { return specialWorldProperty == PrimaryLevelData.SpecialWorldProperty.DEBUG; }

    @Override
    public Lifecycle worldGenSettingsLifecycle() { return worldGenSettingsLifecycle; }

    @Override
    public WorldDataConfiguration getDataConfiguration() { return settings.dataConfiguration(); }

    @Override
    public void setDataConfiguration(WorldDataConfiguration dataConfiguration) { settings = settings.withDataConfiguration(dataConfiguration); }

    @Override
    public void setModdedInfo(String serverBrand, boolean isModded) {
        knownServerBrands.add(serverBrand);
        wasModded |= isModded;
    }

    @Override
    public boolean wasModded() { return wasModded; }

    @Override
    public Set<String> getKnownServerBrands() { return Collections.unmodifiableSet(new LinkedHashSet<>(knownServerBrands)); }

    @Override
    public Set<String> getRemovedFeatureFlags() { return Collections.unmodifiableSet(new LinkedHashSet<>(removedFeatureFlags)); }

    @Override
    public LevelSettings getLevelSettings() { return settings.copy(); }

    @Override
    public boolean hasConfirmedExperimentalWarning() { return confirmedExperimentalWarning; }

    @Override
    public PrimaryLevelData withConfirmedWarning(boolean confirmedWarning) {
        confirmedExperimentalWarning = confirmedWarning;
        return this;
    }

    @Override
    public String getId() { return dimensionId; }

    @Override
    public INbt getNbt() { return new NBTWrapper(save()); }

    @Override
    public void setNbt(INbt inbt) { if (inbt != null) load(inbt.getMCNBT()); }

    @Override
    public boolean getMCConfirmedExperimentalWarning() { return confirmedExperimentalWarning; }
    @Override
    public void setMCConfirmedExperimentalWarning(boolean confirmed) { withConfirmedWarning(confirmed); }

    @Override
    public boolean getMCWasModded() { return wasModded; }
    @Override
    public void setMCWasModded(boolean wasModded) { this.wasModded = wasModded; }

    @Override
    public String[] getMCKnownServerBrands() { return knownServerBrands.toArray(new String[0]); }
    @Override
    public void setMCKnownServerBrands(String[] known) {
        knownServerBrands.clear();
        knownServerBrands.addAll(List.of(known));
    }

    @Override
    public String[] getMCRemovedFeatureFlags() { return removedFeatureFlags.toArray(new String[0]); }
    @Override
    public void setMCRemovedFeatureFlags(String[] flags) {
        removedFeatureFlags.clear();
        removedFeatureFlags.addAll(List.of(flags));
    }

    @Override
    public UUID getMCWanderingTraderId() { return wanderingTraderId; }
    @Override
    public void setMCWanderingTraderId(UUID uuid) { wanderingTraderId = uuid; }

    @Override
    public INbt getMCCustomBossEvents() {
        return customBossEvents == null ? null : new NBTWrapper(customBossEvents);
    }
    @Override
    public void setMCCustomBossEvents(INbt nbt) { customBossEvents = nbt == null ? null : nbt.getMCNBT(); }

    @Override
    public INbt getMCEndDragonFightData() {
        return endDragonFightData == null ? null : new NBTWrapper(endDragonFightData);
    }
    @Override
    public void setMCEndDragonFightData(INbt data) { endDragonFightData = data == null ? null : data.getMCNBT(); }

    @Override
    public WorldBorder.Settings getMCWorldBorder() { return worldBorder; }
    @Override
    public void setMCWorldBorder(WorldBorder.Settings worldBorder) {
        if (worldBorder != null) { this.worldBorder = worldBorder; }
    }

    @Override
    public int getMCClearWeatherTime() { return clearWeatherTime; }
    @Override
    public void setMCClearWeatherTime(int time) { clearWeatherTime = ValueUtil.correctInt(time, 0, Integer.MAX_VALUE); }

    @Override
    public Lifecycle getMCWorldGenSettingsLifecycle() { return worldGenSettingsLifecycle; }
    @Override
    public void setMCWorldGenSettingsLifecycle(boolean isStable) {
        worldGenSettingsLifecycle = isStable ? Lifecycle.stable() : Lifecycle.experimental();
    }

    @Override
    public Lifecycle getMCLifecycle() { return settings.getLifecycle(); }
    @Override
    public void setMCLifecycle(String lifecycle) { settings = settings.withLifecycle(CommonHooks.parseLifecycle(lifecycle)); }

    @Override
    public int getMCSpecialWorldProperty() { return specialWorldProperty.ordinal(); }
    @Override
    @SuppressWarnings("deprecation")
    public void setMCSpecialWorldProperty(int type) {
        PrimaryLevelData.SpecialWorldProperty[] values = PrimaryLevelData.SpecialWorldProperty.values();
        specialWorldProperty = values[Math.floorMod(type, values.length)];
    }

    @Override
    public int getMCPlayerDataVersion() { return playerDataVersion; }
    @Override
    public void setMCPlayerDataVersion(int id) { playerDataVersion = ValueUtil.correctInt(id, 0, Integer.MAX_VALUE); }

    @Override
    public int getMCWanderingTraderSpawnDelay() { return wanderingTraderSpawnDelay; }
    @Override
    public void setMCWanderingTraderSpawnDelay(int delay) { wanderingTraderSpawnDelay = ValueUtil.correctInt(delay, 0, Integer.MAX_VALUE); }

    @Override
    public int getMCWanderingTraderSpawnChance() { return wanderingTraderSpawnChance; }
    @Override
    public void setMCWanderingTraderSpawnChance(int chance) { wanderingTraderSpawnChance = ValueUtil.correctInt(chance, 0, Integer.MAX_VALUE); }

    @Override
    public GameRules getMCGameRules() { return gameRules; }

    @Override
    public long getMCSeed() { return worldOptions.seed(); }
    @Override
    public void setMCSeed(long seed) {
        worldOptions = new WorldOptions(seed, worldOptions.generateStructures(), worldOptions.generateBonusChest());
    }

    @Override
    public String getMCLevelName() { return settings.levelName(); }
    @Override
    public void setMCLevelName(String name) {
        if (name != null && !name.isEmpty()) {
            settings = new LevelSettings(name, settings.gameType(), settings.difficultySettings(),
                    settings.allowCommands(), settings.dataConfiguration(), settings.getLifecycle());
        }
    }

    @Override
    public int getMCSpawnX() { return respawnData.pos().getX(); }
    @Override
    public void setMCSpawnX(int x) {
        BlockPos pos = respawnData.pos();
        respawnData = LevelData.RespawnData.of(respawnData.dimension(), new BlockPos(x, pos.getY(), pos.getZ()), respawnData.yaw(), respawnData.pitch());
    }

    @Override
    public int getMCSpawnY() { return respawnData.pos().getY(); }
    @Override
    public void setMCSpawnY(int y) {
        BlockPos pos = respawnData.pos();
        respawnData = LevelData.RespawnData.of(respawnData.dimension(), new BlockPos(pos.getX(), y, pos.getZ()), respawnData.yaw(), respawnData.pitch());
    }

    @Override
    public int getMCSpawnZ() { return respawnData.pos().getZ(); }
    @Override
    public void setMCSpawnZ(int z) {
        BlockPos pos = respawnData.pos();
        respawnData = LevelData.RespawnData.of(respawnData.dimension(), new BlockPos(pos.getX(), pos.getY(), z), respawnData.yaw(), respawnData.pitch());
    }

    @Override
    public float getMCSpawnAngle() { return respawnData.yaw(); }
    @Override
    public void setMCSpawnAngle(float angle) {
        respawnData = LevelData.RespawnData.of(respawnData.dimension(), respawnData.pos(), angle, respawnData.pitch());
    }

    @Override
    public GameType getMCGameType() { return getGameType(); }
    @Override
    public void setMCGameType(GameType type) { setGameType(type); }
    @Override
    public void setMCGameType(int type) { setGameType(GameType.byId(type)); }

    @Override
    public boolean isMCMapFeaturesEnabled() { return worldOptions.generateStructures(); }
    @Override
    public void setMCMapFeaturesEnabled(boolean enabled) { worldOptions = worldOptions.withStructures(enabled); }

    @Override
    public boolean isMCHardcore() { return isHardcore(); }
    @Override
    public void setMCHardcore(boolean hardcore) {
        LevelSettings.DifficultySettings ds = settings.difficultySettings();
        settings = new LevelSettings(settings.levelName(), settings.gameType(),
                new LevelSettings.DifficultySettings(ds.difficulty(), hardcore, ds.locked()),
                settings.allowCommands(), settings.dataConfiguration(), settings.getLifecycle());
    }

    @Override
    public boolean isMCAllowCommands() { return isAllowCommands(); }
    @Override
    public void setMCAllowCommands(boolean allow) {
        settings = new LevelSettings(settings.levelName(), settings.gameType(), settings.difficultySettings(),
                allow, settings.dataConfiguration(), settings.getLifecycle());
    }

    @Override
    public boolean isMCInitialized() { return initialized; }
    @Override
    public void setMCInitialized(boolean init) { initialized = init; }

    @Override
    public Difficulty getMCDifficulty() { return getDifficulty(); }
    @Override
    public void setMCDifficulty(Difficulty diff) { setDifficulty(diff); }
    @Override
    public void setDifficulty(int diff) { setDifficulty(Difficulty.byId(Math.floorMod(diff, Difficulty.values().length))); }

    @Override
    public boolean isMCDifficultyLocked() { return isDifficultyLocked(); }
    @Override
    public void setMCDifficultyLocked(boolean locked) { setDifficultyLocked(locked); }

    @Override
    public boolean isMCRaining() { return raining; }
    @Override
    public void setMCRaining(boolean raining) { this.raining = raining; }

    @Override
    public int getMCRainTime() { return rainTime; }
    @Override
    public void setMCRainTime(int time) { rainTime = time; }

    @Override
    public boolean getMCThundering() { return thundering; }
    @Override
    public void setMCThundering(boolean thundering) { this.thundering = thundering; }

    @Override
    public int getMCThunderTime() { return thunderTime; }
    @Override
    public void setMCThunderTime(int time) { thunderTime = time; }

    @Override
    public long getMCGameTime() { return gameTime; }
    @Override
    public void setMCGameTime(long time) { gameTime = time; }

    @Override
    public long getMCDayTime() { return dayTime; }
    @Override
    public void setMCDayTime(long time) { dayTime = time; }

    @Override
    public int getMCVersionId() { return versionId; }
    @Override
    public void setMCVersionId(int versionId) { this.versionId = versionId; }

    @Override
    public void update() {
        DimensionHandler.getInstance().setDirty();
    }

}
