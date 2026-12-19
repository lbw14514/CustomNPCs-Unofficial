package noppes.npcs.entity;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import noppes.npcs.CustomEntities;
import noppes.npcs.CustomNpcs;
import org.jetbrains.annotations.NotNull;

public class EntityNPCGolem extends EntityNPCInterface {

   public EntityNPCGolem(EntityType<? extends EntityNPCInterface> type, Level world) {
      super(type, world);
      this.display.setSkinTexture(CustomNpcs.MODID + ":textures/entity/golem/irongolem.png");
      this.baseSize = EntityDimensions.scalable(1.4F, 2.5F);
   }

   @Override
   protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pos) {
      this.currentAnimation = this.entityData.get(Animation);
      if (this.currentAnimation == 2) {
         return EntityDimensions.scalable(0.5F, 0.5F);
      } else {
         return this.currentAnimation == 1 ? EntityDimensions.scalable(1.4F, 2.0F) : EntityDimensions.scalable(1.4F, 2.5F);
      }
   }

   public void tick() {
      this.discard();
      this.setNoAi(true);
      if (!this.level().isClientSide()) {
         CompoundTag compound = new CompoundTag();
         NbtCompat.saveWithoutId(this, compound);
         EntityCustomNpc npc = new EntityCustomNpc(CustomEntities.entityCustomNpc, this.level());
         npc.readAdditionalSaveData(NbtCompat.input(compound, npc.level().registryAccess()));
         npc.modelData.setEntity(BuiltInRegistries.ENTITY_TYPE.getKey(CustomEntities.entityNPCGolem));
         this.level().addFreshEntity(npc);
      }

      super.tick();
   }
}
