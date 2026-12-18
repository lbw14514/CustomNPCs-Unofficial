package noppes.npcs.api.event.gui;

import com.google.common.collect.ImmutableList;
import net.neoforged.neoforge.client.gui.overlay.NamedGuiOverlay;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.Event;
import noppes.npcs.api.interfaces.IgnoreForAPI;
import noppes.npcs.api.interfaces.ParamName;

@IgnoreForAPI
public class OverlaysGets extends Event implements ICancellableEvent {

    private ImmutableList<NamedGuiOverlay> arrayList;

    public OverlaysGets(@ParamName("overlays") ImmutableList<NamedGuiOverlay> overlays) { arrayList = overlays; }

    public ImmutableList<NamedGuiOverlay> getOverlays() { return arrayList; }

    public void setOverlays(@ParamName("newOverlays") ImmutableList<NamedGuiOverlay> newOverlays) {
        if (newOverlays == null) { newOverlays = ImmutableList.of(); }
        arrayList = newOverlays;
    }

}
