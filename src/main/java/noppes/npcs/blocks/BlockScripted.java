package noppes.npcs.blocks;

import java.util.Collections;
import java.util.List;
import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome.Precipitation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams.Builder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import noppes.npcs.*;
import noppes.npcs.blocks.tiles.TileScripted;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.packets.server.SPacketGuiOpen;
import noppes.npcs.shared.common.CommonUtil;

public class BlockScripted
        extends BlockInterface {

   @Override
   protected com.mojang.serialization.MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() { return com.mojang.serialization.MapCodec.unit(this); }

   public static final VoxelShape AABB = Shapes.create(new AABB(0.001D, 0.001D, 0.001D, 0.998D, 0.998D, 0.998D));

   // New Unofficial (Goodbird)
   public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

   public BlockScripted() {
      super(Properties.ofFullCopy(Blocks.STONE).sound(SoundType.STONE).strength(5.0F, 10.0F).setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", "npcscripted"))));
      registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
   }

   @Override
   public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) { return new TileScripted(pos, state); }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
      return AABB;
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull VoxelShape getCollisionShape(@Nonnull BlockState blockState, BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      return tile != null && tile.isPassable ? Shapes.empty() : AABB;
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull InteractionResult useItemOn(@Nonnull ItemStack itemStack, @Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Player playerIn, @Nonnull InteractionHand hand, @Nonnull BlockHitResult ray) {
      if (!level.isClientSide() && playerIn instanceof ServerPlayer player) {
         ItemStack heldItem = player.getInventory().getSelectedItem();
         if (heldItem.getItem() != CustomItems.wand && heldItem.getItem() != CustomItems.scripter) {
            Vec3 vec = ray.getLocation();
            float x = (float)(vec.x - (double)pos.getX());
            float y = (float)(vec.y - (double)pos.getY());
            float z = (float)(vec.z - (double)pos.getZ());
            TileScripted tile = (TileScripted)level.getBlockEntity(pos);
            if (tile == null) { return InteractionResult.FAIL; }
            return EventHooks.onScriptBlockInteract(tile, player, ray.getDirection().get3DDataValue(), x, y, z) ? InteractionResult.FAIL : InteractionResult.SUCCESS;
         }
         if ((CustomNpcs.OpsOnly && !CommonUtil.isOp(player)) ||
                 !CustomNpcsPermissions.hasPermission(player, CustomNpcsPermissions.TOOL_SCRIPTER)) {
            player.sendSystemMessage(Component.translatable("availability.permission"));
            return InteractionResult.FAIL;
         }
         PlayerData.get(player).scriptBlockPos = pos;
         SPacketGuiOpen.sendOpenGui(player, EnumGuiType.ScriptBlock, null, pos);
      }
      return InteractionResult.SUCCESS;
   }

   @Override
   public void setPlacedBy(Level level, @Nonnull BlockPos pos, @Nonnull BlockState state, @Nullable LivingEntity entity, @Nonnull ItemStack item) {
      if (!level.isClientSide() && entity instanceof ServerPlayer player) {
         if ((!CustomNpcs.OpsOnly || CommonUtil.isOp(player)) &&
                 CustomNpcsPermissions.hasPermission(player, CustomNpcsPermissions.TOOL_SCRIPTER)) {
            PlayerData.get(player).scriptBlockPos = pos;
            SPacketGuiOpen.sendOpenGui(player, EnumGuiType.ScriptBlock, null, pos);
         }
      }
   }

   @Override
   @SuppressWarnings("deprecation")
   public void entityInside(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Entity entityIn, net.minecraft.world.entity.InsideBlockEffectApplier applier, boolean isPrecise) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null) { EventHooks.onScriptBlockCollide(tile, entityIn); }
      }
   }

   @Override
   public void handlePrecipitation(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Precipitation type) {
      if (!level.isClientSide() && type == Precipitation.RAIN) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null) { EventHooks.onScriptBlockRainFill(tile); }
      }
   }

   @Override
   public void fallOn(Level level, @Nonnull BlockState state, @Nonnull BlockPos pos, @Nonnull Entity entity, double fallDistance) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null) { fallDistance = EventHooks.onScriptBlockFallenUpon(tile, entity, (float) fallDistance); }
         super.fallOn(level, state, pos, entity, fallDistance);
      }
   }

   @Override
   @SuppressWarnings("deprecation")
   public void attack(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Player player) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null) { EventHooks.onScriptBlockClicked(tile, player); }
      }
   }

   @Override
   @SuppressWarnings("deprecation")
   protected void affectNeighborsAfterRemoval(@Nonnull BlockState state, @Nonnull ServerLevel level, @Nonnull BlockPos pos, boolean isMoving) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null) { EventHooks.onScriptBlockBreak(tile); }
      }
      super.affectNeighborsAfterRemoval(state, level, pos, isMoving);
   }

   @Override
   public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player, ItemStack toolStack, boolean willHarvest, FluidState fluid) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile != null && EventHooks.onScriptBlockHarvest(tile, player)) {
            return false;
         }
      }
      return super.onDestroyedByPlayer(state, level, pos, player, toolStack, willHarvest, fluid);
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull List<ItemStack> getDrops(@Nonnull BlockState state, @Nonnull Builder builder) {
      return Collections.emptyList();
   }

   @Override
   @SuppressWarnings("deprecation")
   protected void neighborChanged(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Block block, net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
      if (!level.isClientSide()) {
         TileScripted tile = (TileScripted)level.getBlockEntity(pos);
         if (tile == null) { return; }
         // neighbor pos unavailable in new signature
         int power = 0;
         for (Direction direction : Direction.values()) {
            int p = level.getSignal(pos.relative(direction), direction);
            if (p > power) { power = p; }
         }
         if (tile.prevPower != power && tile.powering <= 0) {
            tile.newPower = power;
         }
      }
   }

   @Override
   @SuppressWarnings("deprecation")
   public boolean isSignalSource(@Nonnull BlockState state) { return true; }

   @Override
   @SuppressWarnings("deprecation")
   public int getSignal(@Nonnull BlockState state, @Nonnull BlockGetter worldIn, @Nonnull BlockPos pos, @Nonnull Direction side) {
      return this.getDirectSignal(state, worldIn, pos, side);
   }

   @Override
   @SuppressWarnings("deprecation")
   public int getDirectSignal(@Nonnull BlockState state, BlockGetter level, @Nonnull BlockPos pos, @Nonnull Direction side) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      return tile != null ? tile.activePowering : 0;
   }

   @Override
   public boolean isLadder(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      return tile != null && tile.isLadder;
   }

   @Override
   public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      return tile == null ? 0 : tile.lightValue;
   }

   @Override
   @SuppressWarnings("deprecation")
   protected boolean isPathfindable(@Nonnull BlockState state, @Nonnull PathComputationType type) {
      return false;
   }

   @Override
   public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) {
      return super.canEntityDestroy(state, level, pos, entity);
   }

   @Override
   @SuppressWarnings("deprecation")
   public float getDestroyProgress(@Nonnull BlockState state, @Nonnull Player player, BlockGetter level, @Nonnull BlockPos pos) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      float f = -1.0F;
      if (tile != null) {
         f = tile.blockHardness;
      }

      if (f == -1.0F) {
         return 0.0F;
      } else {
         int i = player.hasCorrectToolForDrops(state) ? 30 : 100;
         return player.getDestroySpeed(state, pos) / f / (float)i;
      }
   }

   @Override
   public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
      TileScripted tile = (TileScripted)level.getBlockEntity(pos);
      return tile != null ? tile.blockResistance : 0.0F;
   }

   @Override
   public <T extends BlockEntity> BlockEntityTicker<T> getTicker(@Nonnull Level level, @Nonnull BlockState state, @Nonnull BlockEntityType<T> type) {
      return createTickerHelper(type, CustomBlocks.tile_scripted, TileScripted::tick);
   }

   // New Unofficial (Goodbird)
   @Override
   protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> p_54447_) {
      p_54447_.add(WATERLOGGED);
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull FluidState getFluidState(@Nonnull BlockState state) {
      return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
   }

   @Override
   @SuppressWarnings("deprecation")
   protected @Nonnull BlockState updateShape(@Nonnull BlockState state, @Nonnull LevelReader level, @Nonnull net.minecraft.world.level.ScheduledTickAccess ticks, @Nonnull BlockPos pos, @Nonnull Direction side, @Nonnull BlockPos pos1, @Nonnull BlockState state1, @Nonnull net.minecraft.util.RandomSource random) {
      return state;
   }

   @Override
   public PushReaction getPistonPushReaction(BlockState state) { return PushReaction.BLOCK; }

}
