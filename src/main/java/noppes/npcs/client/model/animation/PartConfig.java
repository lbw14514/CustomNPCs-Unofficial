package noppes.npcs.client.model.animation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.api.entity.data.IAnimationPart;
import noppes.npcs.constants.EnumParts;
import noppes.npcs.util.ValueUtil;

public class PartConfig implements IAnimationPart {

    // [x, y, z, x1, y1 ] PI <> PI;
    public final float[] rotation = new float[] { 0.0f, 0.0f, 0.0f, 0.0f, 0.0f };
    // [x, y, z] -5 <> 5
    public final float[] offset = new float[] { 0.0f, 0.0f, 0.0f };
    // [x, y, z] 0 <> 5
    public final float[] scale = new float[] { 1.0f, 1.0f, 1.0f };

    public int id = 0;
    public boolean disable = false;
    public boolean show = true;
    public String name = "";
    protected EnumParts type = EnumParts.HEAD;

    public PartConfig() {
        clear();
        setMainName();
    }

    public PartConfig(int id, EnumParts type) {
        this();
        this.id = id;
        this.type = type;
        setMainName();
    }

    private void setMainName() {
        if (id > 7) {
            if (name.isEmpty()) { name = "part_" + type.name().toLowerCase() + "_" + id; }
            return;
        }
        switch (id) {
            case 0: name = "model.head"; break;
            case 1: name = "model.larm"; break;
            case 2: name = "model.rarm"; break;
            case 3: name = "model.body"; break;
            case 4: name = "model.lleg"; break;
            case 5: name = "model.rleg"; break;
            case 6: name = "model.lstack"; break;
            case 7: name = "model.rstack"; break;
        }
    }

    @Override
    public int getType() { return this.type.ordinal(); }

    public EnumParts getEnumType() { return this.type; }

    @Override
    public void clear() {
        for (int i = 0; i < 5; i++) {
            rotation[i] = 0.0f;
            if (i > 2) { continue; }
            offset[i] = 0.0f;
            scale[i] = 1.0f;
        }
    }

    public PartConfig copy() {
        PartConfig pc = new PartConfig();
        pc.load(save());
        return pc;
    }

    @Override
    public float[] getOffset() {
        return new float[] { offset[0], offset[1], offset[2] };
    }

    @Override
    public float[] getRotation() {
        return new float[] { rotation[0], rotation[1], rotation[2] };
    }

    @Override
    public float[] getRotationPart() {
        return new float[] { rotation[3], rotation[4] };
    }

    @Override
    public float[] getScale() {
        return new float[] { scale[0], scale[1], scale[2] };
    }

    @Override
    public boolean isDisable() {
        return this.disable;
    }

    @Override
    public boolean isShow() {
        return this.show;
    }

    public void load(CompoundTag compound) {
        int v = compound.getIntOr("v", 0);
        float pi = (float) Math.PI;
        for (int i = 0; i < 5; i++) {
            float valueR = compound.getListOrEmpty("Rotation").getFloatOr(i, 0.0f);
            float valueO = compound.getListOrEmpty("Offset").getFloatOr(i, 0.0f);
            float valueS = compound.getListOrEmpty("Scale").getFloatOr(i, 0.0f);
            try {
                float corr = (float) Math.PI / (i == 4 ? 2.0f : 1.0f);
                if (v == 0) { rotation[i] = ValueUtil.correctFloat((2.0f * pi * valueR - pi) / (i == 4 ? 2.0f : 1.0f), -corr, corr); }
                else { rotation[i] = ValueUtil.correctFloat(valueR, -corr, corr); }
            } catch (Exception e) { LogWriter.error(e); }
            if (i > 2) {
                continue; }
            try {
                if (v == 0) { offset[i] = ValueUtil.correctFloat(valueO * 10.0f - 5.0f, -5.0f, 5.0f); }
                else { offset[i] = ValueUtil.correctFloat(valueO, -5.0f, 5.0f); }
            } catch (Exception e) { LogWriter.error(e); }
            try {
                if (v == 0) { scale[i] = ValueUtil.correctFloat(valueS * 5.0f, 0.0f, 5.0f); }
                else { scale[i] = ValueUtil.correctFloat(valueS, 0.0f, 5.0f); }
            } catch (Exception e) { LogWriter.error(e); }
        }
        id = compound.getIntOr("Part", 0);
        if (compound.contains("Disabled")) { disable = compound.getBooleanOr("Disabled", false); }
        if (compound.contains("Show")) { show = compound.getBooleanOr("Show", false); }
        if (compound.contains("Name")) { name = compound.getStringOr("Name", ""); }
        setMainName();
        if (compound.contains("Type")) {
            int t = compound.getIntOr("Type", 0);
            if (t < 0) { t *= -1; }
            type = EnumParts.values()[t % EnumParts.values().length];
        }
    }

    @Override
    public void setDisable(boolean bo) {
        this.disable = bo;
    }

    @Override
    public void setOffset(float x, float y, float z) {
        x %= 5.0f;
        y %= 5.0f;
        z %= 5.0f;
        offset[0] = ValueUtil.correctFloat(x / 5.0f, 0.0f, 1.0f);
        offset[1] = ValueUtil.correctFloat(y / 5.0f, 0.0f, 1.0f);
        offset[2] = ValueUtil.correctFloat(z / 5.0f, 0.0f, 1.0f);
    }

    @Override
    public void setRotation(float x, float y, float z) {
        x %= 180.0f;
        y %= 180.0f;
        z %= 180.0f;
        float pi = (float) Math.PI;
        rotation[0] = ValueUtil.correctFloat(x / 180.0f * pi, -pi, pi);
        rotation[1] = ValueUtil.correctFloat(y / 180.0f * pi, -pi, pi);
        rotation[2] = ValueUtil.correctFloat(z / 180.0f * pi, -pi, pi);
    }

    @Override
    public void setRotation(float x1, float y1) {
        x1 %= 90.0f;
        y1 %= 90.0f;
        float pi = (float) Math.PI;
        rotation[3] = ValueUtil.correctFloat(x1 / 180.0f * pi, -pi, pi);
        rotation[4] = ValueUtil.correctFloat(y1 / 180.0f * pi, -pi, pi);
    }

    @Override
    public void setScale(float x, float y, float z) {
        x %= 5.0f;
        y %= 5.0f;
        z %= 5.0f;
        scale[0] = ValueUtil.correctFloat(x / 5.0f, 0.0f, 1.0f);
        scale[1] = ValueUtil.correctFloat(y / 5.0f, 0.0f, 1.0f);
        scale[2] = ValueUtil.correctFloat(z / 5.0f, 0.0f, 1.0f);
    }

    @Override
    public void setShow(boolean bo) {
        this.show = bo;
    }

    public CompoundTag save() {
        CompoundTag compound = new CompoundTag();
        ListTag listRot = new ListTag();
        ListTag listOff = new ListTag();
        ListTag listSc = new ListTag();
        for (int i = 0; i < 3; i++) {
            listRot.add(FloatTag.valueOf(this.rotation[i]));
            listOff.add(FloatTag.valueOf(this.offset[i]));
            listSc.add(FloatTag.valueOf(this.scale[i]));
        }
        listRot.add(FloatTag.valueOf(this.rotation[3]));
        listRot.add(FloatTag.valueOf(this.rotation[4]));
        compound.put("Rotation", listRot);
        compound.put("Offset", listOff);
        compound.put("Scale", listSc);

        compound.putInt("Part", this.id);
        compound.putBoolean("Disabled", this.disable);
        compound.putBoolean("Show", this.show);
        compound.putString("Name", this.name);
        compound.putInt("Type", this.type.ordinal());

        compound.putInt("v", 1);

        return compound;
    }

    /**
     * @param inBase [ 0:rotX, 1:rotY, 2:rotZ, 3:ofsX, 4:ofsY, 5:ofsZ, 6:scX, 7:scY, 8:scZ, 9:rotX1, 10:rotY1 ]
     */
    public void set(Float[] inBase) {
        if (inBase == null) {
            clear();
            return;
        }
        for (int i = 0; i < 11; i++) {
            if (inBase.length > i) {
                if (i < 3) { rotation[i] = inBase[i]; }
                else if (i < 6) { offset[i - 3] = inBase[i]; }
                else if (i < 9){ scale[i - 6] = inBase[i]; }
                else { rotation[i - 6] = inBase[i]; }
            }
        }
    }

}
