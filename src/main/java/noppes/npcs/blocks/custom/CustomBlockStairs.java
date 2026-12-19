package noppes.npcs.blocks.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;

import javax.annotation.Nonnull;

public class CustomBlockStairs extends StairBlock implements ICustomElement {

    protected final @Nonnull CompoundTag nbtData;

    public CustomBlockStairs(@Nonnull BlockState statePlanks, @Nonnull Properties properties, @Nonnull CompoundTag nbtBlock) {
        super(statePlanks, applySpawnRule(properties, nbtBlock));
        nbtData = nbtBlock;
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return nbtData.contains("IsLadder") ? nbtData.getBooleanOr("IsLadder", false) : super.isLadder(state, level, pos, entity);
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("BlockType")) { return nbtData.getByteOr("BlockType", (byte) 0); }
        return 3;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

    private static Properties applySpawnRule(Properties properties, CompoundTag nbtBlock) {
        if (nbtBlock.contains("IsValidSpawn")) {
            boolean validSpawn = nbtBlock.getBooleanOr("IsValidSpawn", false);
            properties.isValidSpawn((state, level, pos, entityType) -> validSpawn);
        }
        return properties;
    }

}
