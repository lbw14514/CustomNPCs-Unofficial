package noppes.npcs.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.tiles.TileMailbox;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketGuiOpen;

import javax.annotation.Nonnull;

public class BlockMailbox extends BlockInterface {

   protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 22.0D, 16.0D);
   public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 3);
   public final int type;

   public BlockMailbox(int typeIn) {
      // 26.1 getDescriptionId 变成 final 只能用属性覆盖翻译键
      super(Properties.ofFullCopy(Blocks.IRON_BLOCK).sound(SoundType.METAL).strength(5.0F, 10.0F).overrideDescription("block." + CustomNpcs.MODID + ".npcmailbox").setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.Identifier.fromNamespaceAndPath("customnpcs", typeIn == 0 ? "npcmailbox" : "npcmailbox" + (typeIn + 1)))));
      type = typeIn;
   }

   @Override
   protected MapCodec<? extends net.minecraft.world.level.block.BaseEntityBlock> codec() { return MapCodec.unit(this); }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull VoxelShape getOcclusionShape(@Nonnull BlockState state) {
      return Shapes.empty();
   }

   @Override
   @SuppressWarnings("deprecation")
   public boolean isPathfindable(@Nonnull BlockState state, @Nonnull PathComputationType pathType) {
      return false;
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull InteractionResult useWithoutItem(@Nonnull BlockState state, Level level, @Nonnull BlockPos pos, @Nonnull Player playerIn, @Nonnull BlockHitResult ray) {
      return openMailbox(level, pos, playerIn);
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull InteractionResult useItemOn(@Nonnull ItemStack itemStack, @Nonnull BlockState state, Level level, @Nonnull BlockPos pos,
                                               @Nonnull Player playerIn, @Nonnull InteractionHand hand, @Nonnull BlockHitResult ray) {
      return openMailbox(level, pos, playerIn);
   }

   private @Nonnull InteractionResult openMailbox(Level level, @Nonnull BlockPos pos, @Nonnull Player playerIn) {
      if (!level.isClientSide() && playerIn instanceof ServerPlayer player) {
         Packets.send(player, new PacketGuiOpen(EnumGuiType.PlayerMailbox, pos));
      }
      return InteractionResult.SUCCESS;
   }

   @Override
   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) { builder.add(ROTATION); }

   @Override
   public BlockState getStateForPlacement(@Nonnull BlockPlaceContext context) {
      return this.defaultBlockState().setValue(ROTATION, (Mth.floor((context.getRotation() * 4.0F / 360.0F) + 0.5F) & 3) % 4);
   }

   @Override
   public BlockEntity newBlockEntity(@Nonnull BlockPos pos, @Nonnull BlockState state) {
      return (new TileMailbox(pos, state)).setModel(type);
   }

   @Override
   @SuppressWarnings("deprecation")
   public @Nonnull VoxelShape getShape(@Nonnull BlockState state, @Nonnull BlockGetter level, @Nonnull BlockPos pos, @Nonnull CollisionContext context) {
      return SHAPE;
   }

}
