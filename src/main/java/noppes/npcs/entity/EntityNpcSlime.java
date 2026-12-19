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

public class EntityNpcSlime extends EntityNPCInterface {

   public EntityNpcSlime(EntityType<? extends EntityNPCInterface> type, Level world) {
      super(type, world);
      this.scaleX = 2.0F;
      this.scaleY = 2.0F;
      this.scaleZ = 2.0F;
      this.display.setSkinTexture(CustomNpcs.MODID + ":textures/entity/slime/slime.png");
      this.baseSize = EntityDimensions.scalable(0.8F, 0.8F);
   }

   @Override
   protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pos) {
      return EntityDimensions.scalable(0.8F, 0.8F);
   }

   public void tick() {
      this.discard();
      this.setNoAi(true);
      if (!this.level().isClientSide()) {
         CompoundTag compound = new CompoundTag();
         NbtCompat.saveWithoutId(this, compound);
         EntityCustomNpc npc = new EntityCustomNpc(CustomEntities.entityCustomNpc, this.level());
         npc.readAdditionalSaveData(NbtCompat.input(compound, npc.level().registryAccess()));
         npc.modelData.setEntity(BuiltInRegistries.ENTITY_TYPE.getKey(CustomEntities.entityNpcSlime));
         this.level().addFreshEntity(npc);
      }
      super.tick();
   }

}
