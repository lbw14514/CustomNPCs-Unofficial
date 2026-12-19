package noppes.npcs.entity.data;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.entity.data.IEnchantSet;
import noppes.npcs.util.ValueUtil;

public class EnchantSet implements IEnchantSet {

    public double chance = 100.0d;
    public Enchantment ench = null;
    public int[] lvls = new int[] { 0, 1 };
    public DropSet parent;

    public EnchantSet(DropSet p) { parent = p; }

    private static Registry<Enchantment> registry() {
        RegistryAccess access = CustomNpcs.Server != null ? CustomNpcs.Server.registryAccess() : null;
        if (access == null) {
            net.minecraft.client.Minecraft minecraft = net.minecraft.client.Minecraft.getInstance();
            if (minecraft.level != null) { access = minecraft.level.registryAccess(); }
        }
        return access == null ? null : access.lookupOrThrow(Registries.ENCHANTMENT);
    }

    static Enchantment byId(int id) {
        Registry<Enchantment> registry = registry();
        return registry == null ? null : registry.get(id).map(holder -> holder.value()).orElse(null);
    }

    static Enchantment byName(String name) {
        Registry<Enchantment> registry = registry();
        Identifier key = name == null ? null : Identifier.tryParse(name);
        return registry == null || key == null ? null : registry.getValue(key);
    }

    static Enchantment byKey(ResourceKey<Enchantment> key) {
        Registry<Enchantment> registry = registry();
        return registry == null || key == null ? null : registry.getValue(key);
    }

    static int enchantmentId(Enchantment ench) {
        Registry<Enchantment> registry = registry();
        return registry == null || ench == null ? -1 : registry.getId(ench);
    }

    static Identifier enchantmentKey(Enchantment ench) {
        Registry<Enchantment> registry = registry();
        return registry == null || ench == null ? null : registry.getKey(ench);
    }

    static Holder<Enchantment> holderFor(Enchantment ench) {
        Registry<Enchantment> registry = registry();
        return registry == null || ench == null ? null : registry.wrapAsHolder(ench);
    }

    @Override
    public double getChance() {
        return Math.round(chance * 10000.0d) / 10000.0d;
    }

    @Override
    public String getEnchant() { return ench == null ? "" : ench.description().getString(); }

    public Component getKey() {
        MutableComponent keyName = Component.empty();
        double ch = Math.round(chance * 10.0d) / 10.d;
        String chance = String.valueOf(ch).replace(".", ",");
        if (ch == (int) ch) { chance = String.valueOf((int) ch); }
        chance += "%";
        keyName.append(Component.literal(chance).withStyle(ChatFormatting.YELLOW));
        if (lvls[0] == lvls[1]) {
            keyName.append(Component.literal("[").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("" + lvls[0]).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal("]").withStyle(ChatFormatting.GRAY));
        } else {
            keyName.append(Component.literal("[").withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("" + lvls[0]).withStyle(ChatFormatting.GOLD))
                    .append(Component.literal("-").withStyle(ChatFormatting.GRAY)
                            .append(Component.literal("" + lvls[1]).withStyle(ChatFormatting.GOLD))
                            .append(Component.literal("]").withStyle(ChatFormatting.GRAY)));
        }
        if (ench == null) {
            return keyName.append(Component.literal("null").withStyle(ChatFormatting.GRAY));
        }
        return keyName.append(Component.literal("ID:" + enchantmentId(ench)).withStyle(ChatFormatting.GRAY))
                .append(ench.description().copy().withStyle(ChatFormatting.RESET));
                //.append(Component.literal(" #" + toString().substring(toString().indexOf("@") + 1)).withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public int getMaxLevel() {
        return lvls[1];
    }

    @Override
    public int getMinLevel() {
        return lvls[0];
    }

    @SuppressWarnings("all")
    public CompoundTag getNBT() {
        CompoundTag nbtES = new CompoundTag();
        ListTag list = new ListTag();
        list.add(IntTag.valueOf(lvls[0]));
        list.add(IntTag.valueOf(lvls[1]));
        nbtES.put("Levels", list);
        // 附魔已数据驱动 优先保存稳定标识符 旧数字 ID 仅作兼容回退
        Identifier key = enchantmentKey(ench);
        if (key != null) { nbtES.putString("Enchantment", key.toString()); }
        nbtES.putInt("ID", enchantmentId(ench));
        nbtES.putDouble("Chance", chance);
        return nbtES;
    }

    public void load(CompoundTag nbtES) {
        int[] newLv = new int[2];
        for (int i = 0; i < 2; i++) { newLv[i] = nbtES.getListOrEmpty("Levels").getIntOr(i, 0); }
        lvls = newLv;
        ench = nbtES.contains("Enchantment") ? byName(nbtES.getStringOr("Enchantment", "")) : null;
        if (ench == null) { ench = byId(nbtES.getIntOr("ID", 0)); }
        chance = nbtES.getDoubleOr("Chance", 0.0d);
    }

    @Override
    public void remove() { parent.removeEnchant(this); }

    @Override
    public void setChance(double chanceIn) {
        double newChance = ValueUtil.correctDouble(chanceIn, 0.0001d, 100.0d);
        chance = Math.round(newChance * 10000.0d) / 10000.0d;
    }

    @Override
    public void setEnchant(Enchantment enchant) {
        if (enchant == null) { parent.removeEnchant(this); return; }
        ench = enchant;
    }

    @Override
    public void setEnchant(int id) {
        Enchantment newEnch = byId(id);
        if (newEnch != null) {
            ench = newEnch;
        }
    }

    @SuppressWarnings("all")
    @Override
    public boolean setEnchant(String name) {
        Enchantment newEnch = byName(name);
        if (newEnch != null) {
            ench = newEnch;
            return true;
        }
        return false;
    }

    @Override
    public void setLevels(int min, int max) {
        int newMin = min;
        int newMax = max;
        if (min > max) {
            newMin = max;
            newMax = min;
        }
        lvls = new int[] { newMin, newMax };
    }

}
