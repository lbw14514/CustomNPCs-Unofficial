package noppes.npcs.mixin.world.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import noppes.npcs.api.mixin.world.entity.IEntityIMixin;
import noppes.npcs.api.wrapper.data.Data;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Entity.class)
public class EntityMixin implements IEntityIMixin {

    @Unique
    protected final Data npcs$storeddata = new Data();

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    public void npcs$saveWithoutId(net.minecraft.world.level.storage.ValueOutput compound, CallbackInfo ci) {
        compound.store("CustomStoredData", CompoundTag.CODEC, npcs$storeddata.getNbt().getMCNBT());
    }

    @Inject(method = "load", at = @At("RETURN"))
    public void npcs$load(net.minecraft.world.level.storage.ValueInput compound, CallbackInfo ci) {
        compound.read("CustomStoredData", CompoundTag.CODEC).ifPresent(tag -> npcs$storeddata.setNbt(tag));
    }

    @Unique
    public Data npcs$getStoredData() {
        return npcs$storeddata; }

}
