package noppes.npcs.blocks.tiles;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.api.wrapper.data.Data;

import javax.annotation.Nonnull;

public class TileNpcEntity extends BlockEntity {

   public Data tempData = new Data();
   public Data storedData = new Data();

   public TileNpcEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
      super(type, pos, state);
   }

   @Override
   protected void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
      super.loadAdditional(input);
      CompoundTag extraData = NbtCompat.toCompound(input).getCompoundOrEmpty("CustomNPCsData");
      if (!extraData.isEmpty()) { storedData.setNbt(extraData); }
   }

   @Override
   protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
      super.saveAdditional(output);
      CompoundTag compound = new CompoundTag();
      compound.put("CustomNPCsData", storedData.getNbt().getMCNBT());
      output.store(compound);
   }

}
