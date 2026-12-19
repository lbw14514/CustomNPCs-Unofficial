package noppes.npcs.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomItems;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.EntityUtil;
import noppes.npcs.client.parts.ModelData;
import noppes.npcs.client.parts.ModelEyeData;
import noppes.npcs.client.parts.MpmPartData;
import noppes.npcs.constants.EnumParts;

import javax.annotation.Nonnull;

public class EntityCustomNpc extends EntityNPCFlying {

   public ModelData modelData = new ModelData(this);

   public EntityCustomNpc(EntityType<? extends PathfinderMob> type, Level world) {
      super(type, world);
   }

   @Override
   public void readAdditionalSaveData(@Nonnull ValueInput input) {
      input.read("NpcModelData", CompoundTag.CODEC).ifPresent(tag -> modelData.load(tag));
      super.readAdditionalSaveData(input);
   }

   @Override
   public void addAdditionalSaveData(@Nonnull ValueOutput output) {
      super.addAdditionalSaveData(output);
      output.store("NpcModelData", CompoundTag.CODEC, modelData.save());
   }

   @Override
   public boolean saveAsPassenger(@Nonnull ValueOutput output) {
      boolean saved = super.saveAsPassenger(output);
      String s = getEncodeId();
      if (s != null && s.equals("minecraft:" + CustomNpcs.MODID + ".customnpc")) {
         output.putString("id", CustomNpcs.MODID + ":customnpc");
      }
      return saved;
   }

   @Override
   public void tick() {
      super.tick();
      if (isClientSide()) {
         LivingEntity entity = modelData.getEntity(this);
         if (entity != null) {
            try {
               entity.tick();
            } catch (Exception ignored) {
            }
            EntityUtil.Copy(this, entity);
         }
      }
      for (MpmPartData pd : modelData.mpmParts) {
         if (pd instanceof ModelEyeData med) { med.update(this); }
      }
   }

   @Override
   public boolean startRiding(@Nonnull Entity entityIn, boolean force, boolean sendEventAndTriggers) {
      boolean b = super.startRiding(entityIn, force, sendEventAndTriggers);
      refreshDimensions();
      return b;
   }

   @Override
   public void refreshDimensions() {
      Entity entity = modelData.getEntity(this);
      if (entity != null) {
         entity.refreshDimensions();
      }
      super.refreshDimensions();
   }

   @Override
   protected @Nonnull EntityDimensions getDefaultDimensions(@Nonnull Pose pos) {
      if (modelData == null) {
         return EntityDimensions.scalable(0.6F, 1.8F);
      }
      else {
         Entity entity = modelData.getEntity(this);
         if (entity == null) {
            float height = 1.9F - modelData.getBodyY() + (modelData.getPartConfig(EnumParts.HEAD).scaleY - 1.0F) / 2.0F;
            if (baseSize.height() != height) {
               baseSize = EntityDimensions.scalable(baseSize.width(), height);
            }
            // 2026-12-19 getDefaultDimensions 里调 super.getDimensions 会虚派发回本方法无限递归 直接返回已经算好的 baseSize
            return baseSize;
         } else {
            EntityDimensions size = entity.getDimensions(pos);
            if (entity instanceof EntityNPCInterface) {
               return size.scale(display.getSize() * 0.2F);
            } else {
               float width = size.width() / 5.0F * display.getSize();
               float height = size.height() / 5.0F * display.getSize();
               if (width < 0.1F) {
                  width = 0.1F;
               }
               if (height < 0.1F) {
                  height = 0.1F;
               }
               if (display.getHitboxState() == 1 || isKilled() && stats.hideKilledBody) {
                  width = 1.0E-5F;
               }
               if ((double)(width / 2.0F) > level().getMaxEntityRadius()) {
                  level().increaseMaxEntityRadius(width / 2.0D);
               }
               return EntityDimensions.scalable(width, height);
            }
         }
      }
   }

   @Override
   protected Vec3 getPassengerAttachmentPoint(@Nonnull Entity passenger, @Nonnull EntityDimensions dimensions, float scale) {
      Entity entity = modelData.getEntity(this);
      if (entity != null) { return new Vec3(0.0D, entity.getBbHeight() / 5.0D * display.getSize() * scale, 0.0D); }
      return super.getPassengerAttachmentPoint(passenger, dimensions, scale);
   }

   // New Unofficial (Goodbird)
   @Override
   protected void pushEntities() {
      if (display.getHitboxState() == 0) {
         if (level().isClientSide() && CustomNpcs.EnableInvisibleNpcs && CustomNpcs.InvisibilityAlgorithm == 2) {
            Player player = CustomNpcs.proxy.getPlayer();
            if (!display.isVisibleTo(player) && player != null &&
                    !player.isSpectator() && player.getMainHandItem().getItem() != CustomItems.wand) { return; }
         }
         super.pushEntities();
      }
   }

}
