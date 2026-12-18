package noppes.npcs.controllers.data;

import net.minecraft.nbt.CompoundTag;
import noppes.npcs.constants.EnumAvailabilityStackData;

public class AvailabilityStackData {

    public EnumAvailabilityStackData type = EnumAvailabilityStackData.Always;
    public boolean ignoreNBT = false;
    public boolean ignoreDamage = false;

    public AvailabilityStackData() {}

    public AvailabilityStackData(CompoundTag compound) {
        int t = compound.getIntOr("type", 0);
        if (t < 0) { t *= -1; }
        type = EnumAvailabilityStackData.values()[t % EnumAvailabilityStackData.values().length];
        ignoreNBT = compound.getBooleanOr("ignoreNBT", false);
        ignoreDamage = compound.getBooleanOr("ignoreDamage", false);
    }

    public CompoundTag save() {
        CompoundTag compound = new CompoundTag();
        compound.putInt("type", type.ordinal());
        compound.putBoolean("ignoreNBT", ignoreNBT);
        compound.putBoolean("ignoreDamage", ignoreDamage);
        return compound;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) { return true; }
        if (obj instanceof AvailabilityStackData sd) {
            return type == sd.type && ignoreNBT == sd.ignoreNBT && ignoreDamage == sd.ignoreDamage;
        }
        return false;
    }

}
