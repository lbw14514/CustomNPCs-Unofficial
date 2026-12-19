package noppes.npcs.api.wrapper;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.phys.Vec3;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.controllers.PixelmonHelper;
import noppes.npcs.entity.EntityProjectile;
import noppes.npcs.shared.common.util.LogWriter;

public class WrapperEntityData {

   private static final java.util.Map<Entity, WrapperEntityData> DATA = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
   public IEntity<?> base;

   public WrapperEntityData(IEntity<?> base) {
      this.base = base;
   }

   public static IEntity<?> get(Entity entity) {
      if (entity == null || entity.position() == Vec3.ZERO) { return null; }
      try {
         WrapperEntityData data;
         synchronized (DATA) {
            data = DATA.get(entity);
            if (data == null) {
               data = getData(entity);
               if (data != null) { DATA.put(entity, data); }
            }
         }
         return data == null ? null : data.base;
      }
      catch (Exception e) { LogWriter.error(e); }
      return null;
   }
   private static WrapperEntityData getData(Entity entity) {
      if (entity != null) {
         if (entity instanceof Player) {
            return new WrapperEntityData(new PlayerWrapper<>((Player)entity));
         } else if (PixelmonHelper.isPixelmon(entity)) {
            return new WrapperEntityData(new PixelmonWrapper<>((TamableAnimal) entity));
         } else if (entity instanceof Villager) {
            return new WrapperEntityData(new VillagerWrapper<>((Villager)entity));
         } else if (entity instanceof Animal) {
            return new WrapperEntityData(new AnimalWrapper<>((Animal)entity));
         } else if (entity instanceof Monster) {
            return new WrapperEntityData(new MonsterWrapper<>((Monster)entity));
         } else if (entity instanceof Mob) {
            return new WrapperEntityData(new EntityLivingWrapper<>((Mob)entity));
         } else if (entity instanceof LivingEntity) {
            return new WrapperEntityData(new EntityLivingBaseWrapper<>((LivingEntity)entity));
         } else if (entity instanceof ItemEntity) {
            return new WrapperEntityData(new EntityItemWrapper<>((ItemEntity)entity));
         } else if (entity instanceof EntityProjectile) {
            return new WrapperEntityData(new ProjectileWrapper<>((EntityProjectile)entity));
         } else if (entity instanceof ThrowableProjectile) {
            return new WrapperEntityData(new ThrowableWrapper<>((ThrowableProjectile)entity));
         } else {
            return entity instanceof AbstractArrow ? new WrapperEntityData(new ArrowWrapper<>((AbstractArrow)entity)) : new WrapperEntityData(new EntityWrapper<>(entity));
         }
      }
      else { return null; }
   }

}
