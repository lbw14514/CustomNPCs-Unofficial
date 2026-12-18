package noppes.npcs.controllers.data;

import net.minecraft.nbt.CompoundTag;
import noppes.npcs.constants.EnumAvailabilityStoredData;

public class AvailabilityStoredData {

    public String key;
    public String value;
    public EnumAvailabilityStoredData type;

    public AvailabilityStoredData(CompoundTag nbt) {
        key = nbt.getStringOr("Key", "");
        value = nbt.getStringOr("Value", "");
        if (nbt.contains("Has")) {
            if (nbt.getBooleanOr("Has", false)) { type = EnumAvailabilityStoredData.ONLY; }
            else { type = EnumAvailabilityStoredData.EXCEPT; }
        } else {
            int t = nbt.getIntOr("Type", 0);
            if (t < 0) { t *= -1; }
            type = EnumAvailabilityStoredData.values()[t % EnumAvailabilityStoredData.values().length];
        }
    }

    public AvailabilityStoredData(String k, String v, EnumAvailabilityStoredData t) {
        key = k;
        value = v;
        type = t;
    }

    public CompoundTag save() {
        CompoundTag nbt = new CompoundTag();
        nbt.putString("Key", key);
        nbt.putString("Value", value);
        nbt.putInt("Type", type.ordinal());
        return nbt;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) { return true; }
        if (obj instanceof AvailabilityStoredData sd) {
            return key.equals(sd.key)  && value.equals(sd.value) && type == sd.type;
        }
        return false;
    }

}
