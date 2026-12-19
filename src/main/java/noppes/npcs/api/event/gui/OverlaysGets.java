package noppes.npcs.api.event.gui;

import com.google.common.collect.ImmutableList;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.Event;
import noppes.npcs.api.interfaces.IgnoreForAPI;
import noppes.npcs.api.interfaces.ParamName;

@IgnoreForAPI
public class OverlaysGets extends Event implements ICancellableEvent {

    private ImmutableList<GuiLayerManager.NamedLayer> arrayList;

    public OverlaysGets(@ParamName("overlays") ImmutableList<GuiLayerManager.NamedLayer> overlays) { arrayList = overlays; }

    public ImmutableList<GuiLayerManager.NamedLayer> getOverlays() { return arrayList; }

    public void setOverlays(@ParamName("newOverlays") ImmutableList<GuiLayerManager.NamedLayer> newOverlays) {
        if (newOverlays == null) { newOverlays = ImmutableList.of(); }
        arrayList = newOverlays;
    }

}
