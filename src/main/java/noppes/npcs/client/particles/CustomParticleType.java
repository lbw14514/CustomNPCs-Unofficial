package noppes.npcs.client.particles;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;

import javax.annotation.Nonnull;

public class CustomParticleType extends ParticleType<CustomParticleType> implements ParticleOptions, ICustomElement {

    // 2026-12-19 26.1 粒子类型改 MapCodec 与 StreamCodec 无参数单例
    private final MapCodec<CustomParticleType> codec = MapCodec.unit(this);
    private final StreamCodec<RegistryFriendlyByteBuf, CustomParticleType> streamCodec = StreamCodec.unit(this);

    public final @Nonnull CompoundTag nbtData;

    public CustomParticleType(boolean overrideLimiter, @Nonnull CompoundTag nbtParticle) {
        super(overrideLimiter);
        nbtData = nbtParticle;
    }

    @Override
    public @Nonnull CustomParticleType getType() { return this; }

    @Override
    public @Nonnull MapCodec<CustomParticleType> codec() { return codec; }

    @Override
    public @Nonnull StreamCodec<? super RegistryFriendlyByteBuf, CustomParticleType> streamCodec() { return streamCodec; }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", "").toLowerCase(); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() { return nbtData.contains("OBJModel") && !nbtData.getStringOr("OBJModel", "").isEmpty() ? 1 : 0; }

    @Override
    public boolean showInCreative() { return false; }

}
