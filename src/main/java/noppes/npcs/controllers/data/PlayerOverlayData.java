package noppes.npcs.controllers.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import noppes.npcs.api.handler.data.IPlayerData;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.api.wrapper.OverlayWrapper;
import noppes.npcs.api.wrapper.ScreenSize;
import noppes.npcs.client.controllers.OverlayController;
import noppes.npcs.client.overlay.Overlay;
import noppes.npcs.util.Util;

import java.util.*;
import java.util.stream.Collectors;

public class PlayerOverlayData implements IPlayerData {

    protected static final String dataName = "OverlayData";
    protected static final Identifier ALL_ELEMENTS = Identifier.parse("all");

    protected final Map<Identifier, Boolean> showElementTypes = new HashMap<>();
    protected final Set<Integer> overlays = new HashSet<>();
    public final ScreenSize screenSize = new ScreenSize(0, 0);
    public final Set<Integer> keyPress = new HashSet<>();
    public final Set<Integer> mousePress = new HashSet<>();

    public String currentGUI = "";
    public boolean isMoved;

    public boolean updateClient; // ServerTickHandler.onPlayerTick()

    public PlayerOverlayData() {
        showElementTypes.put(ALL_ELEMENTS, true);
        showElementTypes.put(Identifier.parse("vignette"), true);
        showElementTypes.put(Identifier.parse("spyglass"), true);
        showElementTypes.put(Identifier.parse("helmet"), true);
        showElementTypes.put(Identifier.parse("frostbite"), true);
        showElementTypes.put(Identifier.parse("portal"), true);
        showElementTypes.put(Identifier.parse("hotbar"), true);
        showElementTypes.put(Identifier.parse("crosshair"), true);
        showElementTypes.put(Identifier.parse("boss_event_progress"), true);
        showElementTypes.put(Identifier.parse("player_health"), true);
        showElementTypes.put(Identifier.parse("armor_level"), true);
        showElementTypes.put(Identifier.parse("food_level"), true);
        showElementTypes.put(Identifier.parse("air_level"), true);
        showElementTypes.put(Identifier.parse("mount_health"), true);
        showElementTypes.put(Identifier.parse("jump_bar"), true);
        showElementTypes.put(Identifier.parse("experience_bar"), true);
        showElementTypes.put(Identifier.parse("item_name"), true);
        showElementTypes.put(Identifier.parse("sleep_fade"), true);
        showElementTypes.put(Identifier.parse("potion_icons"), true);
        showElementTypes.put(Identifier.parse("debug_text"), true);
        showElementTypes.put(Identifier.parse("fps_graph"), true);
        showElementTypes.put(Identifier.parse("record_overlay"), true);
        showElementTypes.put(Identifier.parse("title_text"), true);
        showElementTypes.put(Identifier.parse("subtitles"), true);
        showElementTypes.put(Identifier.parse("scoreboard"), true);
        showElementTypes.put(Identifier.parse("chat_panel"), true);
        showElementTypes.put(Identifier.parse("player_list"), true);
    }

    @Override
    public CompoundTag save(CompoundTag compound) {
        CompoundTag overlayNBT = new CompoundTag();
        ListTag list = new ListTag();
        for (Map.Entry<Identifier, Boolean> entry : showElementTypes.entrySet()) {
            CompoundTag nbt = new CompoundTag();
            nbt.putString("K", entry.getKey().toString());
            nbt.putBoolean("V", entry.getValue());
            list.add(nbt);
        }
        overlayNBT.put("ShowElementTypes", list);
        int[] iK = overlayNBT.getIntArray("KeyPress").orElse(new int[0]);
        int[] iM = overlayNBT.getIntArray("MousePress").orElse(new int[0]);
        keyPress.clear();
        mousePress.clear();
        for (int key : iK) { keyPress.add(key); }
        for (int key : iM) { mousePress.add(key); }
        overlayNBT.putDouble("ScreenWidth", screenSize.getWidth());
        overlayNBT.putDouble("ScreenHeight", screenSize.getHeight());
        compound.put(dataName, overlayNBT);

        if (Util.instance.getSide() == Dist.DEDICATED_SERVER) {
            OverlayController qData = OverlayController.getInstance();
            List<Integer> lIDs = new ArrayList<>();
            list = new ListTag();
            for (int id : overlays) {
                Overlay overlay = qData.get(id);
                if (overlay != null) {
                    lIDs.add(id);
                    list.add(overlay.getNBT());
                }
            }
            overlayNBT.putIntArray("OverlayIDs", lIDs.stream().mapToInt(Integer::intValue).toArray());
            overlayNBT.put("Overlays", list);
        }
        else { overlayNBT.putIntArray("OverlayIDs", overlays.stream().mapToInt(Integer::intValue).toArray()); }
        return compound;
    }

    @Override
    public void load(CompoundTag compound) {
        if (compound == null || !compound.contains(dataName) || !compound.contains("HUDData")) { return; }
        CompoundTag overlayNBT = compound.contains(dataName) ? compound.getCompoundOrEmpty(dataName) : compound.getCompoundOrEmpty("HUDData");
        int[] iK = overlayNBT.getIntArray("KeyPress").orElse(new int[0]);
        int[] iM = overlayNBT.getIntArray("MousePress").orElse(new int[0]);
        keyPress.clear();
        mousePress.clear();
        for (int key : iK) { keyPress.add(key); }
        for (int key : iM) { mousePress.add(key); }
        showElementTypes.clear();
        ListTag list = compound.getListOrEmpty("ShowElementTypes");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag nbt = list.getCompoundOrEmpty(i);
            String location = nbt.getStringOr("K", "");
            if (nbt.contains("K")) { // 1.12.2
                location = switch (nbt.getIntOr("K", 0)) {
                    case 0 -> ALL_ELEMENTS.toString();
                    case 1 -> "helmet";
                    case 2 -> "portal";
                    case 3 -> "crosshair";
                    case 4, 5 -> "boss_event_progress";
                    case 6 -> "armor_level";
                    case 7 -> "player_health";
                    case 8 -> "food_level";
                    case 9 -> "air_level";
                    case 10 -> "hotbar";
                    case 11 -> "experience_bar";
                    case 12 -> "title_text";
                    case 13 -> "mount_health";
                    case 14 -> "jump_bar";
                    case 15 -> "chat_panel";
                    case 16 -> "player_list";
                    case 17 -> "debug_text";
                    case 18 -> "potion_icons";
                    case 19 -> "subtitles";
                    case 20 -> "fps_graph";
                    case 21 -> "vignette";
                    default -> "scoreboard";
                };
            }
            showElementTypes.put(Identifier.parse(location), nbt.getBooleanOr("V", false));
        }

        overlays.clear();
        overlays.addAll(Arrays.stream(overlayNBT.getIntArray("OverlayIDs").orElse(new int[0])).boxed().collect(Collectors.toSet()));
        if (Util.instance.getSide() == Dist.CLIENT && overlayNBT.contains("Overlays")) {
            OverlayController qData = OverlayController.getInstance();
            list = overlayNBT.getListOrEmpty("Overlays");
            for (int i = 0; i < list.size(); i++) {
                CompoundTag nbt = list.getCompoundOrEmpty(i);
                if (overlays.contains(nbt.getIntOr("id", 0))) {
                    OverlayWrapper wrapper = new OverlayWrapper(0);
                    wrapper.load(new NBTWrapper(compound));
                    qData.addOverlay(wrapper);
                }
            }
        }
        updateClient = false;
    }

    public int[] getKeyPressed() {
        int[] ids = new int[keyPress.size()];
        int i = 0;
        for (int key : keyPress) {
            ids[i] = key;
            i++;
        }
        return ids;
    }

    public int[] getMousePressed() {
        int[] ids = new int[mousePress.size()];
        int i = 0;
        for (int key : mousePress) {
            ids[i] = key;
            i++;
        }
        return ids;
    }

    public boolean hasMousePress(int key) {
        for (int k : mousePress) {
            if (k == key) { return true; }
        }
        return mousePress.contains(key);
    }

    public boolean hasOrKeysPressed(int... keys) {
        for (int key : keys) {
            for (int k : keyPress) {
                if (k == key) { return true; }
            }
        }
        return false;
    }

    public boolean isPressedCtrl() { return hasOrKeysPressed(341, 345); }

    public boolean isPressedShift() { return hasOrKeysPressed(340, 344); }

    public ScreenSize getWindowSize() { return screenSize; }

    public boolean isShowElementType(Identifier id) {
        if (showElementTypes.containsKey(ALL_ELEMENTS) &&
                !showElementTypes.get(ALL_ELEMENTS)) { return false; }
        Boolean value = showElementTypes.get(id);
        if (value == null) { value = showElementTypes.computeIfAbsent(id, k -> Boolean.TRUE); }
        return value;
    }

    public boolean isMoved() { return isMoved; }

    public void add(int overlayId) { overlays.add(overlayId); updateClient = true; }

    public void remove(int overlayId) { overlays.remove(overlayId); updateClient = true; }

    public void clearOverlays() { overlays.clear(); updateClient = true; }
}
