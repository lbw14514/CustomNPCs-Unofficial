package noppes.npcs.config;

import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.gui.config.CustomNpcsConfigGui;

import java.util.function.Supplier;

public class CustomNpcsGuiFactory {

    public static final IConfigScreenFactory FACTORY = (modContainer, parentScreen) -> new CustomNpcsConfigGui(parentScreen, CustomNpcs.Config.getChildElements(), CustomNpcs.MODNAME);

}
