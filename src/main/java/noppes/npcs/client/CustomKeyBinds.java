package noppes.npcs.client;

import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import noppes.npcs.CustomNpcs;
import noppes.npcs.api.handler.data.IKeySetting;
import noppes.npcs.controllers.KeyController;
import noppes.npcs.controllers.data.KeyConfig;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = CustomNpcs.MODID,
   value = {Dist.CLIENT}
)
public class CustomKeyBinds {

   @OnlyIn(Dist.CLIENT)
   @SubscribeEvent
   @SuppressWarnings("all")
   public static void registerKeys(RegisterKeyMappingsEvent event) {
      CustomNpcs.debugData.start("Mod");
      ClientProxy.QuestLog = new KeyMapping("Quest Log", 76, KeyMapping.Category.GAMEPLAY);
      if (CustomNpcs.SceneButtonsEnabled) {
         ClientProxy.Scene1 = new KeyMapping("Scene1 start/pause", 321, KeyMapping.Category.GAMEPLAY);
         ClientProxy.Scene2 = new KeyMapping("Scene2 start/pause", 322, KeyMapping.Category.GAMEPLAY);
         ClientProxy.Scene3 = new KeyMapping("Scene3 start/pause", 323, KeyMapping.Category.GAMEPLAY);
         ClientProxy.SceneReset = new KeyMapping("Scene reset", 320, KeyMapping.Category.GAMEPLAY);
         event.register(ClientProxy.Scene1);
         event.register(ClientProxy.Scene2);
         event.register(ClientProxy.Scene3);
         event.register(ClientProxy.SceneReset);
      }
      event.register(ClientProxy.QuestLog);
      for (IKeySetting ks : KeyController.getInstance().getKeySettings()) {
         event.register((KeyMapping) ((KeyConfig) ks).getMCKeyBinding());
      }
      CustomNpcs.debugData.end("Mod");
   }
}
