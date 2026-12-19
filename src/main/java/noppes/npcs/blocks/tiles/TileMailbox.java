package noppes.npcs.blocks.tiles;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.CustomBlocks;

import javax.annotation.Nonnull;

public class TileMailbox extends TileNpcEntity {

   private int type = 0;

   public TileMailbox(BlockPos pos, BlockState state) { super(CustomBlocks.tile_mailbox, pos, state); }

   public TileMailbox setModel(int typeIn) {
      type = typeIn;
      return this;
   }

   public int getModel() { return type; }

   @Override
   protected void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
      super.loadAdditional(input);
      type = NbtCompat.toCompound(input).getIntOr("Type", 0);
   }

   @Override
   protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
      super.saveAdditional(output);
      CompoundTag compound = new CompoundTag();
      compound.putInt("Type", type);
      output.store(compound);
   }

}
