package noppes.npcs.containers.slots;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import noppes.npcs.CustomNpcs;

public class SlotNPCHand extends Slot {

    protected final Identifier texture;

    public SlotNPCHand(Container container, int slotIndex, int x, int y, String part) {
        super(container, slotIndex, x, y);
        texture = Identifier.fromNamespaceAndPath(CustomNpcs.MODID, "textures/item/empty_slot_" + part + ".png");
    }

    @Override
    public int getMaxStackSize() { return 1; }

    public Identifier getTexture() { return texture; }

}
