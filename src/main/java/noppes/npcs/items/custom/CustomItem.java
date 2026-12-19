package noppes.npcs.items.custom;

import noppes.npcs.util.StackNbt;

import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import noppes.npcs.NoppesUtilPlayer;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.wrapper.NBTWrapper;

import javax.annotation.Nonnull;
import java.util.HashMap;
import java.util.Map;

public class CustomItem extends Item implements ICustomElement {

    protected final @Nonnull CompoundTag nbtData;
    protected final int enchantability;
    protected final ItemStack repairItemStack;
    protected final Map<Block, Float> collectionBlocks = new HashMap<>();
    protected final Map<TagKey<Block>, Float> collectionBlockTags = new HashMap<>();
    protected final double attackDamage;
    protected final double attackSpeed;

    public CustomItem(@Nonnull Item.Properties properties, @Nonnull CompoundTag nbtItem) {
        super(properties);
        nbtData = nbtItem;

        if (nbtItem.contains("SpeedAttack")) { attackSpeed = nbtItem.getDoubleOr("SpeedAttack", 0.0d); }
        else { attackSpeed = -2.4d; }
        if (nbtItem.contains("EntityDamage")) { attackDamage = nbtItem.getDoubleOr("EntityDamage", 0.0d); }
        else { attackDamage = 0.0f; }

        if (nbtItem.contains("CollectionBlocks")) {
            ListTag list = nbtItem.getListOrEmpty("CollectionBlocks");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag nbt = list.getCompoundOrEmpty(i);
                if (nbt.contains("Name")) {
                    Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(nbt.getStringOr("Name", "")));
                    if (block != null && nbt.contains("Speed")) {
                        collectionBlocks.put(block, nbt.getFloatOr("Speed", 0.0f));
                    }
                }
            }
        }
        if (nbtItem.contains("CollectionBlockTags")) {
            ListTag list = nbtItem.getListOrEmpty("CollectionBlockTags");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag nbt = list.getCompoundOrEmpty(i);
                if (nbt.contains("Name") && nbt.contains("Speed")) {
                    collectionBlockTags.put(TagKey.create(Registries.BLOCK, Identifier.parse(nbt.getStringOr("Name", ""))),
                            nbt.getFloatOr("Speed", 0.0f));
                }
            }
        }
        if (nbtItem.contains("Enchantability")) { enchantability = nbtItem.getIntOr("Enchantability", 0); }
        else { enchantability = 10; }
        if (nbtItem.contains("RepairItem")) { repairItemStack = StackNbt.load(nbtItem.getCompoundOrEmpty("RepairItem")); }
        else { repairItemStack = ItemStack.EMPTY; }

    }

    @Override
    public float getDestroySpeed(@Nonnull ItemStack stack, @Nonnull BlockState state) {
        for (Map.Entry<Block, Float> entry : collectionBlocks.entrySet()) {
            if (state.is(entry.getKey())) { return entry.getValue(); }
        }
        for (Map.Entry<TagKey<Block>, Float> entry : collectionBlockTags.entrySet()) {
            if (state.is(entry.getKey())) { return entry.getValue(); }
        }
        // vanilla
        return super.getDestroySpeed(stack, state);
    }

    @Override
    @Deprecated
    public boolean isCorrectToolForDrops(@Nonnull ItemStack stack, @Nonnull BlockState state) {
        for (Map.Entry<Block, Float> entry : collectionBlocks.entrySet()) {
            if (state.is(entry.getKey())) { return true; }
        }
        // vanilla
        return super.isCorrectToolForDrops(stack, state);
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("ItemType")) { return nbtData.getByteOr("ItemType", (byte) 0); }
        return 0;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

}
