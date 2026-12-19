package noppes.npcs.mixin.world.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = Entity.class, priority = 498)
public interface IEntityMixin {

   @Accessor void setLevel(Level newLevel);

   @Accessor SynchedEntityData getEntityData();

   @Accessor("removalReason") Entity.RemovalReason getRemoval();

   @Accessor("removalReason") void setRemoval(Entity.RemovalReason newRemoval);

   @Accessor EntityDimensions getDimensions();

   @Accessor void setDimensions(EntityDimensions newDimensions);

}
