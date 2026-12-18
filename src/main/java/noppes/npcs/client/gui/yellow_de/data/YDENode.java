package noppes.npcs.client.gui.yellow_de.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import noppes.npcs.util.ValueUtil;

import javax.annotation.Nonnull;

public abstract class YDENode {

    protected final @Nonnull YDEData parent;
    public EnumYDEType type = EnumYDEType.DIALOG;
    public String category = "";
    public int id = -1;
    public int x = 0;
    public int y = 0;
    public int width = 180;
    public int height = 120;
    public boolean isLock = false;

    public YDENode(@Nonnull YDEData parentIn) { parent = parentIn; }

    public void load(CompoundTag compound) {
        type = EnumYDEType.values()[ValueUtil.onlyPositiveInt(compound.getIntOr("type", 0), EnumYDEType.values().length)];
        id = compound.getIntOr("id", 0);
        x = compound.getIntOr("x", 0);
        y = compound.getIntOr("y", 0);
        width = compound.getIntOr("width", 0);
        height = compound.getIntOr("height", 0);
        isLock = compound.getBooleanOr("isLock", false);
        category = compound.getStringOr("category", "");
    }

    public CompoundTag save() {
        CompoundTag compound = new CompoundTag();
        compound.putInt("type", type.ordinal());
        compound.putInt("id", id);
        compound.putInt("x", x);
        compound.putInt("y", y);
        compound.putInt("width", width);
        compound.putInt("height", height);
        compound.putBoolean("isLock", isLock);
        compound.putString("category", category);
        return compound;
    }

    public @Nonnull YDEData getParent() { return parent; }

    public abstract Component getTitle();

}
