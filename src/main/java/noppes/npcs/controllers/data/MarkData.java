package noppes.npcs.controllers.data;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.constants.MarkType;
import noppes.npcs.api.entity.data.IMark;
import noppes.npcs.api.handler.data.IAvailability;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketMarkData;

public class MarkData {

   public class Mark implements IMark {

      public Availability availability = new Availability();
      public MarkType type = MarkType.NONE;
      public boolean rotate = false;
      public boolean is3d = false;
      public int color = 0xFFED51;

      @Override
      public IAvailability getAvailability() { return availability; }

      @Override
      public int getColor() { return color; }

      @Override
      public void setColor(int colorIn) { color = colorIn; }

      @Override
      public int getType() { return type.get(); }

      public MarkType getEnumType() { return type; }

      @Override
      public void setType(int typeIn) {
         if (typeIn < 1) { typeIn *= -1; }
         typeIn %= MarkType.values().length;
         for (MarkType mt : MarkType.values()) {
            if (mt.get() == typeIn) { type = mt; }
         }
      }

      @Override
      public boolean is3D() { return is3d; }

      @Override
      public void set3D(boolean bo) { is3d = bo; }

      @Override
      public boolean isRotate() { return rotate; }

      @Override
      public void setRotate(boolean rotateIn) { rotate = rotateIn; }

      @Override
      public void update() { syncClients(); }

   }

   private static final java.util.Map<LivingEntity, MarkData> DATA = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
   private static final String NBT_KEY = "cnpcmarkdata";
   protected static volatile boolean hasMarksInGame;


   public static MarkData get(LivingEntity entity) {
      MarkData data;
      synchronized (DATA) {
         data = DATA.computeIfAbsent(entity, e -> new MarkData());
      }
      if (data.entity == null) {
         data.entity = entity;
         data.setNBT(entity.getPersistentData().getCompoundOrEmpty(NBT_KEY));
      }
      return data;
   }

   public static  boolean hasMarksInGame() { return hasMarksInGame; }


   private LivingEntity entity;
   public List<MarkData.Mark> marks = new ArrayList<>();

   public void setNBT(CompoundTag compound) {
      List<Mark> marksIn = new ArrayList<>();
      ListTag list = compound.getListOrEmpty("marks");
      for(int i = 0; i < list.size(); ++i) {
         CompoundTag c = list.getCompoundOrEmpty(i);
         MarkData.Mark m = new MarkData.Mark();
         m.setType(c.getIntOr("type", 0));
         m.color = c.getIntOr("color", 0);
         m.availability.load(c.getCompoundOrEmpty("availability"));
         m.rotate = c.getBooleanOr("rotate", false);
         m.is3d = c.getBooleanOr("is3d", false);
         marksIn.add(m);
      }
      marks = marksIn;
   }

   public CompoundTag getNBT() {
      CompoundTag compound = new CompoundTag();
      ListTag list = new ListTag();
      for (Mark m : marks) {
         CompoundTag c = new CompoundTag();
         c.put("availability", m.availability.save(new CompoundTag()));
         c.putInt("type", m.type.get());
         c.putInt("color", m.color);
         c.putBoolean("rotate", m.rotate);
         c.putBoolean("is3d", m.is3d);
         list.add(c);
      }
      compound.put("marks", list);
      return compound;
   }

   public void save() { entity.getPersistentData().put(NBT_KEY, getNBT()); }

   public MarkData.Mark addMark(int type) {
      MarkData.Mark m = new MarkData.Mark();
      m.setType(type);
      marks.add(m);
      hasMarksInGame = true;
      if (!entity.level().isClientSide()) { syncClients(); }
      return m;
   }

   public MarkData.Mark addMark(int type, int color) {
      MarkData.Mark m = new MarkData.Mark();
      m.setType(type);
      m.color = color;
      marks.add(m);
      hasMarksInGame = true;
      if (!entity.level().isClientSide()) { syncClients(); }
      return m;
   }

   public MarkData.Mark getNewMark() { return new Mark(); }

   public void syncClients() {
      if (entity == null || entity.level().isClientSide()) { return; }
      Packets.sendAll(new PacketMarkData(entity.getId(), getNBT()));
   }

}
