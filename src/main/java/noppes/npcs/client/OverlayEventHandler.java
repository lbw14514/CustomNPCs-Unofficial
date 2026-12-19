package noppes.npcs.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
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
   public static void onRenderOverlay(RenderGuiEvent.Post event) {
      CustomNpcs.debugData.start("Mod");
      // 26.1 不再有 frostbite 覆盖层标识 改在整个 HUD 提交后绘制一次自定义叠加层
      for (Overlay overlay : OverlayController.getInstance().getOverlays()) { overlay.render(event.getGuiGraphics()); }
      CustomNpcs.debugData.end("Mod");
   }

}
