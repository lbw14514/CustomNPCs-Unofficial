package noppes.npcs.api.wrapper;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.registries.BuiltInRegistries;

import com.google.common.collect.Multimap;
import com.google.gson.JsonParseException;

import java.util.*;
import java.util.Map.Entry;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.WritableBookItem;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilPlayer;
import noppes.npcs.api.CustomNPCsException;
import noppes.npcs.api.IDamageSource;
import noppes.npcs.api.INbt;
import noppes.npcs.api.constants.ItemType;
import noppes.npcs.api.entity.IEntity;
import noppes.npcs.api.entity.IMob;
import noppes.npcs.api.entity.data.IData;
import noppes.npcs.api.item.IItemStack;
import noppes.npcs.api.wrapper.data.Data;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.items.ItemScripted;

public class ItemStackWrapper implements IItemStack {

   protected static final EquipmentSlot[] VALID_EQUIPMENT_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   protected static final Identifier key = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "itemscripteddata");

   public static ItemStackWrapper AIR = new ItemStackWrapper(ItemStack.EMPTY);

   protected final Data tempdata;
   protected final Data storeddata;
   protected IEntity<?> owner = null;

   public final ItemStack item;

   protected ItemStackWrapper(ItemStack stack) {
      if (stack.isEmpty()) {
         tempdata = null;
         storeddata = null;
      } else {
         tempdata = new Data();
         storeddata = new Data();
      }
      item = stack;
   }

   @Override
   public IData getTempdata() { return tempdata; }

   @Override
   public IData getStoreddata() { return storeddata; }

   @Override
   public int getStackSize() { return item.getCount(); }

   @Override
   public void setStackSize(int size) {
      if (size > getMaxStackSize()) { throw new CustomNPCsException("Can't set the stack size bigger than Max Stack size"); }
      item.setCount(size);
   }

   @Override
   public void setAttribute(String name, double value) { setAttribute(name, value, -1); }

   private static Holder<Attribute> findAttribute(String name) {
      return BuiltInRegistries.ATTRIBUTE.stream().filter(a -> a.getDescriptionId().equals(name)).findFirst().map(BuiltInRegistries.ATTRIBUTE::wrapAsHolder).orElse(null);
   }

   @Override
   public void setAttribute(String name, double value, int slot) {
      if (slot < -1 || slot > 5) { throw new CustomNPCsException("Slot has to be between -1 and 5, given was: " + slot); }
      Holder<Attribute> attr = findAttribute(name);
      if (attr == null) { return; }
      ItemAttributeModifiers cur = item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
      List<ItemAttributeModifiers.Entry> list = new ArrayList<>(cur.modifiers());
      list.removeIf(e -> e.attribute().value().getDescriptionId().equals(name));
      if (value != 0.0D) {
         EquipmentSlotGroup group = slot >= 0 ? EquipmentSlotGroup.bySlot(EquipmentSlot.values()[slot]) : EquipmentSlotGroup.ANY;
         list.add(new ItemAttributeModifiers.Entry(attr, new AttributeModifier(key, value, Operation.ADD_VALUE), group));
      }
      item.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(list));
   }

   @Override
   public double getAttribute(String name) {
      for (ItemAttributeModifiers.Entry entry : item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
         if (entry.attribute().value().getDescriptionId().equals(name)) { return entry.modifier().amount(); }
      }
      return 0.0D;
   }

   @Override
   public boolean hasAttribute(String name) {
      for (ItemAttributeModifiers.Entry entry : item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
         if (entry.attribute().value().getDescriptionId().equals(name)) { return true; }
      }
      return false;
   }

   private static Holder<Enchantment> resolveEnchant(String id) {
      Identifier loc = Identifier.tryParse(id);
      if (loc == null) { return null; }
      net.minecraft.core.RegistryAccess access = null;
      if (CustomNpcs.Server != null) { access = CustomNpcs.Server.registryAccess(); }
      else if (net.minecraft.client.Minecraft.getInstance().level != null) { access = net.minecraft.client.Minecraft.getInstance().level.registryAccess(); }
      if (access == null) { return null; }
      return access.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
            .get(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT, loc)).orElse(null);
   }

   @Override
   public void addEnchantment(String id, int strenght) {
      Holder<Enchantment> ench = resolveEnchant(id);
      if (ench == null) { throw new CustomNPCsException("Unknown enchant id:" + id); }
      item.enchant(ench, strenght);
   }

   @Override
   public boolean isEnchanted() { return item.isEnchanted(); }

   @Override
   public boolean hasEnchant(String id) {
      Holder<Enchantment> ench = resolveEnchant(id);
      if (ench == null) { throw new CustomNPCsException("Unknown enchant id:" + id); }
      return item.getEnchantments().getLevel(ench) > 0;
   }

   @Override
   public boolean removeEnchant(String id) {
      Holder<Enchantment> ench = resolveEnchant(id);
      if (ench == null) { throw new CustomNPCsException("Unknown enchant id:" + id); }
      if (item.getEnchantments().getLevel(ench) <= 0) { return false; }
      net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(item, mutable -> mutable.removeIf(h -> h == ench));
      return true;
   }
   @Override
   public boolean isBlock() { return Block.byItem(item.getItem()) != Blocks.AIR; }

   @Override
   public boolean hasCustomName() { return item.has(DataComponents.CUSTOM_NAME); }

   @Override
   public void setCustomName(String name) { item.set(DataComponents.CUSTOM_NAME, Component.translatable(name)); }

   @Override
   public String getDisplayName() { return item.getHoverName().getString(); }

   @Override
   public String getItemName() { return item.getItem().getName(item).getString(); }

   @Override
   public String getName() {
      return Objects.requireNonNull(BuiltInRegistries.ITEM.getKey(item.getItem())).toString();
   }

   @Override
   public INbt getNbt() {
      CompoundTag compound = StackNbt.getTag(item);
      if (compound == null) {
         StackNbt.setTag(item, compound = new CompoundTag());
      }
      return new NBTWrapper(compound);
   }

   @Override
   public boolean hasNbt() {
      CompoundTag compound = StackNbt.getTag(item);
      return compound != null && !compound.isEmpty();
   }

   @Override
   public ItemStack getMCItemStack() { return item; }

   public static ItemStack MCItem(IItemStack item) { return item == null ? ItemStack.EMPTY : item.getMCItemStack(); }

   @Override
   public void damageItem(int damage, IMob<?> living) {
      if (living != null) {
         if (living.getMCEntity() instanceof net.minecraft.world.entity.LivingEntity livingEntity) { item.hurtAndBreak(damage, livingEntity, EquipmentSlot.MAINHAND); }
      }
      else if (item.isDamageableItem()) {
         if (item.getDamageValue() <= damage) {
            item.shrink(1);
            item.setDamageValue(0);
         } else {
            item.setDamageValue(item.getDamageValue() - damage);
         }
      }
   }

   @Override
   public boolean isBook() { return false; }

   @Override
   @SuppressWarnings("deprecation")
   public int getFoodLevel() { net.minecraft.world.food.FoodProperties food = item.get(DataComponents.FOOD); return food != null ? food.nutrition() : 0; }

   @Override
   public IItemStack copy() { return createNew(item.copy()); }

   @Override
   public int getMaxStackSize() { return item.getMaxStackSize(); }

   @Override
   public boolean isDamageable() { return item.isDamageableItem(); }

   @Override
   public int getDamage() { return getItemDamage(); }

   @Override
   public void setDamage(int value) { setItemDamage(value); }

   public int getItemDamage() { return item.getDamageValue(); }

   public void setItemDamage(int value) { item.setDamageValue(value); }

   @Override
   public int getMaxDamage() {
      return item.getMaxDamage();
   }

   @Override
   public INbt getItemNbt() {
      CompoundTag compound = new CompoundTag();
      StackNbt.save(item, compound);
      return new NBTWrapper(compound);
   }

   @Override
   public double getAttackDamage() {
      ServerLevel level = CustomNpcs.Server == null ? null : CustomNpcs.Server.overworld();
      if (item.isEmpty() || level == null) { return getBaseAttackDamage(); }
      // 脚本接口没有受击目标 用不加入世界的中性标记实体取目标无关的基准增伤 避免把亡灵或节肢特攻误算进面板
      DamageSource damageSource = level.damageSources().generic();
      return modifyAttackDamage(level, new Marker(EntityType.MARKER, level), damageSource);
   }

   // 条件附魔要按受击目标判定 客户端没有服务端上下文时退回无目标值
   @Override
   public double getAttackDamage(IEntity<?> target) {
      if (target == null || target.getMCEntity() == null) { return getAttackDamage(); }
      Entity victim = target.getMCEntity();
      if (!(victim.level() instanceof ServerLevel level)) { return getAttackDamage(); }
      return modifyAttackDamage(level, victim, level.damageSources().generic());
   }

   // 战斗事件自带伤害源 让依赖伤害来源的附魔条件也能命中
   @Override
   public double getAttackDamage(IEntity<?> target, IDamageSource damageSource) {
      if (target == null || target.getMCEntity() == null) { return getAttackDamage(); }
      Entity victim = target.getMCEntity();
      if (!(victim.level() instanceof ServerLevel level)) { return getAttackDamage(); }
      DamageSource source = damageSource == null ? level.damageSources().generic() : damageSource.getMCDamageSource();
      return modifyAttackDamage(level, victim, source);
   }

   private double getBaseAttackDamage() {
      double damage = 0.0D;
      for (ItemAttributeModifiers.Entry entry : item.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers()) {
         if (entry.attribute().value() == Attributes.ATTACK_DAMAGE.value()) { damage += entry.modifier().amount(); }
      }
      return damage;
   }

   private double modifyAttackDamage(ServerLevel level, Entity target, DamageSource damageSource) {
      double damage = getBaseAttackDamage();
      if (item.isEmpty()) { return damage; }
      return EnchantmentHelper.modifyDamage(level, item, target, damageSource, (float)damage);
   }

   @Override
   public boolean isEmpty() { return item.isEmpty(); }

   @Override
   public int getType() {
      if (BuiltInRegistries.ITEM.getKey(item.getItem()).getPath().endsWith("_seeds")) { return ItemType.SEEDS.get(); }
      return item.has(DataComponents.WEAPON) ? ItemType.SWORD.get() : ItemType.NORMAL.get();
   }

   @Override
   public boolean isWearable() {
      for (EquipmentSlot slot : VALID_EQUIPMENT_SLOTS) {
         if (item.getItem().canEquip(item, slot, EntityNPCInterface.CommandPlayer)) { return true; }
      }
      return false;
   }


   public static ItemStackWrapper createNew(ItemStack item) {
      if (item != null && !item.isEmpty()) {
         if (item.getItem() instanceof ItemScripted) { return new ItemScriptedWrapper(item); }
         if (item.getItem() != Items.WRITTEN_BOOK && item.getItem() != Items.WRITABLE_BOOK && !(item.getItem() instanceof WritableBookItem) && !(item.getItem() instanceof WrittenBookItem)) {
            if (item.has(DataComponents.EQUIPPABLE)) { return new ItemArmorWrapper(item); }
            Block block = Block.byItem(item.getItem());
            return block != Blocks.AIR ? new ItemBlockWrapper(item) : new ItemStackWrapper(item);
         }
         return new ItemBookWrapper(item);
      }
      return AIR;
   }

   @Override
   public String[] getLore() {
      ItemLore lore = item.get(DataComponents.LORE);
      if (lore == null || lore.lines().isEmpty()) { return new String[0]; }
      List<String> list = new ArrayList<>();
      for (Component line : lore.lines()) { list.add(noppes.npcs.util.ComponentJson.toJson(line)); }
      return list.toArray(new String[0]);
   }

   @Override
   public void setLore(String[] lore) {
      if (lore == null || lore.length == 0) {
         item.remove(DataComponents.LORE);
         return;
      }
      List<Component> lines = new ArrayList<>();
      for (String string : lore) {
         lines.add(noppes.npcs.util.ComponentJson.fromJson(string));
      }
      item.set(DataComponents.LORE, new ItemLore(lines));
   }

   public CompoundTag serializeNBT() {
      return getMCNbt();
   }

   public void deserializeNBT(CompoundTag nbt) {
      setMCNbt(nbt);
   }

   public CompoundTag getMCNbt() {
      CompoundTag compound = new CompoundTag();
      if (storeddata != null && !storeddata.getNbt().isEmpty()) {
         compound.put("StoredData", storeddata.getNbt().getMCNBT());
      }
      return compound;
   }

   public void setMCNbt(CompoundTag compound) {
      if (storeddata == null) { return; }
      if (compound == null) { storeddata.clear(); }
      else { storeddata.setNbt(compound.getCompoundOrEmpty("StoredData")); }
   }

   @Override
   public void removeNbt() { StackNbt.setTag(item, null); }

   @Override
   public boolean compare(IItemStack item, boolean ignoreNBT) {
      if (item == null) { item = AIR; }
      return NoppesUtilPlayer.compareItems(getMCItemStack(), item.getMCItemStack(), false, ignoreNBT);
   }

   // New from Unofficial (BetaZavr)
   @Override
   public IEntity<?> getOwner() { return owner; }

   @Override
   public void setOwner(IEntity<?> iEntity) { owner = iEntity; }

}
