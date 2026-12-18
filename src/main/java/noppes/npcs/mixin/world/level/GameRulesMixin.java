package noppes.npcs.mixin.world.level;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.gamerules.GameRules;
import noppes.npcs.CustomNpcs;
import noppes.npcs.blocks.custom.CustomBlockLiquid;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.ModData;
import noppes.npcs.util.NBTJsonUtil;
import noppes.npcs.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;

@Mixin(value = GameRules.class, priority = 498)
public class GameRulesMixin {

    @Inject(method = {"register"}, at = {@At("TAIL")})
    private static <T extends GameRules.Value<T>> void registerAddFluids(String key, GameRules.Category category, GameRules.Type<T> rules, CallbackInfoReturnable<GameRules.Key<T>> cir) {
        if (key.equals("waterSourceConversion") && category == GameRules.Category.UPDATES) {
            File blocksFile = new File(CustomNpcs.Dir, "custom_blocks.js");
            CompoundTag nbtBlocks = new CompoundTag();
            try { if (blocksFile.exists()) { nbtBlocks = NBTJsonUtil.LoadFile(blocksFile); } }
            catch (Exception e) { LogWriter.error("Try Load custom_blocks.js: ", e); }
            boolean hEL = false;
            if (nbtBlocks.contains("Blocks")) {
                for (int i = 0; i < nbtBlocks.getListOrEmpty("Blocks").size(); i++) {
                    String name = nbtBlocks.getListOrEmpty("Blocks").getCompoundOrEmpty(i).getStringOr("RegistryName", "");
                    if (name.equals("liquidexample")) {
                        hEL = true;
                        break;
                    }
                }
            }
            if (!blocksFile.exists() || !nbtBlocks.contains("Blocks") || !hEL) {
                if (!nbtBlocks.contains("Blocks")) { nbtBlocks.put("Blocks", new ListTag()); }
                if (!hEL) {
                    CompoundTag nbt = ModData.getExampleBlocks();
                    for (int i = 0; i < nbt.getListOrEmpty("Blocks").size(); i++) {
                        String name = nbt.getListOrEmpty("Blocks").getCompoundOrEmpty(i).getStringOr("RegistryName", "");
                        if (name.equals("liquidexample")) {
                            nbtBlocks.getListOrEmpty("Blocks").add(nbt.getListOrEmpty("Blocks").getCompoundOrEmpty(i));
                        }
                    }
                }
                try {
                    Util.instance.saveFile(blocksFile, nbtBlocks);
                } catch (Exception e) { LogWriter.error(e); }
            }
            for (int i = 0; i < nbtBlocks.getListOrEmpty("Blocks").size(); i++) {
                CompoundTag nbtBlock = nbtBlocks.getListOrEmpty("Blocks").getCompoundOrEmpty(i);
                // Simple
                if (nbtBlock.getByteOr("BlockType", (byte) 0) == (byte) 1 &&
                        nbtBlock.contains("HasInGameRules") && nbtBlock.getBooleanOr("HasInGameRules", false)) {
                    String name = "custom_fluid_" + nbtBlock.getStringOr("RegistryName", "") + "SourceConversion";
                    CustomBlockLiquid.gameRules.put(nbtBlock.getStringOr("RegistryName", ""),
                            GameRules.register(name, GameRules.Category.UPDATES, GameRules.BooleanValue.create(true)));
                    LogWriter.info("Add Fluid GameRules \"" + name + "\"");
                }
            }
        }

    }

}
