package noppes.npcs.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;

public class EntityChairMount extends Entity {

   public EntityChairMount(EntityType type, Level world) {
      super(type, world);
   }

   @Override
   protected Vec3 getPassengerAttachmentPoint(@NotNull Entity passenger, @NotNull EntityDimensions dimensions, float scale) {
      return new Vec3(0.0D, 0.5D * (double)scale, 0.0D);
   }

   @Override
   protected void defineSynchedData(SynchedEntityData.Builder builder) {
   }

   @Override
   public boolean hurtServer(@NotNull ServerLevel level, @NotNull DamageSource source, float damage) {
      return false;
   }

   public void baseTick() {
      super.baseTick();
      this.level();
      if (!this.level().isClientSide() && this.getPassengers().isEmpty()) {
         this.discard();
      }
   }

   public boolean isInvulnerableTo(@NotNull DamageSource source) {
      return true;
   }

   public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
      return new ClientboundAddEntityPacket(this, 0, blockPosition());
   }

   public boolean isInvisible() {
      return true;
   }

   public void move(@NotNull MoverType type, @NotNull Vec3 vec) {
   }

   @Override
   protected void readAdditionalSaveData(@NotNull net.minecraft.world.level.storage.ValueInput input) {
   }

   @Override
   protected void addAdditionalSaveData(@NotNull net.minecraft.world.level.storage.ValueOutput output) {
   }

   public boolean canBeCollidedWith() {
      return false;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean causeFallDamage(float distance, float damageMultiplier, @NotNull DamageSource source) {
      return false;
   }

   @OnlyIn(Dist.CLIENT)
   public void lerpTo(double x, double y, double z, float yaw, float pitch, int type, boolean bo) {
      this.setPos(x, y, z);
      this.setRot(yaw, pitch);
   }

}
