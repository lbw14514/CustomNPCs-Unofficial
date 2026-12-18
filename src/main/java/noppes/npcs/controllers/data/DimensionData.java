package noppes.npcs.controllers.data;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;

import javax.annotation.Nonnull;

public class DimensionData {

    public boolean isLoad = false;
    public BlockPos spawnPos = BlockPos.ZERO;
    public float spawnAngle = 0.0f;
    public ResourceKey<Level> dimensionId = Level.OVERWORLD;

    public DimensionData() { }

    public DimensionData(@Nonnull Level level) {
        dimensionId = level.dimension();
        spawnPos = level.getRespawnData().globalPos().pos();
        spawnAngle = level.getRespawnData().yaw();
    }

    public DimensionData(CompoundTag compound) {
        isLoad = compound.getBooleanOr("loaded", false);
        spawnPos = BlockPos.of(compound.getLongOr("pos", 0L));
        spawnAngle = compound.getFloatOr("angle", 0.0f);
        dimensionId = ResourceKey.create(Registries.DIMENSION, Identifier.parse(compound.getStringOr("id", "")));
    }

    public CompoundTag save() {
        CompoundTag compound = new CompoundTag();
        compound.putBoolean("loaded", isLoad);
        compound.putLong("pos", spawnPos.asLong());
        compound.putFloat("angle", spawnAngle);
        if (dimensionId != null) { compound.putString("id", dimensionId.identifier().toString()); }
        return compound;
    }

}
