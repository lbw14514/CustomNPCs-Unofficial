package noppes.npcs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import noppes.npcs.potions.PotionData;
import noppes.npcs.potions.CustomMobEffect;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.Util;

import java.io.File;
import java.util.*;

@EventBusSubscriber(modid = CustomNpcs.MODID)
public class CustomPotions {

    public static final Map<String, PotionData> CUSTOMS = new HashMap<>();

    @SubscribeEvent
    public static void registers(RegisterEvent event) {
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.MOB_EFFECT) {
            // Custom Items
            File itemsFile = new File(CustomNpcs.Dir, "custom_items.js");
            CompoundTag nbtItems = CustomItems.getItemsNbt(itemsFile);
            boolean resave = nbtItems.getBooleanOr("resave", false);
            nbtItems.remove("resave");

            for (int i = 0; i < nbtItems.getListOrEmpty("Potions").size(); i++) {
                CompoundTag nbtPotion = nbtItems.getListOrEmpty("Potions").getCompoundOrEmpty(i);
                if (!nbtPotion.contains("RegistryName") || nbtPotion.getStringOr("RegistryName", "").isEmpty()) {
                    LogWriter.error("Attempt to load potion pos: " + i + "; name: \"" + nbtPotion.getStringOr("RegistryName", "") + "\" - failed");
                    continue;
                }
                String preName = nbtPotion.getStringOr("RegistryName", "");
                String name = NoppesUtilServer.validPath(preName);
                if (!preName.equals(name)) {
                    nbtPotion.putString("RegistryName", name);
                    resave = true;
                }
                Identifier location = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "custom_potion_" + name);
                if (BuiltInRegistries.MOB_EFFECT.get(location).map(h -> h.value()).orElse(null) == null) {
                    CustomMobEffect effect = PotionData.createEffect(location, nbtPotion);
                    registrate(event, location, effect);
                    Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT.get(location).orElse(null);
                    if (holder == null) {
                       LogWriter.error("Cannot find registered MobEffect holder for " + location);
                       continue;
                    }
                    PotionData data = new PotionData(location, nbtPotion, effect, holder);
                    CUSTOMS.put(location.getPath(), data);
                    if (name.equals("potionexample") || nbtPotion.getBooleanOr("CreateAllFiles", false)) { CustomNpcs.proxy.createAllFiles(data); }
                    if (nbtPotion.contains("CreateAllFiles")) {
                        nbtPotion.remove("CreateAllFiles");
                        resave = true;
                    }
                    LogWriter.info("Load Custom Potion MobEffect \"" + location + "\"");
                }
                else { LogWriter.error("Attempt to load a registered potion \"" + location + "\""); }
            }
            if (resave) { Util.instance.saveFile(itemsFile, nbtItems); }
        } // 4
        if (event.getRegistryKey() == net.minecraft.core.registries.Registries.POTION) {
            for (PotionData data : CUSTOMS.values()) {
                LogWriter.info("Load Custom Potion \"" + data.location + "\"");
                registrate(event, data.location, data.POTION);
                registrate(event, Identifier.fromNamespaceAndPath(data.location.getNamespace(), data.location.getPath() + "_long"), data.LONG);
                registrate(event, Identifier.fromNamespaceAndPath(data.location.getNamespace(), data.location.getPath() + "_strong"), data.STRONG);
            }
        } // 10
    }

   @SuppressWarnings({"unchecked", "rawtypes"})
   private static void registrate(RegisterEvent event, Object name, Object value) {
      Identifier id = name instanceof Identifier ? (Identifier) name : Identifier.parse(String.valueOf(name));
      net.minecraft.core.Registry.register((net.minecraft.core.Registry) event.getRegistry(), id, value);
   }
}