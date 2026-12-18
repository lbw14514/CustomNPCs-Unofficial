package noppes.npcs.controllers.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.IPos;
import noppes.npcs.api.gui.ICompassData;
import noppes.npcs.api.handler.data.IPlayerData;
import noppes.npcs.api.wrapper.BlockPosWrapper;
import noppes.npcs.constants.EnumQuestTask;
import noppes.npcs.util.ValueUtil;

public class PlayerCompassData implements ICompassData, IPlayerData {

    protected static final String dataName = "CompassData";

    public String npc = "";
    public String name = "";
    public String title = "";
    public BlockPos pos = BlockPos.ZERO;
    public boolean showQuestName = true;
    public boolean showTaskProgress = true;
    public boolean showOfPlayer = true;
    public boolean showDial = true;
    public boolean isCustomPoint = false;
    public boolean questLogIsFast = false;
    public boolean isFlat = false;
    public ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, Level.OVERWORLD.identifier());
    public int questID;
    public int color = (int) (Math.random() * 16777215.0);
    private int range = 5;
    private int taskType = 0;
    public final float[] screenPos = new float[] { 0.145f, 0.765f };
    public float scale = 1.0f;
    public float incline = 0.0f;
    public float rot = 0.0f;

    @Override
    public CompoundTag save(CompoundTag compound) {
        CompoundTag compassNbt = new CompoundTag();
        compassNbt.putString("Name", name);
        compassNbt.putString("Title", title);
        compassNbt.putString("NPCName", npc);
        compassNbt.putString("DimensionID", dimension.identifier().toString());
        compassNbt.putIntArray("BlockPos", new int[] { pos.getX(), pos.getY(), pos.getZ() });
        compassNbt.putInt("Range", range);
        compassNbt.putInt("Type", taskType);
        compassNbt.putBoolean("ShowOfPlayer", showOfPlayer);
        compassNbt.putBoolean("IsCustomPoint", isCustomPoint);
        compassNbt.putBoolean("QuestLogIsFast", questLogIsFast);
        compassNbt.putBoolean("IsShowDial", showDial);
        compassNbt.putBoolean("IsFlat", isFlat);
        compassNbt.putFloat("Scale", scale);
        compassNbt.putFloat("Rotation", rot);
        compassNbt.putFloat("Incline", incline);
        compassNbt.putByteArray("Showed", new byte[] { (byte) (showQuestName ? 1 : 0), (byte) (showTaskProgress ? 1 : 0) });
        ListTag scP = new ListTag();
        scP.add(FloatTag.valueOf(screenPos[0]));
        scP.add(FloatTag.valueOf(screenPos[1]));
        compassNbt.put("ScreenPos", scP);
        compound.put(dataName, compassNbt);
        return compound;
    }

    @Override
    public void load(CompoundTag compound) {
        if (compound == null || !compound.contains(dataName)) { return; }
        CompoundTag compassNbt = compound.getCompoundOrEmpty(dataName);
        name = compassNbt.getStringOr("Name", "");
        title = compassNbt.getStringOr("Title", "");
        npc = compassNbt.getStringOr("NPCName", "");
        int[] p = compassNbt.getIntArray("BlockPos").orElse(new int[0]);
        if (p.length >= 3) { pos = new BlockPos(p[0], p[1], p[2]); }
        if (compassNbt.contains("DimensionID")) { // in 1.12.2
            switch (compassNbt.getIntOr("DimensionID", 0)) {
                case -1: setDimensionID(Level.NETHER.identifier().toString()); break;
                case 1: setDimensionID(Level.END.identifier().toString()); break;
                default: setDimensionID(Level.OVERWORLD.identifier().toString()); break;
            }
        }
        else { setDimensionID(compassNbt.getStringOr("DimensionID", "")); }
        setRange(compassNbt.getIntOr("Range", 0));
        setTaskType(compassNbt.getIntOr("Type", 0));
        isCustomPoint = compassNbt.getBooleanOr("IsCustomPoint", false);
        questLogIsFast = compassNbt.getBooleanOr("QuestLogIsFast", false);
        isFlat = compassNbt.getBooleanOr("IsFlat", false);
        if (compassNbt.contains("IsShowDial")) { showDial = compassNbt.getBooleanOr("IsShowDial", false); }
        if (compassNbt.contains("ShowOfPlayer")) { showOfPlayer = compassNbt.getBooleanOr("ShowOfPlayer", false); }
        scale = compassNbt.getFloatOr("Scale", 0.0f);
        rot = compassNbt.getFloatOr("Rotation", 0.0f);
        incline = compassNbt.getFloatOr("Incline", 0.0f);
        ListTag list = compassNbt.getListOrEmpty("ScreenPos");
        if (list.size() >= 2) {
            screenPos[0] = list.getFloatOr(0, 0.0f);
            screenPos[1] = list.getFloatOr(1, 0.0f);
        }
        byte[] s = compassNbt.getByteArray("Showed").orElse(new byte[0]);
        if (s.length >= 2) {
            showQuestName = s[0] == (byte) 1;
            showTaskProgress = s[1] == (byte) 1;
        }
    }

    @Override
    public String getDimensionID() { return dimension.identifier().toString(); }

    @Override
    public String getName() { return name; }

    @Override
    public String getNPCName() { return npc; }

    @Override
    public IPos getPos() {
        Level level = null;
        if (CustomNpcs.Server != null) { level = CustomNpcs.Server.getLevel(dimension); }
        return new BlockPosWrapper(level, pos);
    }

    @Override
    public int getRange() { return range; }

    @Override
    public String getTitle() { return title; }

    @Override
    public int getTaskType() { return taskType; }

    @Override
    public boolean isCustomPoint() { return isCustomPoint; }

    @Override
    public boolean getShowOfPlayer() { return showOfPlayer; }

    @Override
    public boolean isShowDial() { return showDial; }

    @Override
    public boolean isFlat() { return isFlat; }

    @Override
    public void setDimensionID(String dimensionId) {
        ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, Identifier.parse(dimensionId));
        if (CustomNpcs.Server == null || CustomNpcs.Server.getLevel(dim) != null) { dimension = dim; }
    }

    @Override
    public void setName(String nameIn) {
        if (nameIn != null) { name = nameIn; }
    }

    @Override
    public void setNPCName(String npcName) {
        if (npcName != null) { npc = npcName; }
    }

    @Override
    public void setPos(int x, int y, int z) { pos = new BlockPos(x, y, z); }

    @Override
    public void setPos(IPos posIn) { pos = posIn.getMCBlockPos(); }

    @Override
    public void setRange(int rangeIn) {
        if (rangeIn < 0) { rangeIn *= -1; }
        range = ValueUtil.correctInt(rangeIn, 3, 64);
    }

    @Override
    public void setIsCustomPoint(boolean showIn) { isCustomPoint = showIn; }

    @Override
    public void setShowOfPlayer(boolean show) { showOfPlayer = show; }

    @Override
    public void setShowDial(boolean show) { showDial = show; }

    @Override
    public void setIsFlat(boolean flat) { isFlat = flat; }

    @Override
    public void setTitle(String titleIn) {
        if (titleIn != null) { title = titleIn; }
    }

    @Override
    public void setTaskType(int typeIn) {
        if (typeIn < 0) { typeIn *= -1; }
        taskType = typeIn % EnumQuestTask.values().length;
    }

}
