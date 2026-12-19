package noppes.npcs.client.parts;

import noppes.npcs.util.NbtCompat;

import net.minecraft.core.registries.BuiltInRegistries;

import java.lang.reflect.Method;
import java.util.Objects;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import noppes.npcs.controllers.CobblemonHelper;
import noppes.npcs.controllers.PixelmonHelper;
import noppes.npcs.entity.EntityCustomNpc;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.util.LogWriter;

import javax.annotation.Nullable;

public class ModelData extends ModelDataShared {

   public boolean simpleRender = false;
   public @Nullable EntityCustomNpc npc;

   // New Unofficial (Goodbird)
   public float elytraRotX;
   public float elytraRotY;
   public float elytraRotZ;

   public ModelData(@Nullable EntityCustomNpc npcIn) { super(); npc = npcIn; }

   public LivingEntity getEntity(EntityNPCInterface npc) {
      if (!hasEntity()) { return null; }
      if (entity == null) {
         try {
            entity = (LivingEntity) Objects.requireNonNull(BuiltInRegistries.ENTITY_TYPE.getValue(getEntityName())).create(npc.level(), EntitySpawnReason.MOB_SUMMONED);
            if (entity == null) { return null; }
            CompoundTag comp = new CompoundTag();
            NbtCompat.saveWithoutId(entity, comp);
            if (PixelmonHelper.isPixelmon(entity) && !extra.contains("Name")) {
               extra.putString("Name", "abra");
            }
            comp = comp.merge(extra);
            try {
               NbtCompat.load(entity, comp);
               if (PixelmonHelper.isPixelmon(entity)) {
                  PixelmonHelper.initEntity(entity, extra.getStringOr("Name", ""));
               }
               if (CobblemonHelper.isPokemon(entity)) {
                  CobblemonHelper.setType(entity, Identifier.tryParse(extra.getStringOr("CobblemonModel", "")));
               }
            }
            catch (Exception var7) { LogWriter.except(var7); }
            entity.setInvulnerable(true);
            Objects.requireNonNull(entity.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(npc.getMaxHealth());
            for (EquipmentSlot slot : EquipmentSlot.values()) {
               entity.setItemSlot(slot, npc.getItemBySlot(slot));
            }
         } catch (Exception var8) {
            LogWriter.except(var8);
         }
      }

      return entity;
   }

   public ModelData copy() {
      ModelData data = new ModelData(npc);
      data.load(save());
      return data;
   }

   @Override
   public CompoundTag save() {
      CompoundTag compound = super.save();
      compound.putBoolean("SimpleRender", simpleRender);
      return compound;
   }

   @Override
   public void load(CompoundTag compound) {
      super.load(compound);
      simpleRender = compound.getBooleanOr("SimpleRender", false);
   }

   public void setExtra(LivingEntity entity, String key, String value) {
      key = key.toLowerCase();
      if (key.equals("breed") && Objects.equals(entity.getEncodeId(), "tgvstyle.Dog")) {
         try {
            Method method = entity.getClass().getMethod("getBreedID");
            Enum<?> breed = (Enum<?>) method.invoke(entity);
            method = entity.getClass().getMethod("setBreedID", breed.getClass());
            method.invoke(entity, ((Enum<?>[])breed.getClass().getEnumConstants())[Integer.parseInt(value)]);
            CompoundTag comp = new CompoundTag();
            extra.putString("EntityData21", comp.getStringOr("EntityData21", ""));
         } catch (Exception var7) {
            LogWriter.error(var7);
         }
      }
      if (key.equalsIgnoreCase("name") && PixelmonHelper.isPixelmon(entity)) {
         extra.putString("Name", value);
      }
      if (key.equalsIgnoreCase("cobblemonmodel") && CobblemonHelper.isPokemon(entity)) {
         extra.putString("CobblemonModel", value);
      }
      clearEntity();
   }

   @Override
   public LivingEntity getOwner() { return npc; }

   public static ModelData get(EntityCustomNpc npc) { return npc.modelData; }

}
