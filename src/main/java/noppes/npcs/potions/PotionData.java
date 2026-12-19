package noppes.npcs.potions;

import net.minecraft.world.effect.MobEffect;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.core.Holder;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectCategory;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.util.ValueUtil;

import javax.annotation.Nonnull;

public class PotionData implements ICustomElement {

    public final @Nonnull Identifier location;
    public final @Nonnull CompoundTag nbtData;

    public final @Nonnull CustomMobEffect EFFECT;
    public final @Nonnull Holder<MobEffect> EFFECT_HOLDER;
    public final @Nonnull CustomPotion POTION;
    public final @Nonnull CustomPotion LONG;
    public final @Nonnull CustomPotion STRONG;

    public PotionData(@Nonnull Identifier locationIn, @Nonnull CompoundTag nbtPotionIn) {
        location = locationIn;
        nbtData = nbtPotionIn;
        EFFECT = new CustomMobEffect(getMobEffectCategory(nbtData), location, nbtData);
        // 效果实例在注册事件里才进注册表 先建侵入式 Holder 给效果实例引用
        EFFECT_HOLDER = BuiltInRegistries.MOB_EFFECT.createIntrusiveHolder(EFFECT);

        int delay = nbtData.getBooleanOr("IsInstant", false) ? 0 :
                nbtData.contains("BaseDelay") ? nbtData.getIntOr("BaseDelay", 0) : 200;
        POTION = new CustomPotion(location.getPath(), nbtData, new CustomMobEffectInstance(EFFECT_HOLDER, ValueUtil.correctInt(delay, 20, Integer.MAX_VALUE), location, nbtData));
        LONG = new CustomPotion(location.getPath(), nbtData, new CustomMobEffectInstance(EFFECT_HOLDER, ValueUtil.correctInt(delay * 3, 60, Integer.MAX_VALUE), location, nbtData));
        STRONG = new CustomPotion(location.getPath(), nbtData, new CustomMobEffectInstance(EFFECT_HOLDER, ValueUtil.correctInt(delay / 2, 20, Integer.MAX_VALUE), location, nbtData));

        /*
        // PotionBrewing
        addMix(Potions.AWKWARD, Items.BLAZE_POWDER, POTION);
        addMix(POTION, Items.REDSTONE, LONG);
        addMix(POTION, Items.GLOWSTONE_DUST, STRONG);
        */
    }

    private MobEffectCategory getMobEffectCategory(CompoundTag nbtPotion) {
        return switch (nbtPotion.getStringOr("Category", "").toLowerCase()) {
            case "beneficial" -> MobEffectCategory.BENEFICIAL;
            case "harmful" -> MobEffectCategory.HARMFUL;
            default -> MobEffectCategory.NEUTRAL;
        };
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("ItemType")) { return nbtData.getByteOr("ItemType", (byte) 0); }
        return 7;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

}
