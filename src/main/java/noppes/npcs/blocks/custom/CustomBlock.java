package noppes.npcs.blocks.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import noppes.npcs.CustomBlocks;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;
import org.jetbrains.annotations.Nullable;

import javax.annotation.Nonnull;

public class CustomBlock extends Block implements ICustomElement {

    public VoxelShape FULL_BLOCK_AABB = Shapes.create(new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));
    public VoxelShape EAST_BLOCK_AABB = Shapes.create(new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));
    public VoxelShape SOUTH_BLOCK_AABB = Shapes.create(new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));
    public VoxelShape WEST_BLOCK_AABB = Shapes.create(new AABB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D));

    public EnumProperty<Direction> FACING;
    public IntegerProperty INT;
    public BooleanProperty BO;

    protected final @Nonnull CompoundTag nbtData;

    public CustomBlock(@Nonnull Properties property, @Nonnull CompoundTag nbtBlock) {
        super(applySpawnRule(property, nbtBlock));
        nbtData = nbtBlock;

        if (nbtBlock.get("AABB") instanceof ListTag tagList && noppes.npcs.util.TagUtil.elementType(tagList) == (byte) 6 && tagList.size() > 5) {
            double[] v = new double[] { 0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D };
            for (int i = 0; i < 6; i++) {
                double s = i < 3 ? 0.0d : 1.0d;
                if (i < tagList.size()) { s = tagList.getDoubleOr(i, 0.0d); }
                v[i] = s;
            }
            FULL_BLOCK_AABB = Shapes.create(new AABB(v[0], v[1], v[2], v[3], v[4], v[5]));
            WEST_BLOCK_AABB = Shapes.create(new AABB(v[2], v[1], 1 - v[3], v[5], v[4], 1 - v[0]));
            SOUTH_BLOCK_AABB = Shapes.create(new AABB(1 - v[3], v[1], 1 - v[5], 1 - v[0], v[4], 1 - v[2]));
            EAST_BLOCK_AABB = Shapes.create(new AABB(1 - v[5], v[1], v[0], 1 - v[2], v[4], v[3]));
        }
        if (BO != null) { registerDefaultState(stateDefinition.any().setValue(BO, false)); }
        else if (INT != null) { registerDefaultState(stateDefinition.any().setValue(INT, INT.getPossibleValues().get(0))); }
        else if (FACING != null) { registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }
    }

    // 2026-12-19 26.1 Properties.noParticlesOnBreak 已移除 改由方块破坏粒子覆写读取配置
    @Override
    protected void spawnDestroyParticles(@Nonnull Level level, @Nonnull net.minecraft.world.entity.player.Player player, @Nonnull BlockPos pos, @Nonnull BlockState state) {
        if (!nbtData.getCompoundOrEmpty("Properties").getBooleanOr("noParticlesOnBreak", false)) {
            super.spawnDestroyParticles(level, player, pos, state);
        }
    }

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity entity, @Nonnull ItemStack item) {
        if (FACING != null && entity != null) {
            level.setBlock(pos, state.setValue(FACING, entity.getDirection()), 2);
        }
    }

    @Override
    public @Nullable BlockState getStateForPlacement(@Nonnull BlockPlaceContext context) {
        if (FACING != null) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }
        return defaultBlockState();
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull BlockState rotate(@Nonnull BlockState state, @Nonnull Rotation rotation) {
        if (FACING != null) {
            return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
        }
        return state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull BlockState mirror(@Nonnull BlockState state, @Nonnull Mirror mirror) {
        if (FACING != null) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }
        return state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
        if (FACING != null) {
            return switch (state.getValue(FACING)) {
                case EAST -> EAST_BLOCK_AABB;
                case SOUTH -> SOUTH_BLOCK_AABB;
                case WEST -> WEST_BLOCK_AABB;
                default -> FULL_BLOCK_AABB;
            };
        }
        return FULL_BLOCK_AABB;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull VoxelShape getCollisionShape(@Nonnull BlockState blockState, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
        if (nbtData.getBooleanOr("IsPassable", false)) { return Shapes.empty(); }
        if (FACING != null) {
            return switch (blockState.getValue(FACING)) {
                case EAST -> EAST_BLOCK_AABB;
                case SOUTH -> SOUTH_BLOCK_AABB;
                case WEST -> WEST_BLOCK_AABB;
                default -> FULL_BLOCK_AABB;
            };
        }
        return super.getCollisionShape(blockState, level, pos, context);
    }

    @Override
    public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
        return nbtData.contains("IsLadder") ? nbtData.getBooleanOr("IsLadder", false) : super.isLadder(state, level, pos, entity);
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> stateDefinition) {
        if (CustomBlocks.registryNbt.contains("Property")) {
            CompoundTag nbtProperty = CustomBlocks.registryNbt.getCompoundOrEmpty("Property");
            switch (nbtProperty.getByteOr("Type", (byte) 0)) {
                case (byte) 1: {
                    BO = BooleanProperty.create(nbtProperty.getStringOr("Name", ""));
                    stateDefinition.add(BO);
                    break;
                }
                case (byte) 3: {
                    INT = IntegerProperty.create(nbtProperty.getStringOr("Name", ""), nbtProperty.getIntOr("Min", 0), nbtProperty.getIntOr("Max", 0));
                    stateDefinition.add(INT);
                    break;
                }
                case (byte) 4: {
                    FACING = EnumProperty.create(nbtProperty.getStringOr("Name", ""), Direction.class, Direction.Plane.HORIZONTAL);
                    stateDefinition.add(FACING);
                    break;
                }
            }
        }
    }

    public boolean hasProperty() { return BO != null || INT != null || FACING != null; }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("BlockType")) { return nbtData.getByteOr("BlockType", (byte) 0); }
        return 2;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

    // 26.1 只能在 Properties 构造时注册生成条件，旧的 isValidSpawn 覆写已移除
    private static Properties applySpawnRule(Properties property, CompoundTag nbtBlock) {
        if (nbtBlock.contains("IsValidSpawn")) {
            boolean validSpawn = nbtBlock.getBooleanOr("IsValidSpawn", false);
            property.isValidSpawn((state, level, pos, entityType) -> validSpawn);
        }
        return property;
    }

}
