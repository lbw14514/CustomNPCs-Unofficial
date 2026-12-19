package noppes.npcs.controllers.data;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import noppes.npcs.NBTTags;

import javax.annotation.Nonnull;

public class SpawnData {

   // 26.1 移除了 Weight 保留 asInt 兼容现有界面调用
   public static final class Weight {
      private final int value;

      private Weight(int value) { this.value = value; }

      public static Weight of(int value) { return new Weight(value); }

      public int asInt() { return value; }
   }

   public List<Identifier> biomes = new ArrayList<>();
   protected Weight weight = Weight.of(10);
   public String name = "";
   public boolean liquid = false;
   public int type = 0;
   public int id = -1;

   // New from Unofficial (BetaZavr)
   protected CompoundTag compoundEntity = new CompoundTag();
   public boolean canSeeSummon = true;
   public int group = 4;
   public int range = 8;
   public int maxNearPlayer = 10;

   public void load(CompoundTag compound) {
      biomes = NBTTags.getResourceLocationList(compound.getListOrEmpty("SpawnBiomes"));
      setWeight(compound.getIntOr("SpawnWeight", 0));
      name = compound.getStringOr("SpawnName", "");
      liquid = compound.getBooleanOr("SpawnLiquid", false);
      type = compound.getIntOr("SpawnType", 0);
      id = compound.getIntOr("SpawnId", 0);
      // New from Unofficial (BetaZavr)
      compoundEntity = compound.getCompoundOrEmpty("SpawnCompound1");
      if (compound.contains("PlayerCanSeeSummon")) { canSeeSummon = compound.getBooleanOr("PlayerCanSeeSummon", false); }
      if (compound.contains("MaxInGroup")) { group = compound.getIntOr("MaxInGroup", 0); }
      if (compound.contains("GroupInRange")) { range = compound.getIntOr("GroupInRange", 0); }
      if (compound.contains("MaximumNearPlayer")) { maxNearPlayer = compound.getIntOr("MaximumNearPlayer", 0); }
   }

   public CompoundTag save(CompoundTag compound) {
      compound.put("SpawnBiomes", NBTTags.nbtResourceLocationList(biomes));
      compound.putInt("SpawnWeight", weight.asInt());
      compound.putString("SpawnName", name);
      compound.putBoolean("SpawnLiquid", liquid);
      compound.putInt("SpawnType", type);
      compound.putInt("SpawnId", id);
      // New from Unofficial (BetaZavr)
      compound.put("SpawnCompound1", compoundEntity);
      compound.putBoolean("PlayerCanSeeSummon", canSeeSummon);
      compound.putInt("MaxInGroup", group);
      compound.putInt("GroupInRange", range);
      compound.putInt("MaximumNearPlayer", maxNearPlayer);
      return compound;
   }

   public void setWeight(int weightIn) {
      if (weightIn == 0) { weightIn = 1; }
      weight = Weight.of(weightIn);
   }

   public void setClone(int tab, String name) { compoundEntity = new CloneSpawnData(tab, name).getCompound(); }

   public @Nonnull CompoundTag getCompound() { return compoundEntity; }

   public void setCompound(@Nonnull CompoundTag compound) { compoundEntity = compound; }

   public @Nonnull Weight getWeight() { return weight; }

}
