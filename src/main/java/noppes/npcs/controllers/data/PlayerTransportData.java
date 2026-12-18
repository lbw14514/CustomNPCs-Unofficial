package noppes.npcs.controllers.data;

import java.util.HashSet;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import noppes.npcs.api.handler.data.IPlayerData;

public class PlayerTransportData implements IPlayerData {

   public final HashSet<Integer> transports = new HashSet<>();

   @Override
   public void load(CompoundTag compound) {
      transports.clear();
      if (compound != null) {
         ListTag list = compound.getListOrEmpty("TransportData");
         for (int i = 0; i < list.size(); ++i) {
            CompoundTag nbt = list.getCompoundOrEmpty(i);
            transports.add(nbt.getIntOr("Transport", 0));
         }
      }
   }

   @Override
   public CompoundTag save(CompoundTag compound) {
      ListTag list = new ListTag();
      for (int dia : this.transports) {
         CompoundTag nbt = new CompoundTag();
         nbt.putInt("Transport", dia);
         list.add(nbt);
      }
      compound.put("TransportData", list);
      return compound;
   }

   public void clear() { transports.clear(); }

}
