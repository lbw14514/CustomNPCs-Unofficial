package noppes.npcs.items.custom;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;

import javax.annotation.Nonnull;

public class CustomBow extends BowItem implements ICustomElement {

    protected final @Nonnull CompoundTag nbtData;
    protected final ItemStack repairItemStack;
    protected final int enchantability;

    protected final ItemStack itemArrow;
    protected final boolean isFlame;
    protected final float critChance;
    protected final double attackDamage;
    protected final float speed;

    public CustomBow(@Nonnull Item.Properties properties, @Nonnull CompoundTag nbtItem) {
        super(properties);
        nbtData = nbtItem;
        itemArrow = nbtItem.contains("Bullet") ? StackNbt.load(nbtItem.getCompoundOrEmpty("Bullet")) : ItemStack.EMPTY;
        isFlame = nbtItem.getBooleanOr("SetFlame", false);

        if (nbtItem.contains("Enchantability") && nbtItem.getIntOr("Enchantability", 0) > 0) { enchantability = nbtItem.getIntOr("Enchantability", 0); }
        else { enchantability = 1; }
        if (nbtItem.contains("RepairItem")) { repairItemStack = StackNbt.load(nbtItem.getCompoundOrEmpty("RepairItem")); }
        else { repairItemStack = null; }
        if (nbtItem.contains("CritChance")) { critChance = nbtItem.getFloatOr("CritChance", 0.0f); }
        else { critChance = 0.0f; }
        if (nbtItem.contains("EntityDamage")) { attackDamage = nbtItem.getDoubleOr("EntityDamage", 0.0d); }
        else { attackDamage = 2.0d; }
        if (nbtItem.contains("DrawstringSpeed")) { speed = nbtItem.getFloatOr("DrawstringSpeed", 0.0f); }
        else { speed = 30.0f; }
    }

    private static int enchantLevel(Level level, ItemStack stack, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(key).orElse(null);
        return holder == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(holder, stack);
    }

    @Override
    public boolean releaseUsing(@Nonnull ItemStack bowStack, @Nonnull Level level, @Nonnull LivingEntity entityIn, int timeLeft) {
        if (!(entityIn instanceof Player player)) { return false; }
        boolean flag = player.hasInfiniteMaterials() || enchantLevel(level, bowStack, Enchantments.INFINITY) > 0;
        ItemStack itemstack = player.getProjectile(bowStack);
        int i = getUseDuration(bowStack, entityIn) - timeLeft;
        i = net.neoforged.neoforge.event.EventHooks.onArrowLoose(bowStack, level, player, i, !itemstack.isEmpty() || flag);
        if (i < 0 || (itemstack.isEmpty() && !flag)) { return false; }
        if (itemstack.isEmpty()) { itemstack = new ItemStack(Items.ARROW); }
        float f = getPowerForTime(i);
        if ((double) f < 0.1D) { return false; }
        boolean flag1 = player.hasInfiniteMaterials() || (itemstack.getItem() instanceof ArrowItem arrowItem && arrowItem.isInfinite(itemstack, bowStack, player));
        if (level instanceof ServerLevel serverLevel) {
            ArrowItem arrowitem = (ArrowItem) (itemstack.getItem() instanceof ArrowItem ? itemstack.getItem() : Items.ARROW);
            AbstractArrow abstractarrow = arrowitem.createArrow(level, itemstack, player, bowStack);
            abstractarrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, f * 3.0F, 1.0F);
            if (f == 1.0F) { abstractarrow.setCritArrow(!(critChance > 0.0f) || !(critChance <= 1.0f) || level.getRandom().nextFloat() < critChance); }
            int j = enchantLevel(level, bowStack, Enchantments.POWER);
            // 26.1 去掉了 AbstractArrow.getBaseDamage 读取器 原版箭初始基础伤害固定 2.0 这里按原语义兜底
            double damage = (attackDamage > 0.0d ? attackDamage : 2.0d) * (i > 40 ? 1.0d : (double) i / 40.0d);
            abstractarrow.setBaseDamage(damage);
            if (j > 0) { abstractarrow.setBaseDamage(damage + (double) j * 0.5D + 0.5D); }
            // 26.1 冲击附魔由箭矢发射时的武器附魔在 doKnockback 里读取 不再单独 setKnockback
            if (isFlame || enchantLevel(level, bowStack, Enchantments.FLAME) > 0) { abstractarrow.igniteForSeconds(5.0F); }
            bowStack.hurtAndBreak(1, player, player.getUsedItemHand());
            if (flag1 || player.hasInfiniteMaterials() && (itemstack.is(Items.SPECTRAL_ARROW) || itemstack.is(Items.TIPPED_ARROW))) {
                abstractarrow.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            level.addFreshEntity(abstractarrow);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.0F / (level.getRandom().nextFloat() * 0.4F + 1.2F) + f * 0.5F);
        if (!flag1 && !player.hasInfiniteMaterials()) {
            itemstack.shrink(1);
            if (itemstack.isEmpty()) { player.getInventory().removeItem(itemstack); }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return true;
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("ItemType")) { return nbtData.getByteOr("ItemType", (byte) 0); }
        return 5;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

    public float getSpeed() { return speed; }

}
