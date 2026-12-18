package noppes.npcs.client;

import noppes.npcs.util.LegacyRenderCompat;

import com.mojang.blaze3d.systems.RenderSystem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderGuiOverlayEvent.Post;
import net.neoforged.neoforge.client.gui.overlay.VanillaGuiOverlay;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.controllers.OverlayController;
import noppes.npcs.client.overlay.Overlay;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   value = {Dist.CLIENT},
   modid = CustomNpcs.MODID
)
public class OverlayEventHandler {

   @SubscribeEvent
   public static void onRenderOverlay(Post event) {
      CustomNpcs.debugData.start("Mod");
      if (event.getOverlay().id() == VanillaGuiOverlay.FROSTBITE.id()) {
         LegacyRenderCompat.noop();
         LegacyRenderCompat.noop(770, 771, 1, 0);
         LegacyRenderCompat.noop(1.0F, 1.0F, 1.0F, 1.0F);
         for (Overlay overlay : OverlayController.getInstance().getOverlays()) { overlay.render(event.getGuiGraphics()); }
         LegacyRenderCompat.noop();
      }
      CustomNpcs.debugData.end("Mod");
   }

}
