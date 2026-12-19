package noppes.npcs.blocks.custom;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.fluids.CustomFluid;

import javax.annotation.Nonnull;
import java.util.function.Supplier;

// WaterFluid or LavaFluid
public class CustomBlockLiquid extends LiquidBlock implements ICustomElement {
    protected final @Nonnull CompoundTag nbtData;
    public final @Nonnull Identifier name;

    public CustomBlockLiquid(@Nonnull Identifier nameIn, @Nonnull FlowingFluid fluid, @Nonnull BlockBehaviour.Properties property, @Nonnull CompoundTag nbtBlock) {
        super(fluid, property);
        nbtData = nbtBlock;
        name = nameIn;
    }

    public CustomBlockLiquid(@Nonnull Identifier nameIn, @Nonnull Supplier<? extends CustomFluid> supplier, @Nonnull BlockBehaviour.Properties property, @Nonnull CompoundTag nbtBlock) {
        this(nameIn, supplier.get(), property, nbtBlock);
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
