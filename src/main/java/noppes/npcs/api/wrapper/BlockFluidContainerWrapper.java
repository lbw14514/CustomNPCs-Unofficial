package noppes.npcs.api.wrapper;

import net.neoforged.neoforge.registries.NeoForgeRegistries;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import noppes.npcs.api.block.IBlockFluidContainer;

public class BlockFluidContainerWrapper extends BlockWrapper implements IBlockFluidContainer {

   private final LiquidBlock block;

   public BlockFluidContainerWrapper(Level level, BlockState state, BlockPos pos) {
      super(level, state, pos);
      block = (LiquidBlock) state.getBlock();
   }

   @Override
   public float getFluidPercentage() {
      if (level == null) { return 0.0f; }
      // 26.1 去掉了 IFluidBlock 用流体状态的液量还原填充比例 8 为满格
      FluidState fluidState = level.getMCLevel().getFluidState(iPos.blockPos);
      return Math.min(1.0f, fluidState.getAmount() / (float) FluidState.AMOUNT_FULL);
   }

   @Override
   public float getFluidDensity() {
      return level == null ? 0.0f :
              (float) block.fluid.getFluidType().getDensity(level.getMCLevel().getFluidState(iPos.blockPos),
                      level.getMCLevel(), iPos.blockPos);
   }

   @Override
   public float getFluidTemperature() {
      return level == null ? 0.0f :
              (float) block.fluid.getFluidType().getTemperature(level.getMCLevel().getFluidState(iPos.blockPos),
                      level.getMCLevel(), iPos.blockPos);
   }

   @Override
   public String getFluidName() {
      Identifier registerName = NeoForgeRegistries.FLUID_TYPES.getKey(block.fluid.getFluidType());
      return registerName != null ? registerName.toString() : "minecraft:air";
   }

}
