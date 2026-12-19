package noppes.npcs.mixin.world.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.throwables.MixinException;

import javax.annotation.Nonnull;

@Mixin(value = LivingEntity.class, priority = 502)
public interface ILivingEntityMixin {

   @Accessor("DATA_LIVING_ENTITY_FLAGS") static EntityDataAccessor<Byte> getHandStates() { throw new MixinException("Mixin did not initialize properly."); }

   @Accessor boolean getJumping();

   @Accessor void setUseItemRemaining(int newItemRemaining);

   // 26.1 改为 walkAnimation 保存摆腿位置 写入没有公开入口 旧赋值兼容为空操作
   default float getAnimStep() { return ((LivingEntity) (Object) this).walkAnimation.position(); }

   default void setAnimStep(float newAnimStep) {
   }

   default float getAnimStepO() { return ((LivingEntity) (Object) this).walkAnimation.position(); }

   default void setAnimStepO(float newAnimStep0) {
   }

   @Accessor float getSwimAmount();

   @Accessor void setSwimAmount(float newSwimAmount);

   @Accessor float getSwimAmountO();

   @Accessor void setSwimAmountO(float newSwimAmount0);

   @Accessor("lastHurtByPlayerMemoryTime") int getLastHurtByPlayerTime();

   @Accessor("lastHurtByPlayerMemoryTime") void setLastHurtByPlayerTime(int newLastHurtByPlayerTime);

   @Accessor float getLastHurt();

   @Accessor void setLastDamageSource(@Nonnull DamageSource newLastDamageSource);

   @Accessor void setLastDamageStamp(long newLastDamageStamp);

   @Invoker
   boolean invokeCheckTotemDeathProtection(@Nonnull DamageSource source);

}
