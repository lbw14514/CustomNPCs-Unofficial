package noppes.npcs.blocks.tiles;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import noppes.npcs.CustomBlocks;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class TileCopy extends BlockEntity {

   public short length = 10;
   public short width = 10;
   public short height = 10;
   public String name = "";

   public TileCopy(BlockPos pos, BlockState state) {
      super(CustomBlocks.tile_copy, pos, state);
   }

   @Override
   protected void loadAdditional(@NotNull net.minecraft.world.level.storage.ValueInput input) {
      super.loadAdditional(input);
      CompoundTag compound = NbtCompat.toCompound(input);
      this.length = compound.getShortOr("Length", (short) 0);
      this.width = compound.getShortOr("Width", (short) 0);
      this.height = compound.getShortOr("Height", (short) 0);
      this.name = compound.getStringOr("Name", "");
   }

   @Override
   protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
      super.saveAdditional(output);
      CompoundTag compound = new CompoundTag();
      compound.putShort("Length", this.length);
      compound.putShort("Width", this.width);
      compound.putShort("Height", this.height);
      compound.putString("Name", this.name);
      output.store(compound);
   }

   public ClientboundBlockEntityDataPacket getUpdatePacket() {
      return ClientboundBlockEntityDataPacket.create(this);
   }

   @Override
   public @NotNull CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registries) {
      return saveCustomOnly(registries);
   }

   public AABB getRenderBoundingBox() {
      return new AABB(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(), this.worldPosition.getX() + this.width + 1, this.worldPosition.getY() + this.height + 1, this.worldPosition.getZ() + this.length + 1);
   }

}
