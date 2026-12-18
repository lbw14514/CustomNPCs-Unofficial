package noppes.npcs.client.controllers;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.yellow_de.data.YDEData;
import noppes.npcs.shared.common.util.LogWriter;

import javax.annotation.Nonnull;
import java.awt.*;
import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class YDEController {

    protected static YDEController instance;
    protected static int alpha = 0xC0000000;
    public static int backColor = (new Color(0x222222).getRGB() & 0xFFFFFF) | alpha;
    public static int backHoverColor = (new Color(0x333333).getRGB() & 0xFFFFFF) | alpha;
    public static int textColor = (new Color(0xF0F0F0).getRGB() & 0xFFFFFF) | 0xFF000000;
    public static int windowLineColor = (new Color(0x4C4C4C).getRGB() & 0xFFFFFF) | alpha;
    public static int gridColor = (new Color(0x8C8C74).getRGB() & 0xFFFFFF) | alpha;

    public static int gridColorEmpty = new Color(0xB66C6C).getRGB();
    public static int selectLineColor = new Color(0xFFFF80).getRGB();
    public static int componentLineColor = new Color(0xC0C0C0).getRGB();
    public static int hoverLineColor = new Color(0xFFFFFF).getRGB();

    public static int leftTabColor = new Color(0x6C00FF).getRGB();
    public static int rightTabColor = new Color(0x5A8A8C).getRGB();

    protected final Map<String, YDEData> levels = new HashMap<>();
    public String lastCategory = "";
    public Map<String, Integer> lastNode = new HashMap<>();

    public static YDEController getInstance() {
        if (instance == null) { instance = new YDEController(); }
        return instance;
    }

    private YDEController() {
        load();
    }

    public void load() {
        CompoundTag compound = new CompoundTag();
        File file = new File(CustomNpcs.Dir, "yde_data.dat");
        if (file.exists()) {
            try { compound = NbtIo.readCompressed(file.toPath(),  net.minecraft.nbt.NbtAccounter.unlimitedHeap()); }
            catch (Exception e) { LogWriter.error(e); }
        }
        CompoundTag levelsTag = compound.getCompoundOrEmpty("levels");
        for (String worldName : levelsTag.keySet()) {
            if (worldName.contains("_") || worldName.contains(";")) {
                YDEData data = new YDEData();
                data.load(levelsTag.getCompoundOrEmpty(worldName));
                levels.put(worldName, data);
            }
        }
        loadColors(compound);
        loadLastState(compound);
    }

    public void onDialogsLoaded() {
        for (YDEData data : levels.values()) {
            data.check();
        }
        save();
    }

    public @Nonnull YDEData getLevelData(String levelKey) {
        if (!levels.containsKey(levelKey)) { levels.put(levelKey, new YDEData()); }
        return levels.get(levelKey).check();
    }

    public void save() {
        CompoundTag compound = new CompoundTag();
        CompoundTag data = new CompoundTag();
        for (Map.Entry<String, YDEData> entry : levels.entrySet()) {
            data.put(entry.getKey(), entry.getValue().save());
        }
        compound.put("levels", data);

        compound.putInt("BackColor", backColor & 0xFFFFFF);
        compound.putInt("BackHoverColor", backHoverColor & 0xFFFFFF);
        compound.putInt("TextColor", textColor & 0xFFFFFF);
        compound.putInt("LineColor", windowLineColor & 0xFFFFFF);
        compound.putInt("GridColor", gridColor & 0xFFFFFF);

        compound.putInt("GridColorEmpty", gridColorEmpty & 0xFFFFFF);
        compound.putInt("SelectLineColor", selectLineColor & 0xFFFFFF);
        compound.putInt("ComponentLineColor", componentLineColor & 0xFFFFFF);
        compound.putInt("HoverLineColor", hoverLineColor & 0xFFFFFF);

        compound.putInt("LeftTabColor", leftTabColor & 0xFFFFFF);
        compound.putInt("RightTabColor", rightTabColor & 0xFFFFFF);

        compound.putString("LastCategory", lastCategory);
        ListTag list = new ListTag();
        for (Map.Entry<String, Integer> entry : lastNode.entrySet()) {
            CompoundTag nbt = new CompoundTag();
            nbt.putString("K", entry.getKey());
            nbt.putInt("V", entry.getValue());
            list.add(nbt);
        }
        compound.put("LastNode", list);

        try {
            NbtIo.writeCompressed(compound, new File(CustomNpcs.Dir, "yde_data.dat").toPath());
        }
        catch (Exception e) { LogWriter.error(e); }
    }

    private void loadColors(CompoundTag compound) {
        if (compound.contains("BackColor")) { backColor = (compound.getIntOr("BackColor", 0) & 0xFFFFFF) | alpha; }
        if (compound.contains("BackHoverColor")) { backHoverColor = (compound.getIntOr("BackHoverColor", 0) & 0xFFFFFF) | alpha; }
        if (compound.contains("TextColor")) { textColor = (compound.getIntOr("TextColor", 0) & 0xFFFFFF) | 0xFF000000; }
        if (compound.contains("WindowLineColor")) { windowLineColor = (compound.getIntOr("WindowLineColor", 0) & 0xFFFFFF) | alpha; }
        if (compound.contains("GridColor")) { gridColor = (compound.getIntOr("GridColor", 0) & 0xFFFFFF) | alpha; }

        if (compound.contains("GridColorEmpty")) { gridColorEmpty = compound.getIntOr("GridColorEmpty", 0); }
        if (compound.contains("SelectLineColor")) { selectLineColor = compound.getIntOr("SelectLineColor", 0); }
        if (compound.contains("ComponentLineColor")) { componentLineColor = compound.getIntOr("ComponentLineColor", 0); }
        if (compound.contains("HoverLineColor")) { hoverLineColor = compound.getIntOr("HoverLineColor", 0); }

        if (compound.contains("LeftTabColor")) { leftTabColor = compound.getIntOr("LeftTabColor", 0); }
        if (compound.contains("RightTabColor")) { rightTabColor = compound.getIntOr("RightTabColor", 0); }
    }

    private void loadLastState(CompoundTag compound) {
        lastCategory = compound.getStringOr("LastCategory", "");
        lastNode.clear();
        for (int i = 0; i < compound.getListOrEmpty("LastNode").size(); i++) {
            CompoundTag nbt = compound.getListOrEmpty("LastNode").getCompoundOrEmpty(i);
            lastNode.put(nbt.getStringOr("K", ""), nbt.getIntOr("V", 0));
        }
    }

}