package noppes.npcs.util;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

// 2026-12-19 ILivingEntityMixin 停用 LivingEntity 的攻击与动画字段是 protected/private 反射访问
public final class LivingEntityCompat {
   private static final Field HAND_STATES = field("DATA_LIVING_ENTITY_FLAGS");
   private static final Field JUMPING = field("jumping");
   private static final Field USE_ITEM_REMAINING = field("useItemRemaining");
   private static final Field SWIM_AMOUNT = field("swimAmount");
   private static final Field SWIM_AMOUNT_O = field("swimAmountO");
   private static final Field LAST_HURT_BY_PLAYER_TIME = field("lastHurtByPlayerMemoryTime");
   private static final Field LAST_HURT = field("lastHurt");
   private static final Field LAST_DAMAGE_SOURCE = field("lastDamageSource");
   private static final Field LAST_DAMAGE_STAMP = field("lastDamageStamp");
   private static final Method CHECK_TOTEM = method("checkTotemDeathProtection", DamageSource.class);

   private LivingEntityCompat() {}

   private static Field field(String name) {
      try {
         Field f = LivingEntity.class.getDeclaredField(name);
         f.setAccessible(true);
         return f;
      } catch (Exception e) {
         throw new IllegalStateException("LivingEntity field missing: " + name, e);
      }
   }

   private static Method method(String name, Class<?>... types) {
      try {
         Method m = LivingEntity.class.getDeclaredMethod(name, types);
         m.setAccessible(true);
         return m;
      } catch (Exception e) {
         throw new IllegalStateException("LivingEntity method missing: " + name, e);
      }
   }

   @SuppressWarnings("unchecked")
   public static EntityDataAccessor<Byte> getHandStates() {
      try { return (EntityDataAccessor<Byte>) HAND_STATES.get(null); } catch (Exception e) { throw new IllegalStateException(e); }
   }

   public static boolean getJumping(LivingEntity entity) { try { return JUMPING.getBoolean(entity); } catch (Exception e) { return false; } }
   public static void setUseItemRemaining(LivingEntity entity, int value) { try { USE_ITEM_REMAINING.setInt(entity, value); } catch (Exception ignored) { } }
   public static float getAnimStep(LivingEntity entity) { return entity.walkAnimation.position(); }
   public static void setAnimStep(LivingEntity entity, float value) { }
   public static float getAnimStepO(LivingEntity entity) { return entity.walkAnimation.position(); }
   public static void setAnimStepO(LivingEntity entity, float value) { }
   public static float getSwimAmount(LivingEntity entity) { try { return SWIM_AMOUNT.getFloat(entity); } catch (Exception e) { return 0.0F; } }
   public static void setSwimAmount(LivingEntity entity, float value) { try { SWIM_AMOUNT.setFloat(entity, value); } catch (Exception ignored) { } }
   public static float getSwimAmountO(LivingEntity entity) { try { return SWIM_AMOUNT_O.getFloat(entity); } catch (Exception e) { return 0.0F; } }
   public static void setSwimAmountO(LivingEntity entity, float value) { try { SWIM_AMOUNT_O.setFloat(entity, value); } catch (Exception ignored) { } }
   public static int getLastHurtByPlayerTime(LivingEntity entity) { try { return LAST_HURT_BY_PLAYER_TIME.getInt(entity); } catch (Exception e) { return 0; } }
   public static void setLastHurtByPlayerTime(LivingEntity entity, int value) { try { LAST_HURT_BY_PLAYER_TIME.setInt(entity, value); } catch (Exception ignored) { } }
   public static float getLastHurt(LivingEntity entity) { try { return LAST_HURT.getFloat(entity); } catch (Exception e) { return 0.0F; } }
   public static void setLastDamageSource(LivingEntity entity, DamageSource source) { try { LAST_DAMAGE_SOURCE.set(entity, source); } catch (Exception ignored) { } }
   public static void setLastDamageStamp(LivingEntity entity, long value) { try { LAST_DAMAGE_STAMP.setLong(entity, value); } catch (Exception ignored) { } }

   public static boolean invokeCheckTotemDeathProtection(LivingEntity entity, DamageSource source) {
      try { return (Boolean) CHECK_TOTEM.invoke(entity, source); } catch (Exception e) { return false; }
   }
}
