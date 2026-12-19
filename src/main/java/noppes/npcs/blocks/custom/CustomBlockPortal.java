package noppes.npcs.blocks.custom;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.portal.TeleportTransition;
import noppes.npcs.CustomItems;
import noppes.npcs.EventHooks;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.event.NpcEvent;
import noppes.npcs.api.event.PlayerEvent;
import noppes.npcs.api.item.INPCToolItem;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.blocks.custom.tiles.CustomTileEntityPortal;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.DimensionController;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.items.ItemNpcBlock;
import noppes.npcs.packets.server.SPacketDimensionTeleport;
import noppes.npcs.packets.server.SPacketGuiOpen;
import noppes.npcs.util.ValueUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Objects;

public class CustomBlockPortal extends EndPortalBlock implements ICustomElement {

    protected static final VoxelShape SHAPE_1 = Block.box(0.0D, 0.0D, 6.0D, 16.0D, 16.0D, 12.0D);
    protected static final VoxelShape SHAPE_2 = Block.box(6.0D, 0.0D, 0.0D, 12.0D, 16.0D, 16.0D);
    public static IntegerProperty TYPE = IntegerProperty.create("type", 0, 2);

    protected final @Nonnull CompoundTag nbtData;

    public CustomBlockPortal(@Nonnull Properties properties, @Nonnull CompoundTag nbtBlock) {
        super(properties);
        nbtData = nbtBlock;
    }

    @Override
    public boolean canEntityDestroy(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull Entity entity) {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(@Nonnull StateDefinition.Builder<Block, BlockState> stateDefinition) {
        stateDefinition.add(TYPE);
    }

    @Override
    public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new CustomTileEntityPortal(pos, state);
    }

    @Override
    public @Nonnull VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
        return switch (state.getValue(TYPE)) {
            case 1 -> SHAPE_1;
            case 2 -> SHAPE_2;
            default -> Block.column(16.0, 6.0, 12.0);
        };
    }

    @SuppressWarnings("deprecation")
    @Override
    public @Nonnull VoxelShape getCollisionShape(@Nonnull BlockState blockState, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        if (context.getPlayer() != null) {
            Player placer = context.getPlayer();
            CustomTileEntityPortal adjacent = null;
            for (Direction facing : Direction.values()) {
                adjacent = getAdjacentTile(context.getLevel(), context.getClickedPos().relative(facing));
                if (adjacent != null) break;
            }
            int type;
            if (adjacent != null) { type = adjacent.type; }
            else {
                type = placer.getXRot() < -45 || placer.getXRot() > 45 ? 0 : 1;
                if (type == 1 && (placer.getDirection() == Direction.EAST || placer.getDirection() == Direction.WEST)) { type = 2; }
            }
            return defaultBlockState().setValue(TYPE, type);
        }
        else { return super.getStateForPlacement(context); }
    }

    @Override
    public void setPlacedBy(@Nonnull Level level, @Nonnull BlockPos pos, @Nonnull BlockState state,
                            @Nullable LivingEntity placer, @Nonnull ItemStack item) {
        if (level.getBlockEntity(pos) instanceof CustomTileEntityPortal portalTile) {
            if (nbtData.contains("RenderData")) {
                CompoundTag nbtRender = nbtData.getCompoundOrEmpty("RenderData");
                if (nbtRender.contains("Transparency")) {
                    portalTile.setAlpha(nbtRender.getFloatOr("Transparency", 0.0f));
                }
            }
            CustomTileEntityPortal adjacent = null;
            for (Direction facing : Direction.values()) {
                adjacent = getAdjacentTile(level, pos.relative(facing));
                if (adjacent != null) break;
            }
            if (adjacent != null) {
                if (adjacent.posTp.getY() > -1) { portalTile.posTp = new BlockPos(adjacent.posTp); }
                if (adjacent.posHomeTp.getY() > -1) { portalTile.posHomeTp = new BlockPos(adjacent.posHomeTp); }
                portalTile.dimensionId = adjacent.dimensionId;
                portalTile.homeDimensionId = adjacent.homeDimensionId;
                portalTile.setAlpha(adjacent.getAlpha());
                portalTile.availability.load(adjacent.availability.save(new CompoundTag()));
            } else {
                portalTile.homeDimensionId = level.dimension();
                portalTile.dimensionId = level.dimension() == Level.OVERWORLD ? Level.END : Level.OVERWORLD;
            }
            portalTile.type = state.getValue(TYPE);

            if (!level.isClientSide() && placer instanceof ServerPlayer player) {
                if (adjacent == null) { SPacketGuiOpen.sendOpenGui(player, EnumGuiType.Portal, null, pos); }
                else {
                    player.sendSystemMessage(Component.translatable("copy.settings.adjacent.block",
                            ChatFormatting.GRAY + "" + adjacent.getBlockPos().getX(),
                            ChatFormatting.GRAY + "" + adjacent.getBlockPos().getY(),
                            ChatFormatting.GRAY + "" + adjacent.getBlockPos().getZ()));
                } // Copy
            }
        }
        super.setPlacedBy(level, pos, state, placer, item);
    }

    @Override
    public void entityInside(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull Entity entityIn,
                            @Nonnull InsideBlockEffectApplier effectApplier, boolean isPrecise) {
        if (level instanceof ServerLevel sLevel && entityIn.canUsePortal(false) &&
                Shapes.joinIsNotEmpty(Shapes.create(entityIn.getBoundingBox().move(-pos.getX(), -pos.getY(), -pos.getZ())),
                        state.getShape(sLevel, pos), BooleanOp.AND)) {
            if (entityIn instanceof ServerPlayer player && (player.getMainHandItem().getItem() instanceof INPCToolItem ||
                    (player.getMainHandItem().getItem() instanceof ItemNpcBlock itemBlock &&
                            itemBlock.getBlock() instanceof CustomBlockPortal)))
            { return; }
            ResourceKey<Level> id = Level.OVERWORLD;
            ResourceKey<Level> homeId = level.dimension();

            BlockEntity blockTile = sLevel.getBlockEntity(pos);
            if (blockTile instanceof CustomTileEntityPortal tile) {
                if (entityIn instanceof ServerPlayer player && !tile.availability.isAvailable(player)) { return; }
                id = tile.dimensionId;
                homeId = tile.homeDimensionId;
            }
            else {
                if (nbtData.contains("DimensionID")) {
                    id = ResourceKey.create(Registries.DIMENSION, Identifier.parse(nbtData.getStringOr("DimensionID", "")));
                }
                if (nbtData.contains("HomeDimensionID")) {
                    homeId = ResourceKey.create(Registries.DIMENSION, Identifier.parse(nbtData.getStringOr("HomeDimensionID", "")));
                }
            }
            if (notRegisterDimension(sLevel.getServer(), id)) { id = Level.OVERWORLD; }
            if (notRegisterDimension(sLevel.getServer(), homeId)) { homeId = level.dimension(); }

            boolean getHome = sLevel.dimension().equals(id) && !id.equals(homeId);
            BlockPos p = null;
            if (blockTile instanceof CustomTileEntityPortal tile) { p = tile.getPosTp(getHome); }
            if (p == null) {
                ServerLevel world = Objects.requireNonNull(sLevel.getServer()).getLevel(getHome ? homeId : id);
                p = Objects.requireNonNull(world).getRespawnData().pos();
                while (p.getY() < 253 && (!sLevel.isEmptyBlock(p) || !sLevel.isEmptyBlock(p.above()))) { p = p.above(); }
            }
            if (entityIn instanceof ServerPlayer player) {
                PlayerEvent.CustomTeleport event = EventHooks.onPlayerTeleport(player, p, pos, getHome ? homeId : id);
                if (!event.isCanceled()) {
                    ResourceKey<Level> dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(NoppesUtilServer.validLocation(event.dimension)));
                    if (notRegisterDimension(sLevel.getServer(), dimension)) { dimension = Level.OVERWORLD; }
                    SPacketDimensionTeleport.teleportPlayer(player, dimension, event.pos.getX() + 0.5d,
                            event.pos.getY(), event.pos.getZ() + 0.5d, entityIn.getYRot(),
                            entityIn.getXRot());
                }
            }
            else {
                ResourceKey<Level> dimension = getHome ? homeId : id;
                if (entityIn instanceof EntityNPCInterface) {
                    NpcEvent.CustomNpcTeleport event = EventHooks.onNpcTeleport((EntityNPCInterface) entityIn, p, pos, getHome ? homeId : id);
                    if (event.isCanceled() || entityIn.getRemovalReason() != null) { return; }
                    dimension = ResourceKey.create(Registries.DIMENSION, Identifier.parse(NoppesUtilServer.validPath(event.dimension)));
                    if (notRegisterDimension(sLevel.getServer(), dimension)) { dimension = Level.OVERWORLD; }
                }
                ServerLevel world = level.getServer().getLevel(dimension);
                // 26.1 changeDimension 并入 Entity.teleport(TeleportTransition) 同维度也走它
                if (world != null) {
                    entityIn = entityIn.teleport(new TeleportTransition(world, new Vec3(p.getX() + 0.5d, p.getY(), p.getZ() + 0.5d), Vec3.ZERO,
                            entityIn.getYRot(), entityIn.getXRot(), TeleportTransition.DO_NOTHING));
                }
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull InteractionResult useWithoutItem(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Player player, @Nonnull BlockHitResult ray) {
        return usePortal(level, pos, player);
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nonnull InteractionResult useItemOn(@Nonnull ItemStack itemStack, @Nonnull BlockState state, Level level, @Nonnull BlockPos pos,
                                                @Nonnull Player player, @Nonnull InteractionHand hand, @Nonnull BlockHitResult ray) {
        return usePortal(level, pos, player);
    }

    private @Nonnull InteractionResult usePortal(Level level, @Nonnull BlockPos pos, @Nonnull Player player) {
        if (level.isClientSide()) { return InteractionResult.SUCCESS; }
        if (player instanceof ServerPlayer sPlayer && player.getInventory().getSelectedItem().getItem() == CustomItems.wand) {
            SPacketGuiOpen.sendOpenGui(sPlayer, EnumGuiType.Portal, null, pos);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void animateTick(@Nonnull BlockState state, @Nonnull Level level, @Nonnull BlockPos pos, @Nonnull RandomSource rndSource) {
        if (nbtData.contains("RenderData")) {
            CompoundTag compound = nbtData.getCompoundOrEmpty("RenderData");
            float f0 = compound.contains("ChanceParticle") ?
                    ValueUtil.correctInt(compound.getIntOr("ChanceParticle", 0), 0, 100) / 100.0f : 0.1f;
            if (Math.random() < f0) {
                double d0 = (double) pos.getX() + rndSource.nextDouble();
                double d1 = (double) pos.getY() + 0.8D;
                double d2 = (double) pos.getZ() + rndSource.nextDouble();
                SimpleParticleType particle = ParticleTypes.CRIT;
                ParticleType<?> ept = BuiltInRegistries.PARTICLE_TYPE.getValue(Identifier.parse(compound.getStringOr("SpawnParticle", "")));
                if (ept instanceof SimpleParticleType p) { particle = p; }
                level.addParticle(particle, d0, d1, d2, 0.0D, 0.0D, 0.0D);
            }

        }
    }

    @Override
    protected ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        return new ItemStack(this);
    }

    private boolean notRegisterDimension(MinecraftServer server, @Nonnull ResourceKey<Level> dimensionId) {
        return (server == null || server.getLevel(dimensionId) == null) && !DimensionController.has(dimensionId);
    }

    private @Nullable CustomTileEntityPortal getAdjacentTile(Level level, BlockPos pos) {
        BlockEntity t = level.getBlockEntity(pos);
        Block block = level.getBlockState(pos).getBlock();
        if (t instanceof CustomTileEntityPortal tile && block instanceof CustomBlockPortal pBlock && pBlock.getCustomName().equals(getCustomName())) {
            return tile;
        }
        return null;
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("BlockType")) { return nbtData.getByteOr("BlockType", (byte) 0); }
        return 1;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }


}
